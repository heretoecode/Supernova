package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.widget.TextView;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Customise page (page sheet LIBRARY.md; mock-ups `library-pages/32`, `29`): a side panel floating on the right, the
 * page behind updating live, no Save button, Back closes. What To Show (your own page only) · How To Show It (how the
 * page opens) · Delete page at the foot (own page only), apart by a plain line.
 */
final class LibraryCustomisePanel
{
    /** What the panel changes. Movies and TV Shows have no page of their own ({@link #page()} is null). */
    interface Host
    {
        CustomLibraryPage page();

        Snapshot snapshot();

        /** 0 All · 1 Unwatched · 2 In progress · 3 Watched. */
        int show();

        void setShow(int show);

        boolean list();

        void setList(boolean list);

        /** {@link LibraryPageModel#TITLE}, {@link LibraryPageModel#RELEASE} or {@link LibraryPageModel#ADDED}. */
        String sort();

        void setSort(String key);

        boolean ascending();

        void setAscending(boolean ascending);

        /** The own page's settings changed: save and show it. */
        void pageChanged();

        void deletePage();
    }

    static final String[] SHOW = {"All", "Unwatched", "In progress", "Watched"};
    static final String[] SORTS = {LibraryPageModel.TITLE, LibraryPageModel.RELEASE, LibraryPageModel.ADDED};
    static final String[] RATINGS = {"Any", "6+", "7+", "8+", "9+"};

    private final Context context;
    private final Host host;
    private final FloatingPanel panel;
    private FloatingPanel.ChipRow order;

    private LibraryCustomisePanel(Context context, Host host)
    {
        this.context = context;
        this.host = host;
        panel = new FloatingPanel(context, "Customise page");
    }

    static Dialog show(Context context, Host host)
    {
        LibraryCustomisePanel built = new LibraryCustomisePanel(context, host);
        built.build();
        built.panel.show(null);
        return built.panel.dialog;
    }

    private void build()
    {
        CustomLibraryPage page = host.page();
        if (page != null)
        {
            whatToShow(page);
        }
        // How To Show It (owner, 21 Nov): Sort by · Order · View · Show, so Sort by and its Order sit together.
        panel.heading("How to show it");
        String[] sortLabels = {"Title", page == null || "movies".equals(page.type) ? "Release date"
                                   : "tv".equals(page.type) ? "Air date" : "Release date", "Date added"};
        int sort = indexOf(SORTS, host.sort());
        // R93 (owner, 11 Dec; `library-filters-0158-25/tv/02`, picture 4): three choices, so ‹ Title · Release date ·
        // Date added › stepped in the row (RULES §8, P79), no list; Order follows it.
        panel.chips("customise.sort", "sort", "Sort by", sortLabels, Math.max(0, sort), n -> {
            String chosen = SORTS[n];
            host.setSort(chosen);
            host.setAscending(LibraryPageModel.startsAscending(chosen));
            order.setOptions(orderWords(chosen));
            order.choose(0, false);
        });
        String key = host.sort() == null ? LibraryPageModel.TITLE : host.sort();
        order = panel.chips("customise.order", LibraryPageModel.orderIcon(host.ascending()), "Order",
                            orderWords(key), host.ascending() == LibraryPageModel.startsAscending(key) ? 0 : 1,
                            n -> host.setAscending(n == 0 ? LibraryPageModel.startsAscending(host.sort())
                                                          : !LibraryPageModel.startsAscending(host.sort())));
        panel.chips("customise.view", "grid", "View", new String[] {"Grid", "List"}, host.list() ? 1 : 0,
                    n -> host.setList(n == 1));
        // More than two choices step with Left / Right (RULES §8): the panel draws a stepper for them.
        panel.chips("customise.show", "eye", "Show", SHOW, host.show(), host::setShow);
        if (page != null)
        {
            panel.line();
            // Delete this page (library-pages/tv/64–65): no pop-up; while focused the row says the videos stay;
            // OK deletes at once with the Undo notice.
            panel.buttons("customise.delete", "delete", "Delete this page", "Your videos stay in your library.",
                          new String[] {"Delete page"}, n -> host.deletePage());
        }
    }

    /** The name of a sort chosen from the toolbar's Sort menu ("Size", "Running time"), so the row tells the truth. */
    static String sortLabel(String key, String fallback)
    {
        for (boolean tvOnly : new boolean[] {false, true})
        {
            for (LibraryPageModel.SortItem item : LibraryPageModel.sortItems(true, true, tvOnly))
            {
                if (item.key.equals(key))
                {
                    return item.label;
                }
            }
        }
        return fallback;
    }

    /** "Newest" · "Oldest" for dates, "A → Z" · "Z → A" for titles (the first is where the sort starts). */
    static String[] orderWords(String key)
    {
        boolean up = LibraryPageModel.startsAscending(key);
        String first = LibraryPageModel.orderLabel(key, up).replace(" first", "");
        String second = LibraryPageModel.orderLabel(key, !up).replace(" first", "");
        return new String[] {first, second};
    }

    private static int indexOf(String[] values, String value)
    {
        for (int i = 0; i < values.length; i++)
        {
            if (values[i].equals(value))
            {
                return i;
            }
        }
        return -1;
    }

    private void whatToShow(CustomLibraryPage page)
    {
        panel.heading("What to show");
        TextView[] name = {null};
        name[0] = panel.opener("customise.name", "letter-t", "Page name", page.name, () -> {
            // R90: the one keyboard over this panel, just below the Page name row, the panel's width (RULES §15).
            View nameRow = (View) name[0].getParent();
            PreviewTextInput.showLiveOver(context, "Page name", page.name, nameRow, typed -> {
                String value = typed.trim();
                if (value.isEmpty() || value.length() > 40)
                {
                    return;
                }
                page.name = value;
                name[0].setText(value);
                host.pageChanged();
            });
        });
        String[] types = {"both", "movies", "tv"};
        panel.chips("customise.includes", "layers", "Includes",
                    new String[] {"Movies and TV shows", "Movies", "TV shows"},
                    Math.max(0, indexOf(types, page.type)), n -> {
                        page.type = types[n];
                        host.pageChanged();
                    });
        TextView[] genres = {null};
        genres[0] = panel.opener("customise.genres", "genre", "Genres", genreSummary(page), () -> chooseGenres(
            page, genres[0]));
        TextView[] years = {null};
        years[0] = panel.opener("customise.years", "year", "Years", yearSummary(page), () -> chooseYears(page,
                                                                                                   years[0]));
        int rating = page.rating >= 9 ? 4 : page.rating >= 8 ? 3 : page.rating >= 7 ? 2 : page.rating >= 6 ? 1 : 0;
        panel.chips("customise.rating", "star", "Minimum rating", RATINGS, rating, n -> {
            page.rating = n == 0 ? 0 : 5 + n;
            host.pageChanged();
        });
        TextView[] language = {null};
        language[0] = panel.opener("customise.language", "language", "Original language",
                                   page.language.isEmpty() ? "Any" : languageName(page.language),
                                   () -> chooseOne(page, true, language[0]));
        TextView[] studio = {null};
        studio[0] = panel.opener("customise.studio", "building", "Studio / Network",
                                 page.studio.isEmpty() ? "Any" : page.studio, () -> chooseOne(page, false, studio[0]));
    }

    static String genreSummary(CustomLibraryPage page)
    {
        return page.genres.isEmpty() ? "Any" : String.join(", ", page.genres);
    }

    /** library-pages/tv/59: "From 1990", "Up to 2010", "1990 – 2010" (the page's own wording). */
    static String yearSummary(CustomLibraryPage page)
    {
        return page.yearSummary();
    }

    private static String languageName(String code)
    {
        String name = new Locale(code).getDisplayLanguage(Locale.UK);
        return name == null || name.isEmpty() ? code : name;
    }

    /** Genres with their counts; Match: Any · All inside the list, at the top (sheet). */
    private void chooseGenres(CustomLibraryPage page, TextView value)
    {
        Map<String, Integer> counts = new TreeMap<>();
        List<Entry> all = new ArrayList<>(host.snapshot().movies);
        all.addAll(host.snapshot().shows);
        for (Entry entry : all)
        {
            for (String genre : PreviewGenres.parseJoined(entry.genres))
            {
                counts.merge(genre, 1, Integer::sum);
            }
        }
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        List<String> names = new ArrayList<>();
        labels.add("Match");
        icons.add("ticked-list"); // R87: a ticked list, its two choices as chips in the row
        names.add(null);
        for (Map.Entry<String, Integer> genre : counts.entrySet())
        {
            labels.add(genre.getKey() + " · " + genre.getValue() + (genre.getValue() == 1 ? " title" : " titles"));
            // R91: each genre's own icon, as on Filters.
            icons.add(PreviewGenres.known(genre.getKey()) ? genre.getKey() : "genre");
            names.add(genre.getKey());
        }
        Set<Integer> ticked = new HashSet<>();
        for (int i = 1; i < names.size(); i++)
        {
            if (page.genres.contains(names.get(i)))
            {
                ticked.add(i);
            }
        }
        Dialog[] list = {null};
        list[0] = PreviewDialog.menuBelow(context, null, "Genres", labels.toArray(new String[0]),
                                          icons.toArray(new String[0]), ticked, 0, false, true, n -> {
                                              if (n == 0)
                                              {
                                                  page.allGenres = !page.allGenres;
                                                  PreviewDialog.setChip(list[0], 0, page.allGenres ? 1 : 0);
                                              }
                                              else if (!page.genres.add(names.get(n)))
                                              {
                                                  page.genres.remove(names.get(n));
                                              }
                                              Set<Integer> now = new HashSet<>();
                                              for (int i = 1; i < names.size(); i++)
                                              {
                                                  if (page.genres.contains(names.get(i)))
                                                  {
                                                      now.add(i);
                                                  }
                                              }
                                              PreviewDialog.updateChecks(list[0], now);
                                              value.setText(genreSummary(page));
                                              host.pageChanged();
                                          });
        PreviewDialog.inlineChips(list[0], 0, LibraryFilters.MATCH, page.allGenres ? 1 : 0, chip -> {
            page.allGenres = chip == 1;
            value.setText(genreSummary(page));
            host.pageChanged();
        });
    }

    /** Quick choices, then From and To from the years that hold titles (sheet: only ranges that hold titles). */
    private void chooseYears(CustomLibraryPage page, TextView value)
    {
        // R88: the Filters version: Your Own Range first, then Quick Choices with counts, only those holding titles.
        List<Entry> pool = new ArrayList<>(host.snapshot().movies);
        pool.addAll(host.snapshot().shows);
        List<Integer> present = LibraryFilters.years(pool);
        List<String> labels = new ArrayList<>();
        List<int[]> ranges = new ArrayList<>();
        LibraryFilters.yearRows(pool, page.year, page.yearTo, labels, ranges);
        String[] icons = new String[labels.size()];
        Set<Integer> ticked = new HashSet<>();
        for (int i = 0; i < ranges.size(); i++)
        {
            int[] range = ranges.get(i);
            icons[i] = LibraryFilters.yearIcon(labels.get(i));
            if (range != null && range[0] >= 0 && range[1] >= 0 && range[0] == page.year && range[1] == page.yearTo)
            {
                ticked.add(i);
            }
        }
        PreviewDialog.menuBelow(context, null, "Years", labels.toArray(new String[0]), icons, ticked, 1, true, n -> {
            int[] range = ranges.get(n);
            if (range == null)
            {
                return;
            }
            if (range[0] < 0 || range[1] < 0)
            {
                boolean from = range[0] < 0;
                LibraryFilters.chooseYear(context, present, from ? "From" : "To", from ? page.year : page.yearTo,
                                          year -> {
                                              if (from)
                                              {
                                                  page.year = year;
                                              }
                                              else
                                              {
                                                  page.yearTo = year;
                                              }
                                              if (page.year > 0 && page.yearTo > 0 && page.yearTo < page.year)
                                              {
                                                  page.yearTo = page.year;
                                              }
                                              value.setText(yearSummary(page));
                                              host.pageChanged();
                                          });
                return;
            }
            page.year = range[0];
            page.yearTo = range[1];
            value.setText(yearSummary(page));
            host.pageChanged();
        });
    }

    /** Original language or Studio / Network: one choice from what the library holds, Any first. */
    private void chooseOne(CustomLibraryPage page, boolean languages, TextView value)
    {
        Map<String, Integer> counts = new TreeMap<>();
        List<Entry> all = new ArrayList<>(host.snapshot().movies);
        all.addAll(host.snapshot().shows);
        for (Entry entry : all)
        {
            if (languages)
            {
                if (entry.language != null && !entry.language.isEmpty())
                {
                    counts.merge(entry.language, 1, Integer::sum);
                }
            }
            else
            {
                for (String studio : PreviewGenres.parse(entry.studio))
                {
                    counts.merge(studio, 1, Integer::sum);
                }
            }
        }
        List<String> labels = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        labels.add("Any");
        keys.add("");
        // R92 (owner, 11 Dec): A to Z by the name shown, not by the hidden two-letter code.
        List<String> order = new ArrayList<>(counts.keySet());
        order.sort((a, b) -> (languages ? languageName(a) : a).compareToIgnoreCase(languages ? languageName(b) : b));
        for (String item : order)
        {
            String shown = languages ? languageName(item) : item;
            int count = counts.get(item);
            labels.add(shown + " · " + count + (count == 1 ? " title" : " titles"));
            keys.add(item);
        }
        String current = languages ? page.language : page.studio;
        int at = Math.max(0, keys.indexOf(current));
        String[] icons = new String[labels.size()];
        // R94: a studio or network with no logo shows a building, never the screen icon.
        java.util.Arrays.fill(icons, languages ? "language" : "building");
        icons[0] = "close";
        Dialog list = PreviewDialog.menuBelow(context, null, languages ? "Original language" : "Studio / Network",
                                labels.toArray(new String[0]), icons, Collections.singleton(at), at, true, true, n -> {
                                    if (languages)
                                    {
                                        page.language = keys.get(n);
                                    }
                                    else
                                    {
                                        page.studio = keys.get(n);
                                    }
                                    value.setText(n == 0 ? "Any" : labels.get(n).replaceFirst(" · .*$", ""));
                                    host.pageChanged();
                                });
        if (languages)
        {
            // R92: the flag of the country each language mainly comes from (English: the British flag).
            for (int i = 1; i < keys.size(); i++)
            {
                PreviewLanguageIcon.bind(list, i, keys.get(i));
            }
        }
    }

    /** For tests: the panel's root view. */
    View root()
    {
        return panel.body;
    }
}
