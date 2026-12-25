package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * The lists a library choice is made from, one of each for the whole app: Years (R249), Genres (R258, R261), Studios /
 * Networks (R258) and Original language (R259). Filters, an own page's Customise and Home's row settings all open these.
 */
public final class LibraryLists
{
    /** The language key of titles nobody gave a language: "Unknown", last in the list. */
    static final String UNKNOWN = "und";
    private static final int RECENT_YEARS = 5;

    private LibraryLists()
    {
    }

    /** A year range was chosen: {from, to}, 0 for no limit on that side. */
    interface YearsChosen
    {
        void chosen(int from, int to);
    }

    /** The whole library: every film and every show, each counted once. */
    public static List<Entry> everything(Snapshot snapshot)
    {
        List<Entry> all = new ArrayList<>(snapshot.movies);
        all.addAll(snapshot.shows);
        return all;
    }

    static String titles(int count)
    {
        return count + (count == 1 ? " title" : " titles");
    }

    // ------------------------------------------------------------------------------------------------ Years

    /**
     * R249 (owner, 18 and 19 Dec; `home-row-years-0159-2/tv/01`): the one Year list. Quick Choices: Any year and Last 5
     * years, each with its span and count; then Your Own Range: From and To, stepped with Left / Right through the
     * years that hold titles. No decades, no This year.
     */
    static Dialog years(Context context, List<Entry> pool, int from, int to, YearsChosen chosen)
    {
        List<Integer> present = LibraryFilters.years(pool);
        Collections.sort(present);
        int now = Calendar.getInstance().get(Calendar.YEAR);
        int recent = now - RECENT_YEARS + 1;
        int[] range = {from, to};
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        labels.add("— Quick Choices");
        icons.add(null);
        int any = labels.size();
        labels.add("Any year\n" + span(present, titles(pool.size())));
        icons.add("infinity");
        int recentCount = LibraryFilters.count(pool, recent, now);
        int last = recentCount == 0 ? -1 : labels.size();
        if (recentCount > 0)
        {
            labels.add("Last 5 years\n" + recent + " – " + now + " · " + titles(recentCount));
            icons.add("time");
        }
        boolean own = present.size() > 1;
        int first = own ? labels.size() + 1 : -1;
        if (own)
        {
            labels.add("— Your Own Range");
            icons.add(null);
            labels.add("From");
            icons.add("range-from");
            labels.add("To");
            icons.add("range-to");
        }
        Dialog[] list = {null};
        list[0] = PreviewDialog.menuBelow(context, null, "Years", labels.toArray(new String[0]),
                                          icons.toArray(new String[0]), yearTicks(range, any, last, recent, now), any,
                                          false, false, n -> {
            if (n == any || n == last)
            {
                chosen.chosen(n == any ? 0 : recent, n == any ? 0 : now);
            }
            // OK on From or To keeps the range set with Left / Right.
            list[0].dismiss();
        });
        for (int row = first; own && row <= first + 1; row++)
        {
            boolean isFrom = row == first;
            PreviewDialog.inlineStepper(list[0], row, String.valueOf(shownYear(present, range, isFrom)), step -> {
                int[] next = step(present, range[0], range[1], isFrom, step);
                if (Arrays.equals(next, range))
                {
                    return;
                }
                range[0] = next[0];
                range[1] = next[1];
                PreviewDialog.setStep(list[0], isFrom ? first : first + 1,
                                      String.valueOf(shownYear(present, range, isFrom)));
                PreviewDialog.updateChecks(list[0], yearTicks(range, any, last, recent, now));
                chosen.chosen(range[0], range[1]);
            });
        }
        return list[0];
    }

    private static String span(List<Integer> present, String count)
    {
        if (present.isEmpty())
        {
            return count;
        }
        int oldest = present.get(0);
        int newest = present.get(present.size() - 1);
        return (oldest == newest ? String.valueOf(oldest) : oldest + " – " + newest) + " · " + count;
    }

    private static Set<Integer> yearTicks(int[] range, int any, int last, int recent, int now)
    {
        if (range[0] <= 0 && range[1] <= 0)
        {
            return Collections.singleton(any);
        }
        boolean lastYears = last >= 0 && range[0] == recent && (range[1] == now || range[1] <= 0);
        return lastYears ? Collections.singleton(last) : Collections.emptySet();
    }

    /** The year From or To shows: its own, or the oldest / newest in the library when it sets no limit. */
    static int shownYear(List<Integer> present, int[] range, boolean from)
    {
        int set = from ? range[0] : range[1];
        return set > 0 ? set : from ? present.get(0) : present.get(present.size() - 1);
    }

    /**
     * Left / Right on From or To: the next year that holds a title ({@code present}, oldest first), never past the
     * other end of the range. At the library's own oldest or newest year that side has no limit (0). Pure.
     */
    static int[] step(List<Integer> present, int from, int to, boolean stepFrom, int direction)
    {
        int[] range = {from, to};
        int shown = shownYear(present, range, stepFrom);
        int other = shownYear(present, range, !stepFrom);
        int next = shown;
        if (direction > 0)
        {
            for (int i = present.size() - 1; i >= 0 && present.get(i) > shown; i--)
            {
                next = present.get(i);
            }
        }
        else
        {
            for (int i = 0; i < present.size() && present.get(i) < shown; i++)
            {
                next = present.get(i);
            }
        }
        if (stepFrom ? next > other : next < other)
        {
            return range;
        }
        int end = present.get(stepFrom ? 0 : present.size() - 1);
        range[stepFrom ? 0 : 1] = next == end ? 0 : next;
        return range;
    }

    /** "Any", "2005", "2003 – 2006", "From 2010", "Up to 1989": the same words wherever a range is shown. */
    static String yearSummary(int from, int to)
    {
        if (from <= 0 && to <= 0)
        {
            return "Any";
        }
        if (from > 0 && to > 0)
        {
            return from == to ? String.valueOf(from) : from + " – " + to;
        }
        return from > 0 ? "From " + from : "Up to " + to;
    }

    // ----------------------------------------------------------------------------------------------- Genres

    /**
     * R261 (owner, 19 Dec): the one genre count. Each title counts once under each of its genres, TMDB's joint TV genres
     * under the film ones ({@link PreviewGenres#joined}). Search's landing, Filters, Customise and Home's rows all use it.
     */
    public static Map<String, Integer> genreCounts(Collection<Entry> titles)
    {
        Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Entry entry : titles)
        {
            for (String genre : PreviewGenres.parseJoined(entry.genres))
            {
                counts.merge(genre, 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * The one Genres list: Match (Any · All), then what is chosen, then All Genres A–Z, each with its icon and count.
     * {@code chosen} is changed in place; {@code changed} is told whether all of them must match.
     */
    static Dialog genres(Context context, List<Entry> pool, Set<String> chosen, boolean matchAll,
                         Consumer<Boolean> changed)
    {
        Map<String, Integer> counts = genreCounts(pool);
        for (String genre : chosen)
        {
            counts.putIfAbsent(genre, 0);
        }
        List<String> keys = new ArrayList<>(counts.keySet());
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        labels.add("Match");
        icons.add("ticked-list"); // R87: a ticked list, its two choices as chips in the row
        for (String genre : keys)
        {
            labels.add(genre + " · " + titles(counts.get(genre)));
            icons.add(PreviewGenres.known(genre) ? genre : "genre");
        }
        boolean[] all = {matchAll};
        Dialog list = several(context, "Genres", "All Genres", keys, labels, icons, 1, chosen,
                              () -> changed.accept(all[0]));
        PreviewDialog.inlineChips(list, 0, LibraryFilters.MATCH, matchAll ? 1 : 0, chip -> {
            all[0] = chip == 1;
            changed.accept(all[0]);
        });
        return list;
    }

    // --------------------------------------------------------------------------------- Studios and languages

    private static final Pattern ADDRESS = Pattern.compile("(?i)(?:^|[|,;/])\\s*(?:about:|https?:|www\\.)");
    private static final Pattern PLACE = Pattern.compile("(?i)about:.*|https?:.*|www\\..*");

    /**
     * #282 (owner's Studio / Network list, 25 Dec: "about:blank"): the catalogue gives a web address as the name of a
     * studio or network now and then. That is nobody's name, so it is left out.
     */
    static String studioNames(String given)
    {
        if (given == null || !ADDRESS.matcher(given).find())
        {
            return given;
        }
        List<String> names = new ArrayList<>();
        for (String name : given.split("[|,;]"))
        {
            if (!name.trim().isEmpty() && !PLACE.matcher(name.trim()).matches())
            {
                names.add(name.trim());
            }
        }
        return String.join("|", names);
    }

    /** The names shows are filed under: a show carries its networks, a film its studios. */
    static Set<String> networks(List<Entry> pool)
    {
        Set<String> networks = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Entry entry : pool)
        {
            if (entry.show > 0)
            {
                networks.addAll(PreviewGenres.parse(entry.studio));
            }
        }
        return networks;
    }

    /** Studio / Network: tick as many as you like (R258), what is chosen first, then All Studios A–Z. */
    static Dialog studios(Context context, List<Entry> pool, Set<String> chosen, Runnable changed)
    {
        Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> networks = networks(pool);
        for (Entry entry : pool)
        {
            for (String studio : PreviewGenres.parse(entry.studio))
            {
                counts.merge(studio, 1, Integer::sum);
            }
        }
        for (String studio : chosen)
        {
            counts.putIfAbsent(studio, 0);
        }
        List<String> keys = new ArrayList<>(counts.keySet());
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        for (String studio : keys)
        {
            labels.add(studio + " · " + titles(counts.get(studio)));
            icons.add(networks.contains(studio) ? "tv" : "building"); // R94: a network, or a studio
        }
        Dialog list = several(context, "Studio / Network", "All Studios", keys, labels, icons, 0, chosen, changed);
        StudioLogos.show(list, pool, keys);
        return list;
    }

    /**
     * A list where several can be ticked (R258): {@code keys} are the values of the rows after the first
     * {@code pinned}. A tick changes {@code chosen} and applies at once; rows move only when the list next opens.
     */
    static Dialog several(Context context, String title, String everything, List<String> keys, List<String> labels,
                          List<String> icons, int pinned, Set<String> chosen, Runnable changed)
    {
        String[] shown = labels.toArray(new String[0]);
        Dialog[] list = {null};
        list[0] = PreviewDialog.menuBelow(context, null, title, shown, icons.toArray(new String[0]),
                                          ticks(keys, chosen, pinned), 0, false, true, n -> {
            if (n < pinned)
            {
                // Match: OK moves to the other chip, as Left / Right do.
                int next = PreviewDialog.chipChosen(list[0], n) == 0 ? 1 : 0;
                PreviewDialog.pressChip(list[0], n, next);
                return;
            }
            String key = keys.get(n - pinned);
            if (!chosen.add(key))
            {
                chosen.remove(key);
            }
            PreviewDialog.updateChecks(list[0], ticks(keys, chosen, pinned));
            changed.run();
        });
        PreviewDialog.chosenFirst(list[0], ticks(keys, chosen, pinned), shown, everything, pinned);
        return list[0];
    }

    private static Set<Integer> ticks(List<String> keys, Set<String> chosen, int pinned)
    {
        Set<Integer> ticks = new HashSet<>();
        for (int i = 0; i < keys.size(); i++)
        {
            if (chosen.contains(keys.get(i)))
            {
                ticks.add(i + pinned);
            }
        }
        return ticks;
    }

    /** One key a language: "fr", "fre" and "fra" are French; nothing usable is {@link #UNKNOWN} (R259). */
    static String languageKey(String code)
    {
        String two = PreviewLanguageIcon.twoLetter(code).toLowerCase(java.util.Locale.ROOT);
        return SharedMetadata.UNKNOWN.equals(SharedMetadata.languageName(two)) || two.isEmpty() ? UNKNOWN : two;
    }

    /** The name a language is listed under: never a raw code. */
    static String languageLabel(String key)
    {
        return key == null || key.isEmpty() || UNKNOWN.equals(key) ? SharedMetadata.UNKNOWN
                                                                   : SharedMetadata.languageName(key);
    }

    /**
     * Original language (R92, R259): Any, then every language A–Z by name with its flag; titles without one are
     * "Unknown", last, with the plain grey tile.
     */
    static Dialog languages(Context context, List<Entry> pool, String current, Consumer<String> chosen)
    {
        Map<String, Integer> counts = new TreeMap<>();
        for (Entry entry : pool)
        {
            counts.merge(languageKey(entry.language), 1, Integer::sum);
        }
        Integer unknown = counts.remove(UNKNOWN);
        List<String> keys = new ArrayList<>(counts.keySet());
        keys.sort((a, b) -> languageLabel(a).compareToIgnoreCase(languageLabel(b)));
        if (unknown != null)
        {
            keys.add(UNKNOWN);
            counts.put(UNKNOWN, unknown);
        }
        List<String> labels = new ArrayList<>();
        labels.add("Any");
        for (String key : keys)
        {
            labels.add(languageLabel(key) + " · " + titles(counts.get(key)));
        }
        String[] icons = new String[labels.size()];
        Arrays.fill(icons, "language");
        icons[0] = "infinity";
        int at = current.isEmpty() ? 0 : keys.indexOf(languageKey(current)) + 1;
        Dialog list = PreviewDialog.menuBelow(context, null, "Original language", labels.toArray(new String[0]), icons,
                                              Collections.singleton(at), at, true, true,
                                              n -> chosen.accept(n == 0 ? "" : keys.get(n - 1)));
        for (int i = 0; i < keys.size(); i++)
        {
            PreviewLanguageIcon.bind(list, i + 1, keys.get(i));
        }
        return list;
    }
}
