package cricket.merstham.graphql.configuration;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Measures heap usage for every {@code @Scheduled} job.
 *
 * <p>For each run this logs the heap before, after and at its peak (sampled every {@code
 * job-memory.sample-interval-ms}), plus the number of GC runs and GC time spent during the job. The
 * peak is also recorded to Micrometer as {@code scheduled.job.heap.peak.bytes} tagged by job, so it
 * can be scraped alongside the existing metrics.
 *
 * <p>Set {@code job-memory.gc-after-run=true} (env: {@code JOB_MEMORY_GC_AFTER_RUN=true}) to force a
 * full GC after each job and log the heap again. If the heap is still high after that GC, the
 * memory is being retained by something (a leak or an unbounded collection) rather than simply not
 * yet collected. This forces a full GC on every run, so it is intended for diagnosis only.
 *
 * <p>Set {@code job-memory.enabled=false} to disable the aspect entirely.
 */
@Aspect
@Component
public class ScheduledJobMemoryAspect {

    private static final Logger LOG = LoggerFactory.getLogger(ScheduledJobMemoryAspect.class);
    private static final long MB = 1024L * 1024L;

    private final MeterRegistry registry;
    private final boolean enabled;
    private final boolean gcAfterRun;
    private final long sampleIntervalMs;
    private final ScheduledExecutorService sampler;

    public ScheduledJobMemoryAspect(
            MeterRegistry registry,
            @Value("${job-memory.enabled:true}") boolean enabled,
            @Value("${job-memory.gc-after-run:false}") boolean gcAfterRun,
            @Value("${job-memory.sample-interval-ms:500}") long sampleIntervalMs) {
        this.registry = registry;
        this.enabled = enabled;
        this.gcAfterRun = gcAfterRun;
        this.sampleIntervalMs = sampleIntervalMs;
        this.sampler =
                Executors.newSingleThreadScheduledExecutor(
                        runnable -> {
                            Thread thread = new Thread(runnable, "job-memory-sampler");
                            thread.setDaemon(true);
                            return thread;
                        });
    }

    @Around("@annotation(org.springframework.scheduling.annotation.Scheduled)")
    public Object measure(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!enabled) {
            return joinPoint.proceed();
        }

        var job =
                joinPoint.getSignature().getDeclaringType().getSimpleName()
                        + "."
                        + joinPoint.getSignature().getName();

        var heapBefore = usedHeap();
        var gcRunsBefore = gcRuns();
        var gcTimeBefore = gcTimeMs();
        var peak = new AtomicLong(heapBefore);
        var startNanos = System.nanoTime();

        ScheduledFuture<?> sampling =
                sampler.scheduleAtFixedRate(
                        () -> peak.accumulateAndGet(usedHeap(), Math::max),
                        sampleIntervalMs,
                        sampleIntervalMs,
                        TimeUnit.MILLISECONDS);
        try {
            return joinPoint.proceed();
        } finally {
            sampling.cancel(false);
            peak.accumulateAndGet(usedHeap(), Math::max);
            var heapAfter = usedHeap();
            var durationMs = (System.nanoTime() - startNanos) / 1_000_000L;

            DistributionSummary.builder("scheduled.job.heap.peak.bytes")
                    .tag("job", job)
                    .register(registry)
                    .record(peak.get());

            LOG.info(
                    "Job memory [{}] duration={}ms heapBefore={}MB heapAfter={}MB heapPeak={}MB gcRuns={} gcTime={}ms",
                    job,
                    durationMs,
                    heapBefore / MB,
                    heapAfter / MB,
                    peak.get() / MB,
                    gcRuns() - gcRunsBefore,
                    gcTimeMs() - gcTimeBefore);

            if (gcAfterRun) {
                System.gc();
                LOG.info(
                        "Job memory [{}] heapAfterForcedGc={}MB (if still high, memory is retained)",
                        job,
                        usedHeap() / MB);
            }
        }
    }

    private static long usedHeap() {
        var runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private static long gcRuns() {
        return ManagementFactory.getGarbageCollectorMXBeans().stream()
                .mapToLong(GarbageCollectorMXBean::getCollectionCount)
                .filter(count -> count > 0)
                .sum();
    }

    private static long gcTimeMs() {
        return ManagementFactory.getGarbageCollectorMXBeans().stream()
                .mapToLong(GarbageCollectorMXBean::getCollectionTime)
                .filter(time -> time > 0)
                .sum();
    }
}
