package com.archos.mediacenter.video.diagnostics;

import ch.qos.logback.classic.pattern.ThrowableHandlingConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What goes into Android's log and the app's own: the line as it was written, its failure's trace after it, and no
 * server's address in either (health check 35). The libraries write the address of whatever they couldn't open in some
 * two hundred places, so it is taken out here, where every line passes. Named in the logback files as "words".
 */
public final class LogWords extends ThrowableHandlingConverter
{
    private static final String SERVER = "$1[server]";
    private static final Pattern ADDRESS = Pattern.compile("(?i)\\b([a-z][a-z0-9+.-]{0,20}+://)[^/\\s\"',)\\]}]++");
    private static final Pattern NAMED = Pattern.compile("(?i)(UnknownHostException: |resolve host \"?|connect to /?)"
                                                         + "(?!\\[server\\])[^\\s\":]+");

    /** The words without the servers in them. */
    public static String clean(String words)
    {
        if (words == null || words.isEmpty())
        {
            return "";
        }
        String rest = ADDRESS.matcher(words).replaceAll(SERVER);
        Matcher address = ADDRESS.matcher(words);
        while (address.find())
        {
            rest = without(nameOf(address.group().substring(address.group(1).length())), rest);
        }
        return NAMED.matcher(rest).replaceAll(SERVER);
    }

    /** The server alone, of "user:word@server:port". */
    private static String nameOf(String authority)
    {
        String server = authority.substring(authority.lastIndexOf('@') + 1);
        int port = server.startsWith("[") ? -1 : server.indexOf(':');
        return port < 0 ? server : server.substring(0, port);
    }

    /** A line that gives an address often says the server again, in its failure's own words: "failed (server". */
    private static String without(String server, String words)
    {
        if (server.isEmpty())
        {
            return words;
        }
        String whole = "(?i)(?<![a-z0-9.-])" + Pattern.quote(server) + "(?![a-z0-9-])";
        return words.replaceAll(whole, Matcher.quoteReplacement("[server]"));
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
