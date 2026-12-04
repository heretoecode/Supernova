package com.archos.mediacenter.video.leanback.files;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * P6 (b) (owner, 27 Nov 2026): a sanity check after every match. "Only Fools and Horses - S01E05 - A Slow Bus to
 * Chingford.mp4" matched as Surfside 6 must not pass quietly. A match looks wrong only when no meaningful word of the
 * name written in the file, nor of its folder, appears in the matched title, so release clutter ("1080p", "WEB")
 * never flags a right match. "It's right" in Library Care dismisses a false alarm.
 */
final class MatchSanity
{
    private static final Pattern EPISODE = Pattern.compile("(?i)[ ._-]s(\\d{1,2})[ ._-]?e(\\d{1,3})");
    private static final Pattern YEAR = Pattern.compile("[ ._(\\[-](19|20)\\d\\d");
    /** R13 (0.158.20): every pattern compiled once; compiling one per word froze the Files page for seconds. */
    private static final Pattern EXTENSION = Pattern.compile("\\.[A-Za-z0-9]{2,4}$");
    private static final Pattern BRACKETS = Pattern.compile("[\\[{][^\\]}]*[\\]}]");
    private static final Pattern SPLIT = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern NUMBERED = Pattern.compile("s\\d+e\\d+|\\d+");
    /** R13: how often the check ran on the main thread (a test reads it; it must stay 0 on the Files page). */
    static volatile int mainThreadRuns;
    private static final Set<String> QUIET = new HashSet<>(java.util.Arrays.asList(
        "the", "and", "for", "with", "from", "season", "episode", "part", "complete", "series", "show",
        "720p", "1080p", "2160p", "4k", "uhd", "hdr", "web", "webrip", "webdl", "bluray", "remux", "x264", "x265",
        "hevc", "h264", "h265", "aac", "ddp", "atmos", "proper", "repack", "tmdbid", "tmdb", "imdbid", "tvdbid"));

    private MatchSanity()
    {
    }

    /** The show or film name written in a file or folder name: before SxxEyy, or before the year. */
    static String writtenName(String name)
    {
        if (name == null)
            return "";
        String stripped = EXTENSION.matcher(name).replaceAll("");
        String plain = BRACKETS.matcher(stripped).replaceAll(" ");
        Matcher episode = EPISODE.matcher(plain);
        if (episode.find())
            return plain.substring(0, episode.start());
        Matcher year = YEAR.matcher(plain);
        if (year.find() && year.start() > 0)
            return plain.substring(0, year.start());
        return plain;
    }

    static Set<String> words(String text)
    {
        Set<String> found = new HashSet<>();
        if (text == null)
            return found;
        for (String word : SPLIT.split(text.toLowerCase(Locale.ROOT)))
            if (word.length() >= 3 && !QUIET.contains(word) && !NUMBERED.matcher(word).matches())
                found.add(word);
        return found;
    }

    /** True when neither the file's nor the folder's written name shares a meaningful word with the matched title. */
    static boolean looksWrong(String fileName, String folderName, String matchedTitle)
    {
        noteThread();
        Set<String> title = words(matchedTitle);
        if (title.isEmpty())
            return false;
        Set<String> written = words(writtenName(fileName));
        written.addAll(words(writtenName(folderName)));
        if (written.isEmpty())
            return false;
        for (String word : written)
            if (title.contains(word))
                return false;
        return true;
    }

    private static void noteThread()
    {
        try
        {
            android.os.Looper main = android.os.Looper.getMainLooper();
            if (main != null && main.getThread() == Thread.currentThread())
                mainThreadRuns++;
        }
        catch (RuntimeException notOnAndroid)
        {
            // Plain JVM tests have no main looper: nothing to note.
        }
    }
}
