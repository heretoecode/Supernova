package com.archos.mediacenter.video.leanback.details;

import android.app.Activity;
import android.app.Dialog;
import android.net.Uri;
import android.view.View;

import com.archos.mediacenter.video.browser.Delete;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.LibraryActions;
import com.archos.mediacenter.video.leanback.LibraryItemMenu;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.people.GuestNotice;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.utils.PlayUtils;
import com.archos.mediaprovider.video.VideoStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * An episode card on Details (owner, 18 Nov 2026; docs/0.158/OWNER_NOTES.md §2): OK plays it at once; long-press or
 * the Menu button opens the same menu as More, beside the card, as library posters do. Deleting an episode when
 * earlier episodes of the season are in the library asks first which to delete (RULES §23.5: Keep file first).
 */
final class PreviewEpisodeMenu {
    private PreviewEpisodeMenu() {
    }

    /** OK on an episode card: plays it, from where you stopped. */
    /** P10: watched, or started (a resume point) and not finished. Pure, for tests. */
    private static void setWatched(Activity activity, Episode episode, boolean watched, String notice) {
        LibraryActions.markWatched(activity, episode, watched);
        UndoNotice.show(activity, notice, () -> {
            LibraryActions.markWatched(activity, episode, !watched);
            refresh(activity);
        });
        refresh(activity);
    }

    static boolean watchedOrStarted(Episode episode) {
        return com.archos.mediacenter.video.leanback.PreviewSeriesJourney.completed(episode)
            || episode.getResumeMs() > 0;
    }

    static void play(Activity activity, Episode episode) {
        PlayUtils.startVideo(activity, episode, PlayerActivity.RESUME_FROM_LAST_POS, false, -1, null, -1);
    }

    /**
     * P3 (owner, 27 Nov): one copy plays at once; more than one opens the films' version menu beside the card
     * ("4K · HDR · 18.2 GB"), best first, the copy last chosen ticked. Only available copies are ever listed.
     */
    static void playChoosing(Activity activity, View anchor, Episode episode, List<Episode> copies) {
        List<Episode> versions = versions(episode, copies);
        if (versions.size() < 2) {
            play(activity, episode);
            return;
        }
        String[] labels = new String[versions.size()];
        String[] icons = new String[versions.size()];
        int ticked = -1;
        for (int i = 0; i < versions.size(); i++) {
            // P3: an unavailable copy is never offered as playable: greyed, saying why.
            labels[i] = versionLabel(
                com.archos.mediacenter.video.leanback.PreviewVariants.shortName(activity, versions.get(i)),
                com.archos.mediacenter.video.leanback.files.ConnectionGone.unavailableReason(activity,
                                                                                         versions.get(i).getId()));
            icons[i] = i == 0 ? "play" : "film";
            if (versions.get(i).getId() == episode.getId())
                ticked = i;
        }
        com.archos.mediacenter.video.leanback.PreviewDialog.menu(activity, anchor, "Play", labels, icons, ticked,
            n -> {
                Episode chosen = versions.get(n);
                com.archos.mediacenter.video.leanback.PreviewVariants.remember(activity, chosen);
                if (chosen.getId() != episode.getId()) {
                    chosen.setAutomaticResumeMs(episode.getResumeMs());
                    chosen.setRemoteResumeMs(episode.getRemoteResumeMs());
                }
                play(activity, chosen);
            });
    }

    /** P3: a version's row; an unavailable one says why and ends as the menu's greyed rows do. Pure, for tests. */
    static String versionLabel(String name, String unavailable) {
        return unavailable == null ? name : name + " · " + unavailable + " — unavailable";
    }

    /** P3: the copies to offer, best first, the bound episode always among them. Pure, for tests. */
    static List<Episode> versions(Episode episode, List<Episode> copies) {
        List<Episode> versions = new ArrayList<>();
        if (copies != null)
            for (Episode copy : copies)
                if (copy != null && versions.stream().noneMatch(v -> v.getId() == copy.getId()))
                    versions.add(copy);
        if (versions.stream().noneMatch(v -> v.getId() == episode.getId()))
            versions.add(0, episode);
        versions.sort(com.archos.mediacenter.video.leanback.PreviewVariants.BEST_FIRST);
        return versions;
    }

    /** The episode's menu beside its card: Playback · Library · Files & Media, as More. */
    static Dialog show(Activity activity, View card, Episode episode, List<Episode> season) {
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        List<Runnable> commands = new ArrayList<>();
        boolean watched = com.archos.mediacenter.video.leanback.PreviewSeriesJourney.completed(episode);
        boolean resume = episode.getResumeMs() > 0 && !watched;
        add(labels, icons, commands, "— Playback", null, null);
        add(labels, icons, commands, resume ? "Resume" : "Play", resume ? "resume" : "play",
            () -> play(activity, episode));
        if (resume)
            add(labels, icons, commands, "Restart episode", "history",
                () -> PlayUtils.startVideo(activity, episode, PlayerActivity.RESUME_NO, false, -1, null, -1));
        add(labels, icons, commands, "— Library", null, null);
        // R245 (owner, 18 Dec; replaces P10's wording): not started, Mark as watched; started, both; watched, Reset
        // watch status (it also forgets where you stopped).
        if (!watched)
            add(labels, icons, commands, "Mark as watched", "check",
                () -> setWatched(activity, episode, true, "Marked as watched"));
        if (watchedOrStarted(episode))
            add(labels, icons, commands, LibraryItemMenu.RESET, LibraryItemMenu.RESET_ICON,
                () -> setWatched(activity, episode, false, "Watch status reset"));
        // Users and tags belong to the show, whichever episode they are changed from.
        String title = Titles.of(episode);
        if (title != null)
            add(labels, icons, commands, TagsList.label(activity, "For the whole show"), TagsList.ICON,
                TagsList.opener(activity, title));
        add(labels, icons, commands, "Fix match", "edit",
            () -> activity.startActivity(new android.content.Intent(activity, FixMatchActivity.class)
                                             .putExtra(FixMatchActivity.EXTRA_VIDEO, episode)));
        // P11 (owner, 27 Nov): Remove from library beside Delete; the file stays where it is.
        add(labels, icons, commands, "Remove from library", "remove library", () -> {
            LibraryActions.removeFromLibrary(activity, episode, true);
            UndoNotice.show(activity, name(episode) + " left the library", () -> {
                LibraryActions.removeFromLibrary(activity, episode, false);
                refresh(activity);
            });
            refresh(activity);
        });
        add(labels, icons, commands, "— Files & Media", null, null);
        // R114 (owner, 12 Dec): Subtitles, the same panel as a film's More › Subtitles.
        add(labels, icons, commands, "Subtitles", "sub", () -> EpisodeSubtitles.show(activity, episode));
        add(labels, icons, commands, "Delete episode", "delete", () -> delete(activity, episode, season));
        GuestNotice.lock(activity, labels, commands, "Fix match", "Remove from library", "Delete episode");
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

    /** The episodes of the same season, in the library, that come before this one. */
    static List<Episode> earlier(Episode episode, List<Episode> season) {
        List<Episode> out = new ArrayList<>();
        for (Episode other : season)
            if (other != null && other.getId() != episode.getId()
                && other.getSeasonNumber() == episode.getSeasonNumber()
                && other.getEpisodeNumber() < episode.getEpisodeNumber() && other.getFileUri() != null)
                out.add(other);
        out.sort((a, b) -> Integer.compare(a.getEpisodeNumber(), b.getEpisodeNumber()));
        return out;
    }

    /** "1 and 2", "1, 2 and 3". */
    static String numbers(List<Episode> episodes) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < episodes.size(); i++) {
            if (i > 0)
                out.append(i == episodes.size() - 1 ? " and " : ", ");
            out.append(episodes.get(i).getEpisodeNumber());
        }
        return out.toString();
    }

    private static final String[] COUNTS = {"", "one", "both", "all three", "all four", "all five", "all six",
                                            "all seven", "all eight", "all nine", "all ten"};

    /** "Delete both", "Delete all three" … "Delete all 14". */
    static String deleteAll(int count) {
        return "Delete " + (count < COUNTS.length ? COUNTS[count] : "all " + count);
    }

    /**
     * Delete episode: one warning. With earlier episodes of the season in the library it says so and offers
     * Keep file · Delete episode N only · Delete all · Choose…; nothing earlier goes without that step.
     */
    static void delete(Activity activity, Episode episode, List<Episode> season) {
        List<Episode> earlier = earlier(episode, season);
        if (earlier.isEmpty()) {
            // P21 (owner, 27 Nov): every delete opens the one delete warning (LIBRARY.md › Delete warnings), never
            // the old centred warning.
            LibraryActions.confirmDelete(activity, episode, name(episode), () -> refresh(activity));
            return;
        }
        List<Episode> all = new ArrayList<>(earlier);
        all.add(episode);
        String message = "You also have episode" + (earlier.size() > 1 ? "s " : " ") + numbers(earlier)
            + " of this season. The files are deleted from their drive or server. This can't be undone.";
        String[] choices = {"Keep file", "Delete episode " + episode.getEpisodeNumber() + " only",
                            deleteAll(all.size()), "Choose…"};
        Dialog dialog = PreviewDialog.message(activity, "Delete " + name(episode) + "?", message, false, choices, 0,
                                              index -> {
                                                  if (index == 1)
                                                      LibraryActions.confirmDelete(activity, episode, name(episode),
                                                                                   () -> refresh(activity));
                                                  else if (index == 2)
                                                      deleteFiles(activity, all);
                                                  else if (index == 3)
                                                      choose(activity, episode, all);
                                              });
        for (int i : new int[] {1, 2}) {
            android.widget.TextView remove =
                dialog.findViewById(android.R.id.content).findViewWithTag("semantic:dialog.action." + i);
            if (remove != null)
                remove.setTextColor(com.archos.mediacenter.video.leanback.SupernovaStyle.destructiveContent());
        }
    }

    private static List<Episode> single(Episode episode) {
        List<Episode> one = new ArrayList<>();
        one.add(episode);
        return one;
    }

    /** Choose…: the shared choice list with ticks, Select all at its top, then the same warning for what's ticked. */
    static Dialog choose(Activity activity, Episode episode, List<Episode> all) {
        String[] labels = new String[all.size() + 2];
        labels[0] = "Select all";
        for (int i = 0; i < all.size(); i++)
            labels[i + 1] = name(all.get(i));
        labels[labels.length - 1] = "Done";
        Set<Integer> ticked = new TreeSet<>();
        ticked.add(all.size());
        Dialog[] shown = new Dialog[1];
        shown[0] = PreviewDialog.choose(activity, "Choose episodes", labels, 1, ticked, false, index -> {
            if (index == labels.length - 1) {
                shown[0].dismiss();
                List<Episode> chosen = new ArrayList<>();
                for (int i : ticked)
                    chosen.add(all.get(i - 1));
                if (!chosen.isEmpty())
                    confirmChosen(activity, chosen);
                return;
            }
            if (index == 0) {
                boolean every = ticked.size() == all.size();
                ticked.clear();
                if (!every)
                    for (int i = 1; i <= all.size(); i++)
                        ticked.add(i);
            } else if (!ticked.remove(index))
                ticked.add(index);
            for (int i = 0; i < labels.length - 1; i++) {
                View check = shown[0].findViewById(android.R.id.content).findViewWithTag("preview-check:" + i);
                if (check != null)
                    check.setVisibility(i == 0 ? (ticked.size() == all.size() ? View.VISIBLE : View.INVISIBLE)
                                               : ticked.contains(i) ? View.VISIBLE : View.INVISIBLE);
            }
        });
        return shown[0];
    }

    private static void confirmChosen(Activity activity, List<Episode> chosen) {
        String title = chosen.size() == 1 ? "Delete " + name(chosen.get(0)) + "?"
                                          : "Delete episodes " + numbers(chosen) + "?";
        warn(activity, title, chosen);
    }

    /**
     * P21 (owner, 27 Nov): several episodes or a season open the one delete warning too (LIBRARY.md › Delete
     * warnings): every file listed with its size and where it lives, Keep focused first.
     */
    static void warn(Activity activity, String title, List<Episode> episodes) {
        List<com.archos.mediacenter.video.leanback.DeleteWarning.File> files = new ArrayList<>();
        for (Episode e : episodes)
            if (e.getFileUri() != null)
                files.add(new com.archos.mediacenter.video.leanback.DeleteWarning.File(
                    e.getFileUri(), e.getFileUri().getLastPathSegment(), "", Delete.serverName(e.getFileUri()),
                    e.getSize()));
        if (files.isEmpty())
            return;
        com.archos.mediacenter.video.leanback.DeleteWarning.show(activity, title, false, files, false,
            (chosen, history, fromTrakt, emptyFolder) -> {
                List<Episode> picked = new ArrayList<>();
                for (Episode e : episodes)
                    if (e.getFileUri() != null && chosen.contains(e.getFileUri()))
                        picked.add(e);
                deleteFiles(activity, picked);
            });
    }

    /** R4: Delete season, with the delete warning (Keep files first). */
    static void deleteSeason(Activity activity, int season, List<Episode> episodes) {
        String what = season == 0 ? "the specials" : "season " + season;
        warn(activity, "Delete " + what + "?", episodes);
    }

    private static void deleteFiles(Activity activity, List<Episode> episodes) {
        List<Uri> files = new ArrayList<>();
        for (Episode e : episodes)
            if (e.getFileUri() != null)
                files.add(e.getFileUri());
        if (files.isEmpty())
            return;
        Delete delete = new Delete(new Delete.DeleteListener() {
            public void onVideoFileRemoved(Uri videoFile, boolean askForFolderRemoval, Uri folderToDelete) {
                refresh(activity);
            }

            public void onDeleteVideoFailed(Uri videoFile) {
                com.archos.mediacenter.video.leanback.PreviewNotice.show(activity, Delete.failureMessage(videoFile),
                                                                         true);
            }

            public void onFolderRemoved(Uri folder) {
            }

            public void onDeleteSuccess() {
                refresh(activity);
            }
        }, activity);
        if (files.size() == 1)
            delete.startDeleteProcess(files.get(0));
        else
            delete.startMultipleDeleteProcess(files);
    }

    private static void refresh(Activity activity) {
        activity.getContentResolver().notifyChange(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, null);
    }
}
