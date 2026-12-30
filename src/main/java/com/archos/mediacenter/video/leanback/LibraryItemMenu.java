package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.view.View;

import com.archos.mediacenter.video.leanback.people.GuestNotice;
import com.archos.mediacenter.video.leanback.people.TagsList;

import java.util.ArrayList;
import java.util.List;

/**
 * The library long-press menu (page sheet LIBRARY.md › Long-press; owner 19–20 Nov 2026), one menu wherever a library
 * title is long-pressed: library pages, Search results, Home. **Playback** (Resume / Play, then Play from the start
 * only on a started title) · optional Details · **Library** (Mark as watched, Fix match, Remove from library) ·
 * **Files & Media** (Delete file). Icons each, no two alike. Each page supplies what the rows do.
 */
public final class LibraryItemMenu
{
    /** What the rows do; a null action leaves its row out. */
    public static final class Spec
    {
        public String title = "";
        public boolean show;
        public boolean watched;
        /** "Play", "Resume · 42 min left" or "Resume S1 E2". */
        public String playLabel = "Play";
        public boolean started;
        public Runnable play;
        public Runnable playFromStart;
        /** Home's hero only: OK already opens Details elsewhere (LIBRARY.md: no "More info"). */
        public Runnable details;
        /** P127 (owner, 11 Dec): every Home row's menu starts with Details (info icon), above Playback. */
        public boolean detailsFirst;
        public Runnable markWatched;
        /** R245 (owner, 18 Dec): clears the watched mark and where you stopped; for a watched or started title. */
        public Runnable resetWatch;
        public Runnable fixMatch;
        public Runnable remove;
        public Runnable delete;
        /** Only for a title on a connection with no copy here (#329): Copy to this device, and where it goes. */
        public String copyLabel;
        public Runnable copy;
        /** Home's hero only: This Title › Exclude from hero, in place of the library rows (owner, 21 Nov). */
        public Runnable excludeFromHero;
        /** Users and tags: whose it is and its tags; the row's words ({@link TagsList#label}) and what it opens. */
        public String tagsLabel;
        public Runnable tags;
        /** Library pages only: select mode, this title ticked (USERS_TAGS.md `11`). */
        public Runnable select;
        /** P9 (owner, 27 Nov): a Continue Watching card offers Remove from Continue Watching. */
        public Runnable removeFromContinueWatching;
    }

    /** The menu's rows in order: labels (group headings start with "— "), icons and commands, same length. */
    public static final class Rows
    {
        public final List<String> labels = new ArrayList<>();
        public final List<String> icons = new ArrayList<>();
        public final List<Runnable> commands = new ArrayList<>();

        void add(String label, String icon, Runnable command)
        {
            labels.add(label);
            icons.add(icon);
            commands.add(command);
        }

        void group(String name)
        {
            add("— " + name, null, null);
        }
    }

    private LibraryItemMenu()
    {
    }

    /** The rows for a title, in the sheet's order. */
    public static Rows rows(Spec spec)
    {
        Rows rows = new Rows();
        if (spec.detailsFirst && spec.details != null)
        {
            rows.add("Details", "details", spec.details);
        }
        rows.group("Playback");
        if (spec.play != null)
        {
            rows.add(spec.playLabel, spec.started ? "resume" : "play", spec.play);
        }
        if (spec.started && spec.playFromStart != null)
        {
            rows.add("Play from the start", "history", spec.playFromStart);
        }
        if (spec.details != null && !spec.detailsFirst)
        {
            rows.add("Details", "details", spec.details);
        }
        if (spec.excludeFromHero != null)
        {
            rows.group("This Title");
            watchRows(rows, spec);
            tagsRow(rows, spec);
            rows.add("Exclude from hero", "hero-exclude", spec.excludeFromHero);
            return rows;
        }
        rows.group("Library");
        if (spec.removeFromContinueWatching != null)
        {
            rows.add("Remove from Continue Watching", "clock-minus", spec.removeFromContinueWatching);
        }
        watchRows(rows, spec);
        tagsRow(rows, spec);
        if (spec.fixMatch != null)
        {
            rows.add("Fix match", "edit", spec.fixMatch);
        }
        if (spec.remove != null)
        {
            rows.add("Remove from library", "remove library", spec.remove);
        }
        if (spec.copy != null || spec.delete != null)
        {
            rows.group("Files & Media");
        }
        if (spec.copy != null)
        {
            rows.add(spec.copyLabel, "download", spec.copy);
        }
        if (spec.delete != null)
        {
            rows.add(spec.show ? "Delete all episode files" : "Delete file", "delete", spec.delete);
        }
        return rows;
    }

    /** R245: the one name for clearing the watched mark and the resume point, in every menu and notice. */
    public static final String RESET = "Reset watch status";
    public static final String RESET_ICON = "eye-reset";

    /**
     * R245 (owner, 18 Dec; replaces P10's wording): not started, Mark as watched; started, both; watched, Reset watch
     * status.
     */
    private static void watchRows(Rows rows, Spec spec)
    {
        if (!spec.watched && spec.markWatched != null)
        {
            rows.add(spec.show ? "Mark show as watched" : "Mark as watched", "check", spec.markWatched);
        }
        if ((spec.watched || spec.started) && spec.resetWatch != null)
        {
            rows.add(RESET, RESET_ICON, spec.resetWatch);
        }
    }

    private static void tagsRow(Rows rows, Spec spec)
    {
        if (spec.tags != null)
        {
            rows.add(spec.tagsLabel, TagsList.ICON, spec.tags);
        }
        if (spec.select != null)
        {
            rows.add("Select titles", PickerIcons.MARK + "Select", spec.select);
        }
    }

    /** Guest changes nothing: the rows stay, and say so when pressed (USERS_TAGS.md, frame 13). */
    private static void lock(Context context, Spec spec)
    {
        spec.select = GuestNotice.guard(context, spec.select);
        spec.fixMatch = GuestNotice.guard(context, spec.fixMatch);
        spec.remove = GuestNotice.guard(context, spec.remove);
        spec.copy = GuestNotice.guard(context, spec.copy);
        spec.delete = GuestNotice.guard(context, spec.delete);
        spec.excludeFromHero = GuestNotice.guard(context, spec.excludeFromHero);
    }

    /** Opens the menu beside the anchor; focus starts on the first row (Resume / Play). */
    public static void show(Context context, View anchor, Spec spec)
    {
        lock(context, spec);
        Rows rows = rows(spec);
        PreviewDialog.menu(context, anchor, spec.title, rows.labels.toArray(new String[0]),
                           rows.icons.toArray(new String[0]), -1, n -> {
                               Runnable command = rows.commands.get(n);
                               if (command != null)
                               {
                                   command.run();
                               }
                           });
    }
}
