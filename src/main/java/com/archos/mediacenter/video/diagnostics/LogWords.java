package com.archos.mediacenter.video.diagnostics;

import ch.qos.logback.classic.pattern.ThrowableHandlingConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import java.util.regex.Pattern;

/**
 * What goes into Android's log and the app's own: the line as it was written, its failure's trace after it, and no
 * server's address in either (health check 35). The libraries write the address of whatever they couldn't open in some
 * two hundred places, so it is taken out here, where every line passes. Named in the logback files as "words".
 */
public final class LogWords extends ThrowableHandlingConverter
{
    private static final String SERVER = "$1[server]";
    private static final Pattern ADDRESS = Pattern.compile("(?i)\\b([a-z][a-z0-9+.-]*://)[^/\\s\"',)\\]}]+");
    private static final Pattern NAMED = Pattern.compile("(?i)(UnknownHostException: |resolve host \"?|connect to /?)"
                                                         + "(?!\\[server\\])[^\\s\":]+");

    /** The words without the servers in them. */
    public static String clean(String words)
    {
        if (words == null || words.isEmpty())
        {
            return "";
        }
        return NAMED.matcher(ADDRESS.matcher(words).replaceAll(SERVER)).replaceAll(SERVER);
    }

    @Override
    public String convert(ILoggingEvent event)
    {
        String words = event.getFormattedMessage();
        if (event.getThrowableProxy() != null)
        {
            words += "\n" + ThrowableProxyUtil.asString(event.getThrowableProxy());
        }
        return clean(words);
    }
}
