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
            String service = known(number.group(1)) ? number.group(1) + "/" : "";
            number.appendReplacement(clean, Matcher.quoteReplacement(service + ADDRESS));
        }
        number.appendTail(clean);
        Matcher name = NAME.matcher(clean.toString());
        StringBuffer named = new StringBuffer(clean.length());
        while (name.find())
        {
            String server = name.group(2) != null ? name.group(2) : name.group(3);
            String said = known(server) ? server : SERVER;
            name.appendReplacement(named, Matcher.quoteReplacement(name.group(1) + said));
        }
        return name.appendTail(named).toString();
    }

    private static boolean known(String server)
    {
        return server != null && SERVICE.matcher(server).matches();
    }

    private static String paths(String text)
    {
        StringBuilder clean = new StringBuilder(text.length());
        int at = 0;
        int line = -1;
        while (at < text.length())
        {
            line = at < line ? line : lineEnd(text, at);
            int scheme = scheme(text, at);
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
            at = Math.max(at + 1, end(text, start, at, line));
        }
        return clean.toString();
    }

    /** How long the word before "://" is, where one starts; -1 where none does. */
    private static int scheme(String text, int at)
    {
        if (!text.startsWith("://", at))
        {
            return -1;
        }
        int start = at;
        while (start > 0 && inScheme(text.charAt(start - 1)))
        {
            start--;
        }
        return start == at ? -1 : at - start;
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
    private static int end(String text, int start, int from, int lineEnd)
    {
        int line = lineEnd;
        int close = closing(text, start, line);
        if (close >= 0)
        {
            return close;
        }
        int quote = text.indexOf('"', from);
        if (quote >= 0 && quote < line)
        {
            line = quote;
        }
        int last = firstFileEnd(text, from, line);
        Matcher another = ANOTHER.matcher(text).region(from, last > 0 ? last : line);
        if (another.find())
        {
            line = another.start();
        }
        else if (last > 0)
        {
            return last;
        }
        int slash = Math.max(text.lastIndexOf('/', line - 1), text.lastIndexOf('\\', line - 1));
        Matcher reason = REASON.matcher(text).region(Math.max(slash, from + 1), line);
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

    /** Where the first file's name in this part of the line ends; -1 when there is none. */
    private static int firstFileEnd(String text, int from, int line)
    {
        for (int dot = text.indexOf('.', from); dot >= 0 && dot < line; dot = text.indexOf('.', dot + 1))
        {
            int last = fileEnd(text, dot, line);
            if (last > 0)
            {
                return last;
            }
        }
        return -1;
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
}
