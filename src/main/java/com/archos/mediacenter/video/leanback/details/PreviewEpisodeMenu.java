package com.archos.mediacenter.video.leanback.details;

import android.app.Activity;
import android.app.Dialog;
import android.view.View;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.CopyRows;
import com.archos.mediacenter.video.leanback.PlayWhichCopy;
import com.archos.mediacenter.video.leanback.Deletion;
import com.archos.mediacenter.video.leanback.LibraryHealth;
import com.archos.mediacenter.video.leanback.LibraryItemMenu;
import com.archos.mediacenter.video.leanback.PlayWords;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.PreviewVariants;
import com.archos.mediacenter.video.leanback.Removal;
import com.archos.mediacenter.video.leanback.files.ConnectionGone;
import com.archos.mediacenter.video.leanback.people.GuestNotice;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediacenter.video.utils.PlayUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * An episode card on Details (owner, 18 Nov 2026; docs/0.158/OWNER_NOTES.md §2): OK plays it at once; long-press or
 * the Menu button opens its menu beside the card, as library posters do.
 */
final class PreviewEpisodeMenu {
    private static final String DELETE = "Delete episode file";

    private PreviewEpisodeMenu() {
    }

    /** The ones before it in its season that aren't watched yet, in their order. Pure, for tests. */
    static List<Episode> earlier(Episode episode, List<Episode> season) {
        List<Episode> earlier = new ArrayList<>();
        for (Episode other : season)
            if (other.getEpisodeNumber() < episode.getEpisodeNumber() && !PreviewSeriesJourney.completed(other))
                earlier.add(other);
        earlier.sort(Comparator.comparingInt(Episode::getEpisodeNumber));
        return earlier;
    }

    /** P10: watched, or started (a resume point) and not finished. Pure, for tests. */
    static boolean watchedOrStarted(Episode episode) {
        return PreviewSeriesJourney.completed(episode) || episode.getResumeMs() > 0;
    }

    /** OK on an episode card: plays it, from where you stopped. */
    static void play(Activity activity, Episode episode) {
        PlayUtils.startVideo(activity, episode, PlayerActivity.RESUME_FROM_LAST_POS, false, -1, null, -1);
    }

    /**
     * P3 (owner, 27 Nov): one copy plays at once; more than one opens the films' list beside the card (#315,
     * {@link CopyRows}), the copy last chosen or else the first ticked. A copy that can't be played is greyed, saying
     * why; where only one can be, there is nothing to choose.
     */
    static void playChoosing(Activity activity, View anchor, Episode episode, List<Episode> copies) {
        List<Episode> versions = versions(episode, copies);
        if (versions.stream().filter(copy -> unavailable(activity, copy) == null).count() < 2) {
            play(activity, episode);
            return;
        }
        Episode settled = PlayWhichCopy.settled(activity, versions);
        if (settled != null && unavailable(activity, settled) == null) {
            play(activity, episode, settled);
            return;
        }
        List<String> labels = new ArrayList<>(List.of(CopyRows.HEADING));
        List<String> icons = new ArrayList<>(List.of(""));
        List<String> rows = CopyRows.labels(activity, versions);
        icons.addAll(CopyRows.icons(CopyRows.files(versions)));
        Video picked = PreviewVariants.pickedByHand(activity, versions);
        int ticked = -1;
        for (int i = 0; i < versions.size(); i++) {
            String gone = unavailable(activity, versions.get(i));
            labels.add(versionLabel(rows.get(i), gone));
            if (gone == null && (ticked < 0 || versions.get(i) == picked))
                ticked = i + 1;
        }
        PreviewDialog.menu(activity, anchor, "Choose a Copy", labels.toArray(new String[0]),
                           icons.toArray(new String[0]), ticked, n -> {
            Episode chosen = versions.get(n - 1);
            PreviewVariants.remember(activity, chosen);
            PlayWhichCopy.picked(activity, chosen);
            play(activity, episode, chosen);
        });
    }

    /** One copy of the episode, from where the episode was left. */
    private static void play(Activity activity, Episode episode, Episode copy) {
        if (copy.getId() != episode.getId()) {
            copy.setAutomaticResumeMs(episode.getResumeMs());
            copy.setRemoteResumeMs(episode.getRemoteResumeMs());
        }
        play(activity, copy);
    }

    /** P3: why this copy can't be played just now; null when it can. */
    private static String unavailable(Activity activity, Episode copy) {
        LibraryHealth.State state = LibraryHealth.state(activity, copy);
        if (state == LibraryHealth.State.AVAILABLE)
            return null;
        String reason = ConnectionGone.unavailableReason(activity, copy.getId());
        return reason != null ? reason : LibraryHealth.message(state).toLowerCase(Locale.ROOT);
    }

    /** P3: a version's row; an unavailable one says why and ends as the menu's greyed rows do. Pure, for tests. */
    static String versionLabel(String name, String unavailable) {
        return unavailable == null ? name : name + " · " + unavailable + " — unavailable";
    }

    /** P3: the copies to offer, this device's first, the bound episode always among them. Pure, for tests. */
    static List<Episode> versions(Episode episode, List<Episode> copies) {
        List<Episode> versions = new ArrayList<>();
        if (copies != null)
            for (Episode copy : copies)
                if (copy != null && versions.stream().noneMatch(v -> v.getId() == copy.getId()))
                    versions.add(copy);
        if (versions.stream().noneMatch(v -> v.getId() == episode.getId()))
            versions.add(0, episode);
        return CopyRows.order(versions, PreviewVariants.BEST_FIRST);
    }

    /**
     * The episode's menu beside its card (`details-v3/tv/17`): Playback · Library · Files & Media. Marking happens at
     * once and without a notice (RULES §7b); the menu's row turns round.
     *
     * @param season the episodes of its season that are in the library
     */
    static Dialog show(Activity activity, View card, Episode episode, List<Episode> season) {
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        List<Runnable> commands = new ArrayList<>();
        boolean watched = PreviewSeriesJourney.completed(episode);
        boolean resume = episode.getResumeMs() > 0 && !watched;
        add(labels, icons, commands, "— Playback", null, null);
        add(labels, icons, commands, PlayWords.of(episode), resume ? "resume" : "play",
            () -> play(activity, episode));
        if (resume)
            add(labels, icons, commands, "Play from the start", "history",
                () -> PlayUtils.startVideo(activity, episode, PlayerActivity.RESUME_NO, false, -1, null, -1));
        add(labels, icons, commands, "— Library", null, null);
        // R245 (owner, 18 Dec; replaces P10's wording): not started, Mark as watched; started, both; watched, Reset
        // watch status (it also forgets where you stopped).
        if (!watched)
            add(labels, icons, commands, "Mark as watched", "check",
                () -> DbUtils.markAsRead(activity, episode));
        if (watchedOrStarted(episode))
            add(labels, icons, commands, LibraryItemMenu.RESET, LibraryItemMenu.RESET_ICON,
                () -> DbUtils.markAsNotRead(activity, episode));
        List<Episode> earlier = earlier(episode, season);
        if (!earlier.isEmpty())
            add(labels, icons, commands, "Mark earlier episodes as watched", "ticked-list",
                () -> DbUtils.markAsRead(activity, earlier));
        // Users and tags belong to the show, whichever episode they are changed from.
        String title = Titles.of(episode);
        if (title != null)
            add(labels, icons, commands, TagsList.ofTheShow(activity), TagsList.ICON,
                TagsList.opener(activity, title));
        add(labels, icons, commands, "Fix match", "edit",
            () -> activity.startActivity(new android.content.Intent(activity, FixMatchActivity.class)
                                             .putExtra(FixMatchActivity.EXTRA_VIDEO, episode)));
        // P11 (owner, 27 Nov): Remove from library beside Delete; the file stays where it is.
        add(labels, icons, commands, "Remove from library", "remove library", () -> Removal.from(activity, episode));
        add(labels, icons, commands, "— Files & Media", null, null);
        // R114 (owner, 12 Dec): Subtitles, the same panel as a film's More › Subtitles.
        add(labels, icons, commands, "Subtitles", "sub", () -> EpisodeSubtitles.show(activity, episode));
        if (Deletion.possible(episode))
            add(labels, icons, commands, DELETE, "delete", () -> Deletion.onDetails(activity, episode));
        GuestNotice.lock(activity, labels, commands, "Fix match", "Remove from library", DELETE);
        return PreviewDialog.menu(activity, card, name(episode), labels.toArray(new String[0]),
                                  icons.toArray(new String[0]), -1, n -> {
                                      if (commands.get(n) != null)
                                          commands.get(n).run();
                                  });
    }

    private static void add(List<String> labels, List<String> icons, List<Runnable> commands, String label,
                            String icon, Runnable command) {
        labels.add(label);
        icons.add(icon);
        commands.add(command);
    }

    static String name(Episode episode) {
        String title = episode.getEpisodeName();
        return "Episode " + episode.getEpisodeNumber() + (title == null || title.isEmpty() ? "" : " · " + title);
    }
}
