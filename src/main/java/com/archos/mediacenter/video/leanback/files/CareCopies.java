package com.archos.mediacenter.video.leanback.files;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PageInFront;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.files.WeakCopies.Item;
import com.archos.mediacenter.video.leanback.requests.TitleRow;
import com.archos.mediacenter.video.requests.BetterCopy;
import com.archos.mediacenter.video.requests.BetterCopy.Arriving;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.MediaServer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * #366: Library Care › Worth a Better Copy (AI_PICKS.md `05`, `06`): weak copies, worst first, each with Find a better
 * copy, which Radarr or Sonarr then does, and Keep this one. Nothing is deleted here: the server replaces the old copy
 * when the new one has arrived.
 */
final class CareCopies
{
    static final String PAGE = "copies";
    static final String NAME = "Worth a Better Copy";
    private static final int BUTTONS_PX = 660;
    /** A server looks through its indexers and begins within this. */
    static final long LOOKING_MS = TimeUnit.MINUTES.toMillis(10);

    /** Those whose search goes out when the notice has gone. */
    private static final Set<String> STARTING = new HashSet<>();
    /** How far each has come, as last heard. */
    private static Map<String, Arriving> coming = Map.of();

    private final Context context;
    private final FileRows rows;
    private final CareTags.Host host;
    private final EveryMinute<Map<String, Arriving>> clock;
    private Snapshot from;
    private String basis;
    private List<Item> found = List.of();

    CareCopies(Context context, FileRows rows, CareTags.Host host)
    {
        this.context = context;
        this.rows = rows;
        this.host = host;
        Context app = context.getApplicationContext();
        clock = new EveryMinute<>(() -> read(app), heard -> {
            boolean news = !heard.equals(coming);
            coming = heard;
            if (news)
            {
                host.redraw();
            }
        });
    }

    private static Map<String, Arriving> read(Context app)
    {
        Map<String, Arriving> heard = new HashMap<>();
        BetterCopies.asked(app).forEach((key, asked) -> {
            Arriving one = BetterCopy.arriving(app, asked.id(), asked.season(), asked.atMs());
            if (one != null)
            {
                heard.put(key, one);
            }
        });
        return heard;
    }

    private boolean connected()
    {
        return MediaServer.RADARR.connected(context) || MediaServer.SONARR.connected(context);
    }

    /** Looked for again only when something it goes by has changed: the page is drawn often. */
    private List<Item> items()
    {
        Snapshot library = PreviewLibraryLoader.memoryCache();
        boolean films = MediaServer.RADARR.connected(context);
        boolean shows = MediaServer.SONARR.connected(context);
        Set<String> kept = BetterCopies.kept(context);
        String now = films + "|" + shows + "|" + kept;
        if (library != from || !now.equals(basis))
        {
            from = library;
            basis = now;
            found = WeakCopies.of(library, kept, films, shows);
        }
        return found;
    }

    /** The row on Library Care itself; none without a server that could find a better one. */
    void section(LinearLayout column)
    {
        if (!connected())
        {
            return;
        }
        int count = items().size();
        rows.row(column, "trending", NAME, "Weak copies Radarr or Sonarr could replace",
                 LibraryCareCounts.pill(count, "title", "titles"), count > 0 ? () -> host.open(PAGE) : null, false);
    }

    void page(LinearLayout column)
    {
        List<Item> items = items();
        rows.crumb(column, "Library Care", NAME, items.isEmpty() ? "" : LibraryCareCounts.pill(items.size(), "title",
                                                                                                   "titles"));
        column.addView(new Watch(context));
        if (items.isEmpty())
        {
            rows.foot(column, "Every copy here is a good one");
            return;
        }
        rows.heading(column, SupernovaStyle.beside(NAME, "worst first"), "trending", false);
        Map<String, BetterCopies.Asked> asked = BetterCopies.asked(context);
        rows.list(column, items, Item::key, (list, item) -> row(list, item, asked.get(item.key())));
        rows.foot(column, "Find a better copy asks Radarr (films) or Sonarr (shows) to search for an upgrade; the new "
            + "copy replaces the old one when it arrives, and your progress carries over. Keep this one hides it from "
            + "this list.");
    }

    private static MediaServer server(Item item)
    {
        return item.film() ? MediaServer.RADARR : MediaServer.SONARR;
    }

    private static String name(Item item)
    {
        return item.film() ? ((Movie) item.entry.media).getName() : ((Episode) item.entry.media).getShowName();
    }

    private void row(LinearLayout column, Item item, BetterCopies.Asked asked)
    {
        TitleRow row = new TitleRow(context);
        row.line(column.getChildCount() > 0);
        row.roomForButtons(BUTTONS_PX);
        String name = name(item);
        Arriving heard = asked == null ? null : coming.get(item.key());
        int percent = heard == null ? -1 : heard.percent();
        boolean looking = STARTING.contains(item.key())
            || asked != null && percent < 0 && System.currentTimeMillis() - asked.atMs() < LOOKING_MS;
        String line = item.line;
        String state = item.weakness.words;
        boolean arriving = percent >= 0;
        if (looking)
        {
            line = item.about + " · " + server(item).label + " is looking for a better copy";
            state = "Searching";
        }
        else if (percent == Arriving.HERE)
        {
            line = item.about + " · the new copy is there; your library shows it after its next scan";
            state = "Arrived";
        }
        else if (arriving)
        {
            line = item.about + " · " + server(item).label + " found a " + heard.quality()
                + (heard.quality().isEmpty() ? "" : " ") + "copy · downloading";
            state = "Downloading " + percent + "%";
        }
        else if (asked != null)
        {
            line = item.line + " · nothing better found yet";
        }
        row.showOwn(name, line, "", state,
                    item.entry.backdrop != null ? item.entry.backdrop : item.entry.media.getPosterUri(),
                    item.film() ? ((Video) item.entry.media).getId() : item.entry.show);
        row.progress(arriving && percent <= 100 ? percent : -1);
        if (!looking && !arriving)
        {
            row.forItsButtons();
            row.button("Find a better copy", "search", () -> find(item, name));
            row.button("Keep this one", "pin", () -> keep(item, name));
        }
        boolean first = column instanceof LongColumn && ((LongColumn) column).makingFirst();
        row.setTag(first ? "files.row.first" : FileRows.ROW);
        row.setTag(R.id.files_row, item.key());
        column.addView(row, new LinearLayout.LayoutParams(-1, ProgressBadge.px(context, TitleRow.HEIGHT_PX)));
    }

    /** Nobody is asked before the notice has gone, so Undo never has to call a search back. */
    private void find(Item item, String name)
    {
        STARTING.add(item.key());
        host.redraw();
        UndoNotice.started(context, "search", server(item).label + " is searching for " + name,
                           "It shows here as it downloads; the old copy stays until the new one arrives.", () -> {
            STARTING.remove(item.key());
            host.redraw();
        }, () -> ask(item, name));
    }

    private void ask(Item item, String name)
    {
        Context app = context.getApplicationContext();
        long number = item.entry.onlineId;
        int year = item.entry.year();
        EveryMinute.once(() -> {
            BetterCopy.Asked asked = item.film() ? BetterCopy.film(app, number, name, year)
                                                 : BetterCopy.season(app, number, name, year, item.season);
            if (asked.problem() == null)
            {
                BetterCopies.asked(app, item, asked.id(), System.currentTimeMillis());
            }
            return asked;
        }, asked -> {
            STARTING.remove(item.key());
            Diagnostics.event("better_copy_asked", "server", server(item).service(), "ok", asked.problem() == null);
            if (asked.problem() == null)
            {
                clock.ask();
            }
            else
            {
                Activity front = PageInFront.now();
                PreviewNotice.show(front == null ? app : front, asked.problem(), true);
            }
            host.redraw();
        });
    }

    private void keep(Item item, String name)
    {
        BetterCopies.keep(context, item.key(), true);
        Diagnostics.event("weak_copy_kept", "show", !item.film());
        host.redraw();
        UndoNotice.show(context, "pin", name + " won't be listed here again", () -> {
            BetterCopies.keep(context, item.key(), false);
            host.redraw();
        });
    }

    static void forget()
    {
        STARTING.clear();
        coming = Map.of();
    }

    /** The servers are asked only while this is on the screen. */
    private final class Watch extends View
    {
        Watch(Context context)
        {
            super(context);
            setLayoutParams(new LinearLayout.LayoutParams(0, 0));
        }

        @Override
        protected void onWindowVisibilityChanged(int visibility)
        {
            super.onWindowVisibilityChanged(visibility);
            if (visibility == VISIBLE)
            {
                clock.start();
            }
            else
            {
                clock.stop();
            }
        }
    }
}
