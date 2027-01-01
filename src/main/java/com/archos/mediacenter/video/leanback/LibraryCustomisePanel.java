package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.widget.TextView;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.Set;
import java.util.TreeSet;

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

        /** The panel makes way for the folder picker (your own page only) … */
        default void leavePanel()
        {
        }

        /** … and is there again after it, with what comes next. */
        default void panelAgain(java.util.function.Consumer<LibraryPageRows> then)
        {
        }
    }

    static final String[] SHOW = {"All", "Unwatched", "In progress", "Watched"};
    static final String[] SORTS = {LibraryPageModel.TITLE, LibraryPageModel.RELEASE, LibraryPageModel.ADDED};
    static final String[] RATINGS = {"Any", "6+", "7+", "8+", "9+"};

    private final Context context;
    private final Host host;
    private final FloatingPanel panel;
    private FloatingPanel.ChipRow order;
    private LibraryPageRows rows;

    private LibraryCustomisePanel(Context context, Host host)
    {
        this.context = context;
        this.host = host;
        panel = new FloatingPanel(context, "Customise page");
    }

    /** {@code button} opened the panel, which keeps clear of it (R262); null when there is none. */
    static Dialog show(Context context, Host host, View button)
    {
        return show(context, host, button, null);
    }

    static Dialog show(Context context, Host host, View button, java.util.function.Consumer<LibraryPageRows> then)
    {
        LibraryCustomisePanel built = new LibraryCustomisePanel(context, host);
        built.build();
        built.panel.clearOf(FloatingPanel.onScreen(button));
        built.panel.show(null);
        if (then != null)
        {
            built.panel.body.post(() -> then.accept(built.rows));
        }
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
            rows.where();
            panel.line();
            // R255: one line, the note on the right only while focused; OK deletes, with the Undo notice.
            panel.delete("customise.delete", "Delete this page", "Your videos stay in your library.",
                         host::deletePage);
        }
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
        rows = new LibraryPageRows(context, panel, page, host::pageChanged, host::leavePanel, host::panelAgain);
        rows.name("Page name");
        rows.icon();
        String[] types = {"both", "movies", "tv"};
        panel.chips("customise.includes", "layers", "Includes",
                    new String[] {"Movies and TV shows", "Movies", "TV shows"},
                    Math.max(0, indexOf(types, page.type)), n -> {
                        page.type = types[n];
                        host.pageChanged();
                    });
        rows.folders();
        rows.tags();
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
                                   page.language.isEmpty() ? "Any" : LibraryLists.languageLabel(page.language),
                                   () -> chooseLanguage(page, language[0]));
        TextView[] studio = {null};
        studio[0] = panel.opener("customise.studio", "building", "Studio / Network",
                                 studioSummary(page), () -> chooseStudios(page, studio[0]));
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

    /** What is chosen, or "Any". */
    static String studioSummary(CustomLibraryPage page)
    {
        return page.studios().isEmpty() ? "Any" : String.join(", ", page.studios());
    }

    /** The one Genres list (R258, R261), counted over the whole library. */
    private void chooseGenres(CustomLibraryPage page, TextView value)
    {
        LibraryLists.genres(context, LibraryLists.everything(host.snapshot()), page.genres, page.allGenres, all -> {
            page.allGenres = all;
            value.setText(genreSummary(page));
            host.pageChanged();
        });
    }

    /** The one Year list (R249). */
    private void chooseYears(CustomLibraryPage page, TextView value)
    {
        LibraryLists.years(context, LibraryLists.everything(host.snapshot()), page.year, page.yearTo, (from, to) -> {
            page.year = from;
            page.yearTo = to;
            value.setText(yearSummary(page));
            host.pageChanged();
        });
    }

    private void chooseLanguage(CustomLibraryPage page, TextView value)
    {
        LibraryLists.languages(context, LibraryLists.everything(host.snapshot()), page.language, chosen -> {
            page.language = chosen;
            value.setText(chosen.isEmpty() ? "Any" : LibraryLists.languageLabel(chosen));
            host.pageChanged();
        });
    }

    private void chooseStudios(CustomLibraryPage page, TextView value)
    {
        Set<String> chosen = new TreeSet<>(page.studios());
        LibraryLists.studios(context, LibraryLists.everything(host.snapshot()), chosen, () -> {
            page.studio = String.join("|", chosen);
            value.setText(studioSummary(page));
            host.pageChanged();
        });
    }
}
