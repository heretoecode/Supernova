package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.leanback.PlayQuestion;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.details.SeriesCopies;
import com.archos.mediacenter.video.leanback.settings.FolderChooser;
import com.archos.mediacenter.video.transfers.FollowedSeries;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.TransferRules;
import com.archos.mediacenter.video.transfers.TransferSettings;
import com.archos.mediacenter.video.transfers.Transfers;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Files › Transfers (TRANSFERS.md, `transfers-v6/tv/03`–`05`): what needs your OK, what is copying, what waits, the
 * series whose new episodes come, what is done, and how copies run and where they go. A copy moving on changes words
 * in place; the page is drawn anew only when a row comes, goes or moves, and focus stays with its row.
 */
final class TransfersTab extends FrameLayout implements ListedRows
{
    /** What the Files page round it gives it: where a finished copy opens, and the drives there are. */
    interface Opens
    {
        void play(Transfer finished);

        void details(Transfer finished);

        /** The drives plugged in, folder to name. */
        Map<String, String> drives();
    }

    /** The headings the copies stand under. */
    private static final int OK = 0;
    private static final int NOW = 1;
    private static final int WAITING = 2;
    private static final int FINISHED = 3;
    private static final String[] WHILE_WATCHING =
        {TransferRules.PAUSE, TransferRules.SLOW_DOWN, TransferRules.CARRY_ON};

    private static final int QUESTION_DP = 490;
    private final Transfers queue;
    private final TransferSettings settings;
    private final Opens opens;
    /** Where the remote stood when Supernova was left, until a key is pressed (#399); the copies come a moment later. */
    private final Supplier<RowPlace> left;
    private final Map<String, TransferRow> rows = new LinkedHashMap<>();
    private final Runnable refresh = this::refresh;
    /** Told of every step of every copy, on any thread: one look round on the page's own answers them all. */
    private final Runnable changed = () -> {
        removeCallbacks(refresh);
        post(refresh);
    };
    private String drawn = "";
    private LinearLayout page;
    /** The finished copies whose network copy may go now, and hasn't (#314). */
    private List<Transfer> stillThere = new ArrayList<>();
    private long movieDrive;
    private long showDrive;

    TransfersTab(Context context, Opens opens, Supplier<RowPlace> left)
    {
        super(context);
        this.opens = opens;
        this.left = left;
        queue = Transfers.of(context);
        settings = queue.settings();
        setClipChildren(false);
        setClipToPadding(false);
        draw();
    }

    @Override protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        queue.listen(changed);
        queue.lookRoundSoon();
        measureDrives();
        lookForNetworkCopies();
        refresh();
    }

    @Override protected void onDetachedFromWindow()
    {
        queue.stopListening(changed);
        removeCallbacks(refresh);
        super.onDetachedFromWindow();
    }

    /** A drive came or went, so a folder's name or its room may read differently. */
    void look()
    {
        measureDrives();
        settingsWords();
    }

    private void lookForNetworkCopies()
    {
        BackgroundWork.run(() -> {
            List<Transfer> found = queue.stillOnTheNetwork();
            post(() -> {
                stillThere = found;
                refresh();
            });
        });
    }

    /** "10% · 100 GB" needs the drive's size, read off the drawing thread (a sleeping drive takes seconds). */
    private void measureDrives()
    {
        BackgroundWork.run(() -> {
            long movies = queue.driveSize(false);
            long shows = queue.driveSize(true);
            post(() -> {
                movieDrive = movies;
                showDrive = shows;
                settingsWords();
            });
        });
    }

    // ---- drawing ---------------------------------------------------------------------------------------------

    /** The rows there are, in order: a new one of these draws the page again. */
    private static String shape(List<Transfer> copies, List<FollowedSeries> series)
    {
        StringBuilder shape = new StringBuilder();
        for (int section = OK; section <= FINISHED; section++)
        {
            List<Transfer> all = in(copies, section);
            shape.append(section).append(' ').append(all.size()).append(' ');
            FileRows.shown(all).forEach(copy -> shape.append(copy.id).append(' '));
        }
        for (FollowedSeries one : series)
        {
            shape.append(one.online).append(' ');
        }
        return shape.toString();
    }

    private static int section(Transfer copy)
    {
        if (copy.needsLook())
        {
            return OK;
        }
        if (copy.active() || copy.state == Transfer.State.PAUSED)
        {
            return NOW;
        }
        return copy.state == Transfer.State.WAITING ? WAITING : FINISHED;
    }

    /** The copies under one heading, as they are listed: the newest finished one first. */
    private static List<Transfer> in(List<Transfer> copies, int section)
    {
        List<Transfer> found = new ArrayList<>();
        for (Transfer copy : copies)
        {
            if (section(copy) == section)
            {
                found.add(section == FINISHED ? 0 : found.size(), copy);
            }
        }
        if (section == FINISHED)
        {
            // #327: by the time each one shows, not by when it was asked for; one still being matched is the newest.
            found.sort(Comparator.comparingLong((Transfer copy) -> copy.finished > 0 ? -copy.finished
                                                                                    : Long.MIN_VALUE));
        }
        return found;
    }

    private void refresh()
    {
        List<Transfer> copies = queue.all();
        stillThere.removeIf(left -> copies.stream().noneMatch(
            copy -> copy.id.equals(left.id) && copy.state == Transfer.State.FINISHED && !copy.sourceRemoved));
        if (!shape(copies, queue.followed()).concat(stillThere.size() + "").equals(drawn))
        {
            draw();
            return;
        }
        words(copies);
    }

    private void draw()
    {
        View focus = findFocus();
        String held = focus instanceof TransferRow ? ((TransferRow) focus).key() : null;
        String button = held == null ? null : ((TransferRow) focus).button();
        int place = held == null ? -1 : new ArrayList<>(rows.keySet()).indexOf(held);
        List<Transfer> copies = queue.all();
        List<FollowedSeries> series = queue.followed();
        drawn = shape(copies, series) + stillThere.size();
        rows.clear();
        LinearLayout old = page;
        page = new LinearLayout(getContext());
        page.setOrientation(LinearLayout.VERTICAL);
        page.setClipChildren(false);
        section(in(copies, OK), "Needs your OK", "warning");
        section(in(copies, NOW), "Copying now", "download");
        if (copies.isEmpty())
        {
            nothingYet("Copying now", "download");
        }
        section(in(copies, WAITING), "Waiting", "clock");
        following(series);
        section(in(copies, FINISHED), "Finished", "check");
        settings();
        words(copies);
        settingsWords();
        addView(page, new LayoutParams(-1, -2));
        if (place >= 0)
        {
            refocus(held, button, place);
        }
        if (place >= 0 && left.get() != null)
        {
            left.get().focus((ViewGroup) getParent());
        }
        if (old != null)
        {
            removeView(old);
        }
    }

    /** Focus stays with its row and its button wherever it went; when it is gone, the row now in its place has it. */
    private void refocus(String held, String button, int place)
    {
        TransferRow again = rows.get(held);
        if (again == null)
        {
            List<TransferRow> all = new ArrayList<>(rows.values());
            again = all.get(Math.min(place, all.size() - 1));
        }
        again.requestFocus();
        if (again.key().equals(held))
        {
            again.goOnWith(button);
        }
    }

    private void heading(String title, String icon)
    {
        new FileRows(getContext()).heading(page, title, icon, page.getChildCount() > 0);
    }

    private void section(List<Transfer> copies, String title, String icon)
    {
        if (copies.isEmpty())
        {
            return;
        }
        heading(title, icon);
        if (section(copies.get(0)) == FINISHED && !stillThere.isEmpty())
        {
            offerToRemove(new ArrayList<>(stillThere));
        }
        for (Transfer copy : FileRows.shown(copies))
        {
            add(new TransferRow(getContext(), copy.id, copy.episode ? "tv" : "film", copy.picture));
        }
        new FileRows(getContext()).more(page, copies);
    }

    /** Above the finished copies: their network copies, kept when they were made, may go now (#314). */
    private void offerToRemove(List<Transfer> copies)
    {
        TransferRow row = new TransferRow(getContext(), "still.there", "network", null);
        TransferRow.Look look = new TransferRow.Look();
        look.name = TransferWords.stillThere(copies.size());
        look.second = TransferWords.from(copies) + ", now copied, checked and in your library";
        look.shortSecond = TransferWords.from(copies);
        String which = copies.size() == 1 ? "it" : "them";
        look.actions.add(new FileRows.Action("Remove " + which, "discard", () -> answered(copies, true)));
        look.actions.add(new FileRows.Action("Keep " + which, "check", () -> answered(copies, false)));
        row.show(look);
        add(row);
    }

    private void answered(List<Transfer> copies, boolean remove)
    {
        stillThere = new ArrayList<>();
        if (remove)
        {
            queue.removeSources(copies);
        }
        else
        {
            queue.keepSources(copies);
        }
        refresh();
    }

    /** Before the first copy: how one is started. */
    private void nothingYet(String title, String icon)
    {
        heading(title, icon);
        TransferRow none = new TransferRow(getContext(), "none", "download", null);
        TransferRow.Look look = new TransferRow.Look();
        look.name = "Nothing is being copied";
        look.second = "Open a connection, press Menu on a file or folder, then Copy to this device";
        none.show(look);
        add(none);
    }

    private void following(List<FollowedSeries> series)
    {
        for (FollowedSeries one : series)
        {
            if (one == series.get(0))
            {
                heading("Bringing new episodes", "tv");
            }
            TransferRow row = new TransferRow(getContext(), "series " + one.online, "tv", one.picture);
            TransferRow.Look look = new TransferRow.Look();
            look.name = one.name;
            look.second = TransferWords.following(one, System.currentTimeMillis());
            look.actions.add(new FileRows.Action("Stop bringing new episodes", "cancel", () -> stopFollowing(one)));
            row.show(look);
            add(row);
        }
    }

    private void add(TransferRow row)
    {
        new FileRows(getContext()).divider(page);
        row.setTag(R.id.files_row, row.key());
        row.setTag(rows.isEmpty() ? "files.row.first" : FileRows.ROW);
        page.addView(row, new LinearLayout.LayoutParams(-1, SupernovaStyle.dp(getContext(), TransferRow.HEIGHT_DP)));
        rows.put(row.key(), row);
    }

    // ---- what the rows say -----------------------------------------------------------------------------------

    private void words(List<Transfer> copies)
    {
        TransferWords.Now now = new TransferWords.Now(System.currentTimeMillis(), settings.atOnce(),
                                                      settings.keepFree(), queue.everyoneBoosted());
        for (Transfer copy : copies)
        {
            TransferRow row = rows.get(copy.id);
            if (row != null)
            {
                row.show(look(copy, now));
            }
        }
    }

    private TransferRow.Look look(Transfer copy, TransferWords.Now now)
    {
        TransferRow.Look look = new TransferRow.Look();
        look.name = TransferWords.name(copy);
        look.second = TransferWords.second(copy, now);
        look.shortSecond = TransferWords.shortSecond(copy, now);
        look.pill = TransferWords.pill(copy);
        boolean moving = copy.active() || copy.state == Transfer.State.PAUSED;
        look.progress = !moving ? -1 : copy.size <= 0 ? 0 : (int) Math.min(1000, copy.done * 1000 / copy.size);
        look.actions.addAll(actions(copy));
        return look;
    }

    private List<FileRows.Action> actions(Transfer copy)
    {
        List<FileRows.Action> actions = new ArrayList<>();
        switch (copy.state)
        {
            case COPYING:
            case CHECKING:
                boosts(copy, actions);
                // Straight after the first boost, so it shows on the row; the rest is under More (#331).
                actions.add(1, new FileRows.Action("Pause", "pause", () -> queue.pause(copy.id)));
                break;
            case MATCHING:
                // Copied and checked: nothing is left to slow, pause or cancel.
                return actions;
            case PAUSED:
                actions.add(new FileRows.Action("Resume", "play", () -> queue.go(copy.id)));
                break;
            case NEEDS_OK:
                if (copy.leaves >= 0)
                {
                    actions.add(new FileRows.Action("Copy anyway", "check", () -> queue.allow(copy.id)));
                }
                actions.add(anotherFolder(copy));
                break;
            case STOPPED:
                if (copy.why != Transfer.Why.TOO_BIG)
                {
                    actions.add(new FileRows.Action("Try again", "scan", () -> queue.go(copy.id)));
                }
                if (copy.why != Transfer.Why.GONE && copy.why != Transfer.Why.CHECK_FAILED)
                {
                    actions.add(anotherFolder(copy));
                }
                break;
            case FINISHED:
                actions.add(new FileRows.Action("Play", "play", () -> opens.play(copy)));
                actions.add(new FileRows.Action("Details", "details", () -> opens.details(copy)));
                actions.add(new FileRows.Action("Remove from list", "cancel", () -> takeOff(copy)));
                return actions;
            default:
                if (copy.nextTry > System.currentTimeMillis())
                {
                    actions.add(new FileRows.Action("Try now", "scan", () -> queue.go(copy.id)));
                }
                break;
        }
        actions.add(new FileRows.Action("Cancel", "cancel", () -> cancel(copy)));
        return actions;
    }

    private void boosts(Transfer copy, List<FileRows.Action> actions)
    {
        if (queue.everyoneBoosted() || copy.boosted)
        {
            actions.add(new FileRows.Action("Stop boost", "bolt", () -> stopBoost(copy)));
            return;
        }
        actions.add(new FileRows.Action("Boost this", "bolt", () -> queue.boost(copy.id, true)));
        actions.add(new FileRows.Action("Boost all", "bolt", () -> queue.boostAll(true)));
    }

    private void stopBoost(Transfer copy)
    {
        if (queue.everyoneBoosted())
        {
            queue.boostAll(false);
            return;
        }
        queue.boost(copy.id, false);
    }

    private FileRows.Action anotherFolder(Transfer copy)
    {
        return new FileRows.Action("Another folder", "folder", () -> FolderChooser.show(
            getContext(), "Choose a folder for " + copy.title, new File(copy.root), opens.drives(),
            chosen -> queue.sendTo(copy.id, chosen)));
    }

    private void cancel(Transfer copy)
    {
        Transfer gone = queue.cancel(copy.id);
        if (gone != null)
        {
            UndoNotice.started(getContext(), "cancel", copy.title + " won't be copied",
                               "What was copied so far is cleared away.", () -> queue.restore(gone));
        }
    }

    private void takeOff(Transfer copy)
    {
        Transfer gone = queue.takeOff(copy.id);
        if (gone != null)
        {
            UndoNotice.started(getContext(), "check", copy.title + " removed from the list", "The copied file stays.",
                               () -> queue.restore(gone));
        }
    }

    private void stopFollowing(FollowedSeries series)
    {
        FollowedSeries stopped = queue.stopFollowing(series.online);
        if (stopped != null)
        {
            SeriesCopies.stoppedNotice(getContext(), stopped);
        }
    }

    // ---- How copies run, Where copies go ---------------------------------------------------------------------

    private void settings()
    {
        heading("How copies run", "gauge");
        stepper("keep", "hard drive", "Keep free on this device",
                "Small overruns are fine; bigger ones wait for your OK",
                TransferSettings.KEEP_FREE, texts(TransferRules.KEEP_FREE), () -> String.valueOf(settings.keepFree()));
        stepper("watch", "play", "While you watch", "From the network or this device", TransferSettings.WHILE_WATCHING,
                WHILE_WATCHING, settings::whileWatching);
        stepper("hours", "moon", "Full speed hours", "Copies run flat out between these times; gently otherwise",
                TransferSettings.FULL_SPEED, texts(TransferRules.FULL_SPEED_FROM),
                () -> String.valueOf(settings.fullSpeedFrom()));
        stepper("once", "layers", "Copies at once", "Scans always come first", TransferSettings.AT_ONCE,
                new String[] {"1", "2", "3"}, () -> String.valueOf(settings.atOnce()));
        stepper("clear", "ticked-list", "Clear finished copies after", "The copied files stay",
                TransferSettings.CLEAR_AFTER, texts(TransferRules.CLEAR_AFTER),
                () -> String.valueOf(settings.clearAfter()));
        heading("Where copies go", "folder");
        folder("movies", "film", "Movies", false);
        folder("shows", "tv", "TV Shows", true);
        TransferRow remove = row("remove", "discard", "Remove the network copy",
                                 "Only once the copy is checked and matched; every copy");
        remove.switches(() -> {
            settings.removesSource(!settings.removesSource());
            settingsWords();
            alsoRemove();
        });
        add(remove);
    }

    private TransferRow row(String key, String icon, String name, String line)
    {
        TransferRow row = new TransferRow(getContext(), key, icon, null);
        TransferRow.Look look = new TransferRow.Look();
        look.name = name;
        look.second = line;
        row.show(look);
        return row;
    }

    private void stepper(String key, String icon, String name, String line, String setting, String[] choices,
                         java.util.function.Supplier<String> now)
    {
        TransferRow row = row(key, icon, name, line);
        row.stepped(move -> {
            int at = java.util.Arrays.asList(choices).indexOf(now.get());
            settings.set(setting, choices[Math.floorMod(at + move, choices.length)]);
            settingsWords();
            queue.settingsChanged();
        });
        add(row);
    }

    private static String[] texts(int[] choices)
    {
        String[] texts = new String[choices.length];
        for (int index = 0; index < choices.length; index++)
        {
            texts[index] = String.valueOf(choices[index]);
        }
        return texts;
    }

    private void folder(String key, String icon, String name, boolean episodes)
    {
        TransferRow row = row(key, icon, name, "Opens the folder picker");
        row.opens(() -> FolderChooser.show(getContext(), "Choose a folder for " + name, settings.folder(episodes),
                                           opens.drives(), chosen -> chose(episodes, chosen)));
        add(row);
    }

    void chose(boolean episodes, File folder)
    {
        File before = settings.folder(episodes);
        List<String> underWay = queue.underWayTo(episodes, before);
        settings.folder(episodes, folder);
        settingsWords();
        measureDrives();
        queue.settingsChanged();
        if (!underWay.isEmpty() && !before.equals(folder))
        {
            new PlayQuestion(getContext(), "transfers.send.on", TransferWords.sendOn(underWay.size()),
                             "To " + FolderChooser.label(folder, opens.drives()) + ", instead of "
                                 + FolderChooser.label(before, opens.drives()) + ".",
                             "Nothing changes for the files they come from.")
                .answer("send.on.yes", "Yes", "check", () -> queue.sendOn(underWay, folder))
                .answer("send.on.no", "No, just new copies", "cancel", () -> { })
                .show(QUESTION_DP);
        }
    }

    /** Remove the network copy was switched on: once, whether that goes for what was copied before too (#273). */
    private void alsoRemove()
    {
        if (!settings.removesSource())
        {
            return;
        }
        BackgroundWork.run(() -> {
            List<Transfer> copies = queue.removable();
            post(() -> askToRemove(copies));
        });
    }

    private void askToRemove(List<Transfer> copies)
    {
        if (copies.isEmpty() || !settings.removesSource() || !isAttachedToWindow())
        {
            return;
        }
        new PlayQuestion(getContext(), "transfers.also.remove", TransferWords.alsoRemove(copies.size()),
                         TransferWords.from(copies) + ".", "Each is checked against its copy once more before it goes.")
            .answer("also.remove.yes", "Yes", "discard", () -> queue.removeSources(copies))
            .answer("also.remove.no", "No, just new copies", "cancel", () -> queue.keepSources(copies))
            .focusOn(1)
            .show(QUESTION_DP);
    }

    /** The values on the right, wherever they stand now. */
    private void settingsWords()
    {
        // One figure only while both kinds go to drives of one size.
        long total = movieDrive == showDrive ? movieDrive : 0;
        value("keep", row -> row.value(TransferWords.keepFree(settings.keepFree(), total)));
        value("watch", row -> row.value(TransferWords.whileWatching(settings.whileWatching())));
        value("hours", row -> row.value(TransferWords.fullSpeed(settings.fullSpeedFrom())));
        value("once", row -> row.value(String.valueOf(settings.atOnce())));
        value("clear", row -> row.value(TransferWords.clearAfter(settings.clearAfter())));
        value("movies", row -> row.value(FolderChooser.label(settings.folder(false), opens.drives())));
        value("shows", row -> row.value(FolderChooser.label(settings.folder(true), opens.drives())));
        value("remove", row -> row.on(settings.removesSource()));
    }

    private void value(String key, Consumer<TransferRow> say)
    {
        TransferRow row = rows.get(key);
        if (row != null)
        {
            say.accept(row);
        }
    }

    @Override public int total()
    {
        return rows.size();
    }

    @Override public View row(int index)
    {
        List<View> all = rows();
        return index < all.size() ? all.get(index) : null;
    }

    @Override public List<View> rows()
    {
        return new ArrayList<>(rows.values());
    }

    @Override public int with(View inside)
    {
        List<View> all = rows();
        for (int n = 0; n < all.size(); n++)
        {
            if (FilesPage.isInside(all.get(n), inside))
            {
                return n;
            }
        }
        return -1;
    }

    /** For tests: a row by its key. */
    TransferRow rowOf(String key)
    {
        return rows.get(key);
    }

    List<String> keys()
    {
        return new ArrayList<>(rows.keySet());
    }
}
