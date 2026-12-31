package com.archos.mediacenter.video.diagnostics;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * R338: takes where things are out of a text for the report: files and folders (the spaces in their names included),
 * web and network addresses, and the names of your own servers. What went wrong with them stays readable.
 */
final class DiagnosticLocations
{
    static final String PATH = "[path]";
    static final String LOCATION = "[location]";
    private static final String ADDRESS = "[address]";
    private static final String SERVER = "[server]";

    /** Where a file's name ends when words follow it. */
    private static final Set<String> FILES = new HashSet<>(Arrays.asList(
        "mkv", "mk3d", "mka", "mp4", "m4v", "avi", "divx", "mov", "wmv", "mpg", "mpeg", "m2ts", "mts", "ts", "iso", "img",
        "vob", "flv", "webm", "ogm", "3gp", "strm", "srt", "ass", "ssa", "sub", "idx", "sup", "smi", "vtt", "nfo", "jpg",
        "jpeg", "png", "webp", "gif", "bmp", "zip", "json", "xml", "txt", "log", "db", "so", "apk", "part", "tmp", "bak",
        "mp3", "m4a", "aac", "ac3", "eac3", "dts", "flac", "ogg", "wav"));
    /** A server's number, with the name before it if there is one: nas/192.0.2.4. */
    private static final Pattern NUMBER =
        Pattern.compile("(?i)(?<![a-z0-9_.-])(?:([a-z0-9][a-z0-9_.-]*+)?/)?\\d{1,3}(?:\\.\\d{1,3}){3}(?![\\d.]*\\d)");
    /** A server's name where Android, OkHttp or the SSH library says one: resolve host "nas", connect to nas:445. */
    private static final Pattern NAME = Pattern.compile(
        "(?i)(resolve host \"|for `|connect to )(?:(?<=[\"`])([^\"`\\r\\n]+)"
        + "|([a-z0-9][a-z0-9_-]*+(?:(?:\\.[a-z0-9_-]+)+|(?=[:/]\\d))))");
    /** #351: a number of the newer kind (nas/2001:db8::5%wlan0), where it holds "::" or all eight parts. */
    private static final Pattern LONG_NUMBER =
        Pattern.compile("(?i)(?<![a-z0-9_.:-])(?:([a-z0-9][a-z0-9_.-]*+)?/)?([0-9a-f:]{3,39}+)(?:%[a-z0-9]++)?"
                        + "(?![a-z0-9_])");
    /** #351: a failure that is only a name (UnknownHostException: nas), or says it before what is wrong with it. */
    private static final Pattern BARE_NAME = Pattern.compile("(?i)(UnknownHostException: |UnknownHostKey: "
        + "|HostKey has been changed: |CLEARTEXT communication to |Hostname )"
        + "([a-z0-9_-]++(?:\\.[a-z0-9_-]++)*+)(?! (?!not ))");
    /** #351: whom a server's certificate was made out to. */
    private static final Pattern CERTIFICATE =
        Pattern.compile("(?i)(\\bCN=)[^,\\r\\n]+|(\\bsubjectAltNames: )\\[[^\\]\\r\\n]*\\]");
    /** The services everybody uses: which one didn't answer helps, and says nothing about anybody. */
    private static final Pattern SERVICE = Pattern.compile(
        "(?i)(?:.+\\.)?(?:themoviedb\\.org|tmdb\\.org|thetvdb\\.com|trakt\\.tv|omdbapi\\.com|opensubtitles\\.(?:com|org)"
        + "|introdb\\.app|theintrodb\\.org|put\\.io|youtube\\.com|ytimg\\.com|googlevideo\\.com|google\\.com"
        + "|googleapis\\.com|github\\.com)");
    /** A reason after a file's name: ": open failed", ": STATUS_ACCESS_DENIED"; not "Alien: Romulus". */
    private static final Pattern REASON = Pattern.compile(":\\s+(?=[a-z]|[A-Z]{2})");
    /** Another place in the same sentence: "copied smb://nas/films to /storage/…". */
    private static final Pattern ANOTHER = Pattern.compile("\\s(?=[A-Za-z][A-Za-z0-9+.-]*+://"
        + "|/(?:storage|data|sdcard|mnt|system|vendor|product|apex|proc|dev|cache|tmp)/)");
    private static final Pattern ESCAPED = Pattern.compile("\\\\+/");

    private DiagnosticLocations()
    {
    }

    /** A server's number and nothing else: 192.0.2.4. */
    static boolean isNumber(String value)
    {
        return value.length() > 6 && value.length() < 16 && Character.isDigit(value.charAt(0))
            && NUMBER.matcher(value).matches();
    }

    static String clean(String value)
    {
        boolean slashes = value.indexOf('/') >= 0 || value.contains("\\\\");
        String text = slashes ? ESCAPED.matcher(value).replaceAll("/") : value;
        text = servers(text);
        return slashes ? paths(text) : text;
    }

    private static String servers(String text)
    {
        Matcher number = NUMBER.matcher(text);
        StringBuffer clean = new StringBuffer(text.length());
        while (number.find())
        {
            number.appendReplacement(clean, Matcher.quoteReplacement(address(number.group(1))));
        }
        number.appendTail(clean);
        Matcher name = NAME.matcher(longNumbers(clean.toString()));
        StringBuffer named = new StringBuffer(clean.length());
        while (name.find())
        {
            String server = name.group(2) != null ? name.group(2) : name.group(3);
            name.appendReplacement(named, Matcher.quoteReplacement(name.group(1) + shown(server)));
        }
        return bareNames(name.appendTail(named).toString());
    }

    private static String longNumbers(String text)
    {
        Matcher number = LONG_NUMBER.matcher(text);
        StringBuffer clean = new StringBuffer(text.length());
        while (number.find())
        {
            String parts = number.group(2);
            // Not String.chars(): Android 6 hasn't got it (lint).
            String digits = parts.replace(":", "");
            boolean full = parts.length() - digits.length() == 7;
            boolean address = (full || parts.contains("::")) && !digits.isEmpty();
            String said = address ? address(number.group(1)) : number.group();
            number.appendReplacement(clean, Matcher.quoteReplacement(said));
        }
        return number.appendTail(clean).toString();
    }

    private static String bareNames(String text)
    {
        Matcher name = BARE_NAME.matcher(text);
        StringBuffer clean = new StringBuffer(text.length());
        while (name.find())
        {
            name.appendReplacement(clean, Matcher.quoteReplacement(name.group(1) + shown(name.group(2))));
        }
        Matcher certificate = CERTIFICATE.matcher(name.appendTail(clean).toString());
        StringBuffer hidden = new StringBuffer(clean.length());
        while (certificate.find())
        {
            String label = certificate.group(1) != null ? certificate.group(1) : certificate.group(2);
            certificate.appendReplacement(hidden, Matcher.quoteReplacement(label + SERVER));
        }
        return certificate.appendTail(hidden).toString();
    }

    /** A number with the name before it: the name stays only when it is a service's. */
    private static String address(String name)
    {
        return (known(name) ? name + "/" : "") + ADDRESS;
    }

    private static String shown(String server)
    {
        return known(server) ? server : SERVER;
    }

    private static boolean known(String server)
    {
        return server != null && SERVICE.matcher(server).matches();
    }

    private static String paths(String text)
    {
        StringBuilder clean = new StringBuilder(text.length());
        Ahead ahead = new Ahead(text);
        int at = 0;
        int taken = 0;
        int line = -1;
        while (at < text.length())
        {
            line = at < line ? line : lineEnd(text, at);
            int scheme = scheme(text, at, taken);
            boolean path = scheme < 0 && startsPath(text, at);
            if (scheme < 0 && !path)
            {
                clean.append(text.charAt(at));
                at++;
                continue;
            }
            int start = path ? at : at - scheme;
            clean.setLength(clean.length() - (at - start));
            clean.append(path ? PATH : LOCATION);
            at = Math.max(at + 1, end(ahead, start, at, line));
            taken = at;
        }
        return clean.toString();
    }

    /** How long the word before "://" is, where one starts; -1 where none does; 0 when it went with the path before. */
    private static int scheme(String text, int at, int taken)
    {
        if (!text.startsWith("://", at))
        {
            return -1;
        }
        int start = at;
        while (start > taken && inScheme(text.charAt(start - 1)))
        {
            start--;
        }
        return start == at && (at == 0 || at != taken) ? -1 : at - start;
    }

    private static boolean inScheme(char c)
    {
        return c < 128 && Character.isLetterOrDigit(c) || c == '+' || c == '.' || c == '-';
    }

    /** "/storage/…", "=/storage/…", "(/storage/…", "//server/…" and "\\server\…"; not "video/avc", "1920/1080" or "a / b". */
    private static boolean startsPath(String text, int at)
    {
        char c = text.charAt(at);
        if (c != '/' && c != '\\')
        {
            return false;
        }
        char before = at == 0 ? ' ' : text.charAt(at - 1);
        if (Character.isLetterOrDigit(before) || "/\\]<_.-%)".indexOf(before) >= 0)
        {
            return false;
        }
        int next = at + 1 < text.length() && text.charAt(at + 1) == c ? at + 2 : at + 1;
        if (c == '\\' && next == at + 1 || next >= text.length())
        {
            return false;
        }
        char first = text.charAt(next);
        return !Character.isWhitespace(first) && first != '/' && first != '\\' && first != '"' && first != '>';
    }

    /** Where the path or address that starts here ends, at the latest where its line does. */
    private static int end(Ahead ahead, int start, int from, int lineEnd)
    {
        String text = ahead.text;
        int line = lineEnd;
        int close = ahead.opensOnly(start, line) ? -1 : closing(text, start, line);
        if (close >= 0)
        {
            return close;
        }
        line = Math.min(line, ahead.quote(from));
        int last = ahead.firstFileEnd(from, line);
        Matcher another = ANOTHER.matcher(text).region(from, last > 0 ? last : line);
        if (another.find())
        {
            line = another.start();
        }
        else if (last > 0)
        {
            return last;
        }
        int slash = line - 1;
        while (slash > from && text.charAt(slash) != '/' && text.charAt(slash) != '\\')
        {
            slash--;
        }
        Matcher reason = REASON.matcher(text).region(Math.min(line, Math.max(slash, from + 1)), line);
        if (reason.find())
        {
            return reason.start();
        }
        // The whole line is a path, or it is one in a sentence: then its last name ends at a space.
        if (start == 0 || text.charAt(start - 1) == '\n')
        {
            return line;
        }
        int space = Math.max(slash, from) + 1;
        while (space < line && !Character.isWhitespace(text.charAt(space)))
        {
            space++;
        }
        return space;
    }

    private static int lineEnd(String text, int from)
    {
        int end = from;
        while (end < text.length() && text.charAt(end) != '\n' && text.charAt(end) != '\r')
        {
            end++;
        }
        return end;
    }

    /** For '/storage/My Film' or (/storage/My Film): where the quote or bracket closes; -1 when there is none. */
    private static int closing(String text, int start, int line)
    {
        char open = start == 0 ? ' ' : text.charAt(start - 1);
        if (open != '"' && open != '\'' && open != '`' && open != '(')
        {
            return -1;
        }
        int depth = 0;
        for (int at = start; at < line; at++)
        {
            char c = text.charAt(at);
            if (open == '(' && c == '(')
            {
                depth++;
            }
            else if (open == '(' && c == ')' && depth-- == 0)
            {
                return at;
            }
            else if (c == open && open != '(' && !letterAfter(text, at))
            {
                return text.charAt(at - 1) == '\\' ? at - 1 : at;
            }
        }
        return -1;
    }

    /** The apostrophe in "Ocean's Eleven" closes nothing. */
    private static boolean letterAfter(String text, int at)
    {
        return text.charAt(at) == '\'' && at + 1 < text.length() && Character.isLetterOrDigit(text.charAt(at + 1));
    }

    /** Where the ending that starts at this dot ends, if it is a file's and the name ends there; else -1. */
    private static int fileEnd(String text, int dot, int line)
    {
        int end = dot + 1;
        while (end < line && end - dot <= 5 && Character.isLetterOrDigit(text.charAt(end)))
        {
            end++;
        }
        boolean over = end == line || " \t:;,)]}'`|".indexOf(text.charAt(end)) >= 0;
        return over && FILES.contains(text.substring(dot + 1, end).toLowerCase(Locale.ROOT)) ? end : -1;
    }
    /**
     * What comes next in a text read from its start to its end, kept until the reading has passed it: looked for anew
     * from every path, a crash's text full of paths took a time that grew with the square of its length.
     */
    private static final class Ahead
    {
        final String text;
        private int quote = -1;
        private int line = -1;
        private int dot = -1;
        private int fileEnd = -1;
        private int bracketLine = -1;
        private int bracket = -1;

        Ahead(String text)
        {
            this.text = text;
        }

        /** The next double quote; the end of the text when there is none. */
        int quote(int from)
        {
            if (quote < from)
            {
                int next = text.indexOf('"', from);
                quote = next < 0 ? text.length() : next;
            }
            return quote;
        }

        /** Where the first file's name in this part of the line ends; -1 when there is none. */
        int firstFileEnd(int from, int to)
        {
            if (line == to && dot >= from)
            {
                return fileEnd;
            }
            line = to;
            fileEnd = -1;
            for (dot = from; dot < to; dot++)
            {
                if (text.charAt(dot) != '.')
                {
                    continue;
                }
                fileEnd = DiagnosticLocations.fileEnd(text, dot, to);
                if (fileEnd > 0)
                {
                    return fileEnd;
                }
            }
            return -1;
        }

        /** Whether the path stands after a bracket which the rest of its line never closes. */
        boolean opensOnly(int start, int to)
        {
            if (start == 0 || text.charAt(start - 1) != '(')
            {
                return false;
            }
            if (bracketLine != to)
            {
                bracketLine = to;
                bracket = text.lastIndexOf(')', to - 1);
            }
            return bracket < start;
        }
    }
}
