package com.archos.mediacenter.video.leanback.files;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.Deletion;
import com.archos.mediacenter.video.leanback.Departures;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewPages;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.files.WatchedSpace.Item;
import com.archos.mediacenter.video.leanback.requests.TitleRow;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediacenter.video.requests.ServerSpace;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * #365: Library Care › Space Saver (ARR_SPACE_NIGHT.md, `ideas-v1/tv/01`): the room on the server and what has been
 * watched and is still there, biggest first, each with Remove and Keep. Nothing goes without a press here.
 */
final class CareSpace
{
    static final String PAGE = "space";
    private static final int AMBER = 0xFFF5A623;

    /** What Radarr and Sonarr last said; null until they have, and while neither is connected. */
    private static ServerSpace last;
    /** When each title goes by itself, while that is switched on. */
    private static Map<String, Long> goes = Map.of();

    private record Said(ServerSpace space, Map<String, Long> goes)
    {
    }

    private final Context context;
    private final FileRows rows;
    private final CareTags.Host host;
    private final EveryMinute<Said> clock;
    private final Runnable gone;

    CareSpace(Context context, FileRows rows, CareTags.Host host)
    {
        this.context = context;
        this.rows = rows;
        this.host = host;
        gone = host::redraw;
        Context app = context.getApplicationContext();
        clock = new EveryMinute<>(() -> new Said(ServerSpace.read(app), ClearOut.goes(app)), found -> {
            String before = words(last) + goes;
            last = found.space();
            goes = found.goes();
            if (!(words(last) + goes).equals(before))
            {
                host.redraw();
            }
        });
    }

    private static String words(ServerSpace space)
    {
        return space == null ? "" : space.said + space.total + "/" + space.free / 100_000_000L;
    }

    private List<Item> items()
    {
        return WatchedSpace.of(PreviewLibraryLoader.memoryCache(), SpaceChoices.kept(context));
    }

    private boolean off()
    {
        return Requests.SPACE_OFF.equals(PreferenceManager.getDefaultSharedPreferences(context)
                                             .getString(Requests.SPACE_SAVER, Requests.SPACE_AT_THE_END));
    }

    /** The row on Library Care itself; none when Space Saver is off. */
    void section(LinearLayout column)
    {
        if (off())
        {
            return;
        }
        List<Item> items = items();
        long bytes = items.stream().mapToLong(item -> item.bytes).sum();
        rows.heading(column, "Space", "hard drive", true);
        rows.row(column, "ringed-tick", "Space Saver",
                 bytes > 0 ? "Watched titles still take " + TransferWords.size(bytes) : "What you've watched and still have",
                 LibraryCareCounts.pill(items.size(), "title", "titles"), () -> host.open(PAGE), false);
    }

    void page(LinearLayout column)
    {
        rows.crumb(column, "Library Care", "Space Saver", "");
        column.addView(new Watch(context));
        List<Item> items = items();
        room(column, items);
        boolean server = last != null && last.total > 0;
        if (items.isEmpty())
        {
            rows.foot(column, "Nothing you've watched is still taking space");
        }
        else
        {
            rows.heading(column, SupernovaStyle.beside("Watched, Still Taking Space", "biggest first"), "check", server);
            rows.list(column, items, item -> item.title, this::row);
            boolean told = MediaServer.RADARR.connected(context) || MediaServer.SONARR.connected(context);
            rows.foot(column, "Remove deletes the file" + (told ? " on the server and tells Radarr or Sonarr to stop "
                + "looking for it, so it isn't fetched again" : "") + ". Keep takes it off this list for good.");
        }
        List<SpaceChoices.Went> went = SpaceChoices.went(context);
        if (!went.isEmpty())
        {
            rows.heading(column, SupernovaStyle.beside("Removed by Themselves", "newest first"), "history", true);
            StringBuilder words = new StringBuilder();
            for (SpaceChoices.Went one : FileRows.shown(went))
            {
                words.append(words.length() == 0 ? "" : "\n").append(WatchedSpace.day(one.atMs())).append(" · ")
                    .append(one.name()).append(" · ").append(TransferWords.size(one.bytes()));
            }
            rows.foot(column, words.toString());
        }
    }

    /** "Space on the Seedbox": what is used of it, and what watched titles take of that. */
    private void room(LinearLayout column, List<Item> items)
    {
        if (last == null)
        {
            return;
        }
        if (last.total <= 0)
        {
            rows.foot(column, last.said);
            return;
        }
        Map<String, Long> places = new HashMap<>();
        long watched = 0;
        PlaceName names = new PlaceName(context);
        for (Item item : items)
        {
            if (last.holds(!item.show(), item.entry.onlineId))
            {
                watched += item.bytes;
                places.merge(names.of(((Video) item.files.get(0).media).getFileUri()), item.bytes, Long::sum);
            }
        }
        String place = places.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey)
            .orElse("Your Server");
        rows.heading(column, "Space on " + place, "hard drive", false);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setTag("space.room");
        box.setPadding(px(28), 0, px(28), 0);
        LinearLayout line = new LinearLayout(context);
        String used = TransferWords.size(last.used());
        SpannableString words = new SpannableString(used + " used of " + TransferWords.size(last.total));
        words.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, used.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView left = rows.text("", 15, Color.WHITE);
        left.setText(words);
        line.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        TextView right = rows.text(TransferWords.size(last.free) + " free · " + last.said, 15, FilesPage.SECOND_LINE);
        right.setGravity(Gravity.END);
        line.addView(right);
        box.addView(line);
        Bar bar = new Bar(context, share(last.used()), watched <= 0 ? -1 : share(last.used() - watched));
        LinearLayout.LayoutParams along = new LinearLayout.LayoutParams(-1, px(26));
        along.topMargin = px(12);
        box.addView(bar, along);
        if (watched > 0)
        {
            TextView under = rows.text("Watched titles take " + TransferWords.size(watched)
                                           + " of that (the amber mark)", 12, FilesPage.SECOND_LINE);
            LinearLayout.LayoutParams below = new LinearLayout.LayoutParams(-2, -2);
            below.topMargin = px(4);
            box.addView(under, below);
        }
        column.addView(box);
    }

    private static float share(long bytes)
    {
        return Math.max(0f, Math.min(1f, bytes / (float) last.total));
    }

    private void row(LinearLayout column, Item item)
    {
        TitleRow row = new TitleRow(context);
        row.line(column.getChildCount() > 0);
        row.forItsButtons();
        String name = PreviewPages.displayName(item.entry);
        Long day = goes.get(item.title);
        String going = day == null ? "" : " · goes " + WatchedSpace.day(Math.max(day, System.currentTimeMillis()));
        row.showOwn(name, item.line() + going, "", item.whole ? "Watched" : "Part watched",
                    item.entry.backdrop != null ? item.entry.backdrop : item.entry.media.getPosterUri(),
                    item.entry.show);
        row.button("Remove", "delete", () -> remove(item, name));
        row.button("Keep", "pin", () -> keep(item, name));
        boolean first = column instanceof LongColumn && ((LongColumn) column).makingFirst();
        row.setTag(first ? "files.row.first" : FileRows.ROW);
        row.setTag(R.id.files_row, item.title);
        column.addView(row, new LinearLayout.LayoutParams(-1, px(TitleRow.HEIGHT_PX)));
    }

    private void remove(Item item, String name)
    {
        Activity page = (Activity) context;
        if (item.show() && !item.whole)
        {
            Deletion.ofSeasons(page, item.entry.show, item.seasons, name + ", " + WatchedSpace.names(item.seasons));
        }
        else
        {
            Deletion.of(page, item.entry.media, name);
        }
    }

    private void keep(Item item, String name)
    {
        SpaceChoices.keep(context, item.title, true);
        Diagnostics.event("space_saver_kept", "show", item.show());
        host.redraw();
        UndoNotice.show(context, "pin", name + " won't be listed here again", () -> {
            SpaceChoices.keep(context, item.title, false);
            host.redraw();
        });
    }

    private int px(int px1080)
    {
        return ProgressBadge.px(context, px1080);
    }

    static void forget()
    {
        last = null;
        goes = Map.of();
    }

    /** The servers are asked only while this is on the screen, and a title that goes leaves the list at once. */
    private final class Watch extends View
    {
        Watch(Context context)
        {
            super(context);
            setLayoutParams(new LinearLayout.LayoutParams(0, 0));
        }

        @Override
        protected void onAttachedToWindow()
        {
            super.onAttachedToWindow();
            Departures.listen(gone);
        }

        @Override
        protected void onDetachedFromWindow()
        {
            Departures.unlisten(gone);
            super.onDetachedFromWindow();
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

    /** What is used, in white; the amber mark stands where it would end without the watched titles. */
    private static final class Bar extends View
    {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float used;
        private final float mark;

        Bar(Context context, float used, float mark)
        {
            super(context);
            this.used = used;
            this.mark = mark;
        }

        @Override
        protected void onDraw(Canvas canvas)
        {
            float thick = ProgressBadge.px(getContext(), 14);
            float top = (getHeight() - thick) / 2f;
            paint.setColor(0x33FFFFFF);
            canvas.drawRoundRect(0, top, getWidth(), top + thick, thick / 2, thick / 2, paint);
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(0, top, getWidth() * used, top + thick, thick / 2, thick / 2, paint);
            if (mark >= 0)
            {
                float wide = ProgressBadge.px(getContext(), 3);
                paint.setColor(AMBER);
                canvas.drawRect(getWidth() * mark - wide / 2, 0, getWidth() * mark + wide / 2, getHeight(), paint);
            }
        }
    }
}
