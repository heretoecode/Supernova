package com.archos.mediacenter.video.leanback.settings;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Settings › About's versions (P120; SETTINGS.md › About; about-redesign/tv/05, 06): each version with its date, one
 * summary line and its notes grouped by page. In release-history.json a point release starts with
 * "## 0.158.25 (11 Dec 2026): summary"; "### Home" starts a page group inside it. Versions written before P120 have
 * no groups: their notes are one plain list. Pure apart from org.json.
 */
final class AboutHistory
{
    /** The page groups in the app's order, each with its icon (P120). */
    static final String[] PAGES = {"Home", "Library pages", "Files", "Search", "Details", "Player",
                                   "Preparing playback", "Settings", "General"};
    static final String[] PAGE_ICONS = {"home", "library", "folder", "search", "details", "play",
                                        "time", "settings.gear", "general"};
    /** Notes with no page group. */
    static final String PLAIN = "";
    private static final Pattern HEADING =
        Pattern.compile("^##\\s+(\\d+(?:\\.\\d+)*)\\s*(?:\\(([^)]*)\\))?\\s*(?::\\s*(.*))?$");

    private AboutHistory()
    {
    }

    /** One version: number, date ("11 Dec 2026", or "" when unknown), summary and notes by page. */
    static final class Release
    {
        final String version;
        String date;
        String summary;
        final Map<String, List<String>> groups = new LinkedHashMap<>();

        Release(String version, String date, String summary)
        {
            this.version = version;
            this.date = date == null ? "" : date;
            this.summary = summary == null ? "" : summary;
        }

        /** The page groups that hold notes, in the app's order ("Home, Files, Details, Settings"). */
        List<String> pages()
        {
            List<String> found = new ArrayList<>();
            for (String page : PAGES)
            {
                List<String> lines = groups.get(page);
                if (lines != null && !lines.isEmpty())
                {
                    found.add(page);
                }
            }
            return found;
        }

        /** Every note, in order, whatever its group. */
        List<String> allNotes()
        {
            List<String> all = new ArrayList<>();
            for (List<String> lines : groups.values())
            {
                all.addAll(lines);
            }
            return all;
        }

        private void add(String group, String line)
        {
            List<String> lines = groups.get(group);
            if (lines == null)
            {
                lines = new ArrayList<>();
                groups.put(group, lines);
            }
            lines.add(line);
        }
    }

    /** The icon of a page group, or null for a heading that is not one of the pages. */
    static String iconOf(String page)
    {
        int at = Arrays.asList(PAGES).indexOf(page);
        return at < 0 ? null : PAGE_ICONS[at];
    }

    /** Every version, newest first: the current point releases, then each older version. */
    static List<Release> releases(JSONObject history)
    {
        List<Release> found = new ArrayList<>();
        if (history == null)
        {
            return found;
        }
        JSONObject current = history.optJSONObject("current");
        if (current != null)
        {
            read(current, found);
        }
        JSONArray older = history.optJSONArray("history");
        for (int i = 0; older != null && i < older.length(); i++)
        {
            JSONObject entry = older.optJSONObject(i);
            if (entry != null)
            {
                read(entry, found);
            }
        }
        return found;
    }

    private static void read(JSONObject entry, List<Release> into)
    {
        String version = entry.optString("version");
        String date = day(entry.optString("date"));
        JSONArray lines = entry.optJSONArray("notes");
        Release release = null;
        String group = PLAIN;
        for (int i = 0; lines != null && i < lines.length(); i++)
        {
            String line = lines.optString(i).trim();
            if (line.isEmpty())
            {
                continue;
            }
            if (line.startsWith("### "))
            {
                group = line.substring(4).trim();
                continue;
            }
            Matcher heading = HEADING.matcher(line);
            if (line.startsWith("## ") && heading.matches())
            {
                String number = heading.group(1);
                String when = heading.group(2);
                String words = heading.group(3);
                release = find(into, number);
                if (release == null)
                {
                    // A heading without its own date takes its entry's date (every version shows a date, P120).
                    release = new Release(number, when != null ? when : date, words);
                    into.add(release);
                }
                else if (words != null && !release.summary.isEmpty() && release.groups.containsKey(PLAIN))
                {
                    release.summary = release.summary + ", " + words;
                }
                group = PLAIN;
                continue;
            }
            if (line.startsWith("## "))
            {
                // A part heading without a version number: its words become a part of the summary.
                if (release == null)
                {
                    release = new Release(version, date, line.substring(3).trim());
                    into.add(release);
                }
                group = PLAIN;
                continue;
            }
            if (release == null)
            {
                release = find(into, version);
                if (release == null)
                {
                    release = new Release(version, date, "");
                    into.add(release);
                }
            }
            release.add(group, line);
        }
    }

    private static Release find(List<Release> releases, String version)
    {
        for (Release release : releases)
        {
            if (release.version.equals(version))
            {
                return release;
            }
        }
        return null;
    }

    /** "2026-11-19" → "19 Nov 2026"; anything else as it is. */
    static String day(String iso)
    {
        if (iso == null || iso.isEmpty())
        {
            return "";
        }
        try
        {
            Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(iso);
            return new SimpleDateFormat("d MMM yyyy", Locale.UK).format(parsed);
        }
        catch (Exception notADate)
        {
            return iso;
        }
    }
}
