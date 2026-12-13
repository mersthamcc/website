package cricket.merstham.website.frontend.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

/**
 * Static placeholder pages for club sections that do not have a data source yet (live streams,
 * fantasy league, sponsors, management, documents and the contact form). The views live in the
 * active theme; functionality will be wired up later.
 */
@Controller
public class StaticContentController {

    @GetMapping(value = "/live", name = "live")
    public ModelAndView live() {
        return new ModelAndView("static/live");
    }

    @GetMapping(value = "/fantasy", name = "fantasy")
    public ModelAndView fantasy() {
        return new ModelAndView("static/fantasy");
    }

    @GetMapping(value = "/sponsors", name = "sponsors")
    public ModelAndView sponsors() {
        return new ModelAndView("static/sponsors");
    }

    @GetMapping(value = "/management", name = "management")
    public ModelAndView management() {
        return new ModelAndView("static/management");
    }

    @GetMapping(value = "/documents", name = "documents")
    public ModelAndView documents() {
        return new ModelAndView("static/documents");
    }

    @GetMapping(value = "/contact", name = "contact")
    public ModelAndView contact() {
        return new ModelAndView("static/contact");
    }
}
