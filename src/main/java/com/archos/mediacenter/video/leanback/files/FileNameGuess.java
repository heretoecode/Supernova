package com.archos.mediacenter.video.leanback.files;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What a file that isn't matched yet looks like, from its name alone. */
final class FileNameGuess
{
    private static final Pattern EXTENSION = Pattern.compile("\\.[A-Za-z0-9]{2,4}$");
    private static final Pattern EPISODE =
        Pattern.compile("(?i)[ ._-]s(\\d{1,2})[ ._-]?e(\\d{1,3})");
    private static final Pattern YEAR = Pattern.compile("[ ._(\\[-](19|20)\\d\\d");
    private static final Pattern SEPARATORS = Pattern.compile("[._]+");

    private FileNameGuess()
    {
    }

    /**
     * The best guess from the file name (FILES.md, tv/20b): "Looks like Blue Planet III · S1 E2 · from the file
     * name", or "No guess yet · <where>".
     */
    static String of(String fileName, String where)
    {
        String name = fileName == null ? "" : EXTENSION.matcher(fileName).replaceAll("");
        Matcher episode = EPISODE.matcher(name);
        String title = name;
        String tail = "";
        if (episode.find())
        {
            title = name.substring(0, episode.start());
            tail = " · S" + Integer.parseInt(episode.group(1)) + " E" + Integer.parseInt(episode.group(2));
        }
        else
        {
            Matcher year = YEAR.matcher(name);
            if (year.find())
            {
                title = name.substring(0, year.start());
            }
        }
        title = SEPARATORS.matcher(title).replaceAll(" ").trim();
        if (title.isEmpty() || title.length() < 2)
        {
            return "No guess yet" + (where == null || where.isEmpty() ? "" : " · " + where);
        }
        return "Looks like " + title + tail + " · from the file name";
    }
}
