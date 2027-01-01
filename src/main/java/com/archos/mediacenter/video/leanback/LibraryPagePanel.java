package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Color;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.Tag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Settings › Library › Library Pages (#370, ARR_SPACE_NIGHT.md i07 and i08; `ideas-v1/tv/07`, `08`): a page of your
 * own, its name, what it shows and where. A new one is there once Add page is pressed; one you have changes at once.
 */
public final class LibraryPagePanel
{
    /** 820 px at 1080p. */
    private static final int WIDTH_DP = 410;
    private static final List<String> TYPES = Arrays.asList("both", "movies", "tv");

    private final Context context;
    private final CustomLibraryPage page;
    private final boolean isNew;
    private final Runnable closed;
    private FloatingPanel panel;
    private boolean leaving;

    private LibraryPagePanel(Context context, CustomLibraryPage page, boolean isNew, Runnable closed)
    {
        this.context = context;
        this.page = page;
        this.isNew = isNew;
        this.closed = closed;
    }

    /** {@code closed}: the panel is gone, and Settings says its rows again. */
    public static void edit(Context context, CustomLibraryPage page, Runnable closed)
    {
        new LibraryPagePanel(context, page, false, closed).build();
    }

    public static void add(Context context, Runnable closed)
    {
        CustomLibraryPage page = CustomLibraryPage.another(context);
        if (page != null)
        {
            page.name = CustomLibraryActivity.NEW_PAGE_NAME;
            new LibraryPagePanel(context, page, true, closed).build();
        }
    }

    /** "Your own page · 3 folders · in the top bar". */
    public static String line(CustomLibraryPage page)
    {
        List<String> parts = new ArrayList<>();
        parts.add("Your own page");
        int folders = page.folders.size();
        if (folders > 0)
        {
            parts.add(folders == 1 ? "1 folder" : folders + " folders");
        }
        List<Tag> tags = page.tagsHere();
        if (!tags.isEmpty())
        {
            parts.add(tags.size() == 1 ? "tag " + tags.get(0).name : tags.size() + " tags");
        }
        if (!page.genres.isEmpty())
        {
            parts.add(page.genres.size() == 1 ? page.genres.iterator().next() : page.genres.size() + " genres");
        }
        parts.add(page.topBar && page.home ? "in the top bar and on Home" : page.topBar ? "in the top bar"
            : page.home ? "a row on Home" : "not shown anywhere");
        return String.join(" · ", parts);
    }

    private void changed()
    {
        if (!isNew)
        {
            page.save(context);
        }
    }

    private LibraryPageRows build()
    {
        leaving = false;
        panel = new FloatingPanel(context, isNew ? "New library page" : page.name);
        panel.fixedWidth(WIDTH_DP);
        panel.dimPage();
        panel.onClosed(() -> {
            if (!leaving)
            {
                closed.run();
            }
        });
        TextView title = panel.words("page.title", isNew ? "New Library Page" : page.name, 16, Color.WHITE, 9);
        LibraryPageRows rows = new LibraryPageRows(context, panel, page, () -> {
            title.setText(isNew ? "New Library Page" : page.name);
            changed();
        }, this::leave, this::again);
        rows.name("Name");
        rows.icon();
        panel.heading("What it shows");
        rows.folders();
        rows.tags();
        genres();
        panel.chips("customise.includes", "movies", "Films and shows", new String[] {"Both", "Films", "Shows"},
                    Math.max(0, TYPES.indexOf(page.type)), which -> {
                        page.type = TYPES.get(which);
                        changed();
                    });
        rows.where();
        if (isNew)
        {
            panel.line();
            panel.foot("page.foot", new String[] {"Add page", "Cancel"}, new String[] {"check", null}, which -> {
                if (which == 0)
                {
                    page.save(context);
                }
                panel.dismiss();
            });
        }
        else
        {
            panel.line();
            panel.delete("customise.delete", "Delete this page", "Your videos stay in your library.", this::delete);
        }
        panel.show(panel.first());
        return rows;
    }

    private void genres()
    {
        Snapshot known = PreviewLibraryLoader.memoryCache();
        Snapshot library = known == null ? new Snapshot() : known;
        TextView[] value = {null};
        value[0] = panel.opener("customise.genres", "genre", "Genres", LibraryCustomisePanel.genreSummary(page),
                                () -> LibraryLists.genres(context, LibraryLists.everything(library), page.genres,
                                                          page.allGenres, all -> {
                                                              page.allGenres = all;
                                                              value[0].setText(
                                                                  LibraryCustomisePanel.genreSummary(page));
                                                              changed();
                                                          }));
    }

    private void leave()
    {
        leaving = true;
        panel.dismiss();
    }

    private void again(Consumer<LibraryPageRows> then)
    {
        LibraryPageRows rows = build();
        panel.body.post(() -> {
            if (panel.isShowing())
            {
                then.accept(rows);
            }
        });
    }

    private void delete()
    {
        int place = CustomLibraryPage.place(CustomLibraryPage.all(context), page.id);
        CustomLibraryPage.delete(context, page.id);
        panel.dismiss();
        UndoNotice.show(context, page.mark(), page.name + " page deleted", () -> {
            page.save(context, place);
            closed.run();
        });
    }
}
