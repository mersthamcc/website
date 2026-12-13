package cricket.merstham.website.frontend.configuration;

import org.springframework.stereotype.Component;

@Component
public class CacheConfiguration {

    public static final String MEMBER_SUMMARY_CACHE = "member_summary";
    public static final String NEWS_SUMMARY_CACHE = "news_summary";
    public static final String STATIC_DATA_CACHE = "statics";
    public static final String MENU_CACHE = "menus";
}
