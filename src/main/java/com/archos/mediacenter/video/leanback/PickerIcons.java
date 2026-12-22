package com.archos.mediacenter.video.leanback;

import android.graphics.Path;
import android.graphics.drawable.Drawable;

import androidx.core.graphics.PathParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The one icon picker's icons for users, tags and Home rows (USERS_TAGS.md, `users-tags-v8/tv/17`): people, occasions
 * and the genres. An icon is kept by its name in the picker ("Christmas tree"), which is also what its row says.
 */
public final class PickerIcons
{
    public static final String PERSON = "Person";
    public static final String TWO_PEOPLE = "Two people";
    public static final String GUEST = "Guest";
    /** What a tag shows until an icon is chosen. */
    public static final String TAG = "Tag";
    /** How {@link PreviewIcon} is asked for one of these, so no name can be mistaken for one of its own. */
    public static final String MARK = "pick:";

    private static final String[][] PEOPLE = {
        {"Person", "M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M4 21a8 8 0 0 1 16 0"},
        {"Two people", "M5.8 8a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0M14.4 9a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0"
             + " -5.2 0M3 20a6 6 0 0 1 12 0M15.5 20a4.5 4.5 0 0 1 6 0"},
        {"Guest", "M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M4 21a8 8 0 0 1 16 0M9 8h6"},
        {"Child", "M9 6a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M8 21v-6l-2-3h12l-2 3v6M10 21v-4h4v4"},
        {"Rocket", "M12 2c3 3 4 7 3 12H9C8 9 9 5 12 2zM9 14l-3 4h4M15 14l3 4h-4M11 20h2M10.5 9a1.5 1.5 0 1 0"
             + " 3 0a1.5 1.5 0 1 0 -3 0"},
        {"Flower", "M9.8 10a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0M12 7.8c0-3 3-4 3-1s-3 3-3 3M14.2 10c3 0"
             + " 4 3 1 3s-3-3-3-3M12 12.2c0 3-3 4-3 1s3-3 3-3M9.8 10c-3 0-4-3-1-3s3 3 3 3M12 14v7M12 18l"
             + "3-2"},
        {"Star", "M12 3l2.8 5.8 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.3l1-6.2L3 9.7l6.2-.9z"},
        {"Crown", "M3 8l4 4 5-7 5 7 4-4-2 11H5z"},
        {"Cat", "M5 4l3 4h8l3-4v10a7 7 0 0 1-14 0zM9.5 13h.01M14.5 13h.01M11 16h2"},
        {"Dog", "M6 5c-2 0-3 4-2 6l2-1M18 5c2 0 3 4 2 6l-2-1M6 9a6 7 0 0 0 12 0V7a6 4 0 0 0-12 0zM10 11h."
             + "01M14 11h.01M11 15h2"},
        {"Coffee", "M4 9h12v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM16 11h2a2 2 0 0 1 0 4h-2M8 3v3M12 3v3"},
        {"Gamepad", "M7 7h10a5 5 0 0 1 5 5v1a5 5 0 0 1 -5 5h-10a5 5 0 0 1 -5 -5v-1a5 5 0 0 1 5 -5zM7 11v3M5.5"
             + " 12.5h3M15 12h.01M17.5 13.5h.01"},
        {"Football", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M12 7l4 3-1.5 4.5h-5L8 10zM12 7V3M16 10l4-1M14.5 14."
             + "5l2 4M9.5 14.5l-2 4M8 10L4 9"},
    };
    private static final String[][] OCCASIONS = {
        {"Christmas tree", "M12 2l5 7h-3l5 7h-6v5h-2v-5H5l5-7H7z"},
        {"Snowflake", "M12 2v20M3.3 7l17.4 10M3.3 17L20.7 7M9 4l3 2 3-2M9 20l3-2 3 2"},
        {"Pumpkin", "M12 7c-5 0-8 2.5-8 7s3 7 8 7 8-2.5 8-7-3-7-8-7zM12 7c-2 2-2 12 0 14M12 7c2 2 2 12 0 14M1"
             + "2 7c0-2 1-4 3-4"},
        {"Sun", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17"
             + ".7l1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"},
        {"Moon", "M20 14A8 8 0 1 1 10 4a7 7 0 0 0 10 10z"},
        {"Popcorn", "M6 9h12l-1.5 12h-9zM10 9l.5 12M14 9l-.5 12M6 9a2.5 2.5 0 0 1 3-4 3 3 0 0 1 6 0 2.5 2.5 0"
             + " 0 1 3 4"},
        {"Film reel", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M10.2 7.5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0M1"
             + "0.2 16.5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0M5.7 12a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1"
             + " 0 -3.6 0M14.7 12a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0"},
        {"Bookmark", "M6 3h12v18l-6-4-6 4z"},
    };
    /** Drawn here, not offered in the picker. */
    private static final String[][] OTHERS = {
        {"Tag", "M3 12V4h8l10 10-8 8zM6.3 7.5a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0"},
        {"From", "M3 12h13M12 7l5 5-5 5M20 5v14"},
        {"Until", "M21 12H8M12 7l-5 5 5 5M4 5v14"},
        {"Select", "M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1 -3 3h-10a3 3 0 0 1 -3 -3v-10a3 3 0 0 1 3 -3zM8 12l3 3"
             + " 5-6"},
        {"Monitor", "M4.5 4h15a1.5 1.5 0 0 1 1.5 1.5v9a1.5 1.5 0 0 1 -1.5 1.5h-15a1.5 1.5 0 0 1 -1.5 -1.5v-9a"
             + "1.5 1.5 0 0 1 1.5 -1.5zM8 20h8M12 16v4"},
        {"Lock", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z"
             + "M8 11V7a4 4 0 0 1 8 0v4"},
        {"Wand", "M4 20L16 8M14 4v3M18 6h-3M20 10h-3M18 2v2"},
    };
    private static final Map<String, String> PATHS = new HashMap<>();
    private static final Map<String, Path> DRAWN = new HashMap<>();

    static
    {
        for (String[][] group : new String[][][] {PEOPLE, OCCASIONS, OTHERS})
        {
            for (String[] icon : group)
            {
                PATHS.put(icon[0].toLowerCase(Locale.ROOT), icon[1]);
            }
        }
    }

    private PickerIcons()
    {
    }

    /** The picker's headed groups, in order. */
    static Map<String, List<String>> groups()
    {
        Map<String, List<String>> groups = new java.util.LinkedHashMap<>();
        groups.put("People", names(PEOPLE));
        groups.put("Occasions", names(OCCASIONS));
        List<String> genres = new ArrayList<>();
        Collections.addAll(genres, PreviewGenres.NAMES);
        groups.put("Genres", genres);
        return groups;
    }

    private static List<String> names(String[][] group)
    {
        List<String> names = new ArrayList<>();
        for (String[] icon : group)
        {
            names.add(icon[0]);
        }
        return names;
    }

    /** What to ask {@link PreviewIcon#of} for: an icon's name in the picker, or the plain tag for none. */
    public static String mark(String name)
    {
        if (name == null || name.isEmpty())
        {
            return MARK + TAG;
        }
        return PreviewGenres.known(name) ? name : MARK + name;
    }

    /** One of the picker's icons, a genre's included. */
    public static boolean known(String name)
    {
        return name != null && !name.isEmpty()
            && (PreviewGenres.known(name) || PATHS.containsKey(name.toLowerCase(Locale.ROOT)));
    }

    public static Drawable drawable(String name)
    {
        return PreviewIcon.of(mark(name));
    }

    /** The lines of one of these icons on a 24 × 24 square; null for a name that isn't one. */
    static synchronized Path path(String name)
    {
        String key = name.toLowerCase(Locale.ROOT);
        String lines = PATHS.get(key);
        if (lines == null)
        {
            return null;
        }
        return DRAWN.computeIfAbsent(key, k -> PathParser.createPathFromPathData(lines));
    }
}
