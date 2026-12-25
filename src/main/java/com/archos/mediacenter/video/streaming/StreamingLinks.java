package com.archos.mediacenter.video.streaming;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The link each streaming service's TV app is known to open on a title (REVIEW_0158_25 R120, R154). Netflix's form
 * is documented: the title address with {@code ?source=30} in the address itself (a hidden extra alone opened
 * Netflix at its home). Prime Video takes the address as JustWatch gives it (owner's Shield, 25 Dec 2026, #275).
 * Disney+ takes none: it shows an error of its own, so it is only ever opened. The other services have no published
 * TV title link; their forms are found with "Test streaming links" on the Shield and added here one by one. Until
 * then they get the address as JustWatch gives it, then the app's search, then the app, and their pill says "Open
 * <service>" so it never promises the title.
 */
public final class StreamingLinks
{
    private static final Pattern NETFLIX_TITLE = Pattern.compile("/title/(\\d+)");

    /** The route a hand-off took, for the report. */
    public static final String TITLE_LINK = "title_link";
    public static final String APP_SEARCH = "app_search";
    public static final String APP_HOME = "app_home";

    private StreamingLinks()
    {
    }

    /** The address to hand to the service's app: its known title form, or the address unchanged. */
    public static String forApp(String service, String url)
    {
        if (url == null || url.isEmpty())
        {
            return "";
        }
        if (isNetflix(service))
        {
            Matcher title = NETFLIX_TITLE.matcher(url);
            if (title.find())
            {
                return "https://www.netflix.com/title/" + title.group(1) + "?source=30";
            }
        }
        return url;
    }

    /** True where the table holds a title link the service's TV app is known to open. */
    public static boolean opensTitle(String service)
    {
        return isNetflix(service) || isPrime(service);
    }

    /** False where the app answers a title's address, or a search, with an error of its own: it is only opened. */
    static boolean takesTitles(String service)
    {
        return !named(service, "disney");
    }

    /** The pill's words: the service where it opens the title; "Open <service>" where it can't promise that. */
    public static String pill(String service)
    {
        if (service == null || service.isEmpty())
        {
            return "";
        }
        return opensTitle(service) ? service : "Open " + service;
    }

    private static boolean isNetflix(String service)
    {
        return named(service, "netflix");
    }

    /** Not a channel bought inside Prime Video ("MGM Plus Amazon Channel"). */
    private static boolean isPrime(String service)
    {
        return named(service, "prime video");
    }

    private static boolean named(String service, String name)
    {
        return service != null && service.toLowerCase(Locale.ROOT).contains(name);
    }

    /**
     * Known titles for "Test streaming links" (Settings › Diagnostics): one long-running title per service, by its
     * TMDB number, so the owner can see on the Shield which apps land on the title.
     */
    public static final String[][] TEST_TITLES = {
        {"Netflix", "tv", "66732", "Stranger Things"},
        {"Amazon Prime Video", "tv", "76479", "The Boys"},
        {"Disney Plus", "tv", "82856", "The Mandalorian"},
        {"Apple TV Plus", "tv", "97546", "Ted Lasso"},
        {"Paramount Plus", "tv", "103516", "Star Trek: Strange New Worlds"},
        {"Now TV", "tv", "94997", "House of the Dragon"}
    };
}
