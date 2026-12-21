package com.archos.mediacenter.video.browser.adapters.object;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The stray years (owner, 17 Dec 2026). The library database wants every show's name to be unique, so the scraper files
 * a second show of the same name as "Name 2019". That year is a filing label: on screen the year belongs in the facts
 * line only. Only the show's own premiere year is taken off, so "Station 1923" (made in 2020) keeps its number.
 */
public final class ShowTitles
{
    private static final Map<String, String> SHOWN = new ConcurrentHashMap<>();

    private ShowTitles()
    {
    }

    /** The name to show for a stored one, with the year it first aired (0 when not known); remembered. */
    public static String shown(String stored, int premiered)
    {
        if (stored == null || premiered < 1900)
        {
            return shown(stored);
        }
        String plain = without(stored, premiered);
        if (!plain.equals(stored))
        {
            SHOWN.put(stored, plain);
        }
        return plain;
    }

    /** The name to show where the premiere year isn't at hand: as learnt from the show itself. */
    public static String shown(String stored)
    {
        return stored == null ? null : SHOWN.getOrDefault(stored, stored);
    }

    /** "Harbour Lights 2019" or "Harbour Lights (2019)" from 2019 → "Harbour Lights"; never an empty name. Pure. */
    static String without(String stored, int premiered)
    {
        String year = String.valueOf(premiered);
        String name = stored;
        String cut = cutYear(name, year);
        // Twice when the file's own year was filed as well ("Harbour Lights 2019 2019").
        while (!cut.isEmpty() && !cut.equals(name))
        {
            name = cut;
            cut = cutYear(name, year);
        }
        return name;
    }

    private static String cutYear(String name, String year)
    {
        if (name.endsWith(" (" + year + ")"))
        {
            return name.substring(0, name.length() - year.length() - 3).trim();
        }
        return name.endsWith(" " + year) ? name.substring(0, name.length() - year.length() - 1).trim() : name;
    }
}
