package com.archos.mediacenter.video.leanback.details;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * R54 (owner, 11 Dec): the genres changed order twice on the way into Details. A title's genre line, once drawn, keeps
 * its order; a later source with the same genres in another order changes nothing, and one with new genres only adds
 * them at the end.
 */
final class GenreOrder
{
    private static String title = "";
    private static String shown = "";

    private GenreOrder()
    {
    }

    static synchronized String keep(String forTitle, String genres)
    {
        String safe = genres == null ? "" : genres.trim();
        if (forTitle == null || !forTitle.equals(title))
        {
            title = forTitle == null ? "" : forTitle;
            shown = safe;
            return safe;
        }
        if (shown.isEmpty())
        {
            shown = safe;
            return safe;
        }
        Set<String> kept = new LinkedHashSet<>(split(shown));
        Set<String> lower = new LinkedHashSet<>();
        for (String name : kept)
            lower.add(name.toLowerCase(Locale.ROOT));
        for (String name : split(safe))
        {
            if (lower.add(name.toLowerCase(Locale.ROOT)))
                kept.add(name);
        }
        shown = String.join(", ", kept);
        return shown;
    }

    private static Set<String> split(String genres)
    {
        Set<String> names = new LinkedHashSet<>();
        for (String name : genres.split("\\s*[,|]\\s*"))
        {
            if (!name.trim().isEmpty())
                names.add(name.trim());
        }
        return names;
    }
}
