package com.archos.mediacenter.video.leanback;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Season;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediaprovider.video.VideoStore;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * What a library poster's long-press menu does (page sheet LIBRARY.md): mark as watched, remove from the library and
 * find the files to delete, for a film or a whole show. Works on the library database only; the page shows the
 * Undo notice or the delete warning.
 */
public final class LibraryActions
{
    private static final String SHOW_VIDEOS =
        "_id IN (SELECT video_id FROM episode e JOIN show s ON e.show_episode=s._id WHERE s._id=?)";

    private LibraryActions()
    {
    }

    /** Marks a film, or every episode of a show season by season (so Trakt hears of it), as watched or not. */
    public static void markWatched(Context context, Object media, boolean watched)
    {
        if (media instanceof Video)
        {
            if (watched)
            {
                DbUtils.markAsRead(context, (Video) media);
            }
            else
            {
                DbUtils.markAsNotRead(context, (Video) media);
            }
            return;
        }
        if (!(media instanceof Tvshow))
        {
            return;
        }
        Tvshow show = (Tvshow) media;
        for (int number : seasons(context, show.getTvshowId()))
        {
            Season season = new Season(show.getTvshowId(), show.getName(), show.getPosterUri(), number, 0, 0);
            if (watched)
            {
                DbUtils.markAsRead(context, season);
            }
            else
            {
                DbUtils.markAsNotRead(context, season);
            }
        }
    }

    /** Hides a film or a whole show from the library (the file stays); {@code false} brings it back (Undo). */
    public static void removeFromLibrary(Context context, Object media, boolean removed)
    {
        if (media instanceof Video)
        {
            if (removed)
            {
                DbUtils.markAsHiddenByUser(context, (Video) media);
            }
            else
            {
                DbUtils.markAsNotHiddenByUser(context, (Video) media);
            }
            return;
        }
        if (media instanceof Tvshow)
        {
            ContentValues values = new ContentValues();
            values.put(VideoStore.Video.VideoColumns.ARCHOS_HIDDEN_BY_USER, removed ? 1 : 0);
            context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values, SHOW_VIDEOS,
                                                new String[] {Long.toString(((Tvshow) media).getTvshowId())});
        }
    }

    /** The files a delete would remove: the film's file, or every episode file of the show. */
    public static List<Uri> files(Context context, Object media)
    {
        List<Uri> result = new ArrayList<>();
        if (media instanceof Movie && ((Movie) media).getFileUri() != null)
        {
            result.add(((Movie) media).getFileUri());
            return result;
        }
        if (!(media instanceof Tvshow))
        {
            return result;
        }
        String[] projection = {VideoStore.MediaColumns.DATA};
        try (Cursor cursor = context.getContentResolver().query(
                 VideoStore.Video.Media.EXTERNAL_CONTENT_URI, projection, SHOW_VIDEOS,
                 new String[] {Long.toString(((Tvshow) media).getTvshowId())}, null))
        {
            while (cursor != null && cursor.moveToNext())
            {
                String path = cursor.getString(0);
                if (path != null && !path.isEmpty())
                {
                    result.add(path.contains("://") ? Uri.parse(path) : Uri.fromFile(new java.io.File(path)));
                }
            }
        }
        catch (RuntimeException unavailable)
        {
            return result;
        }
        return result;
    }

    private static TreeSet<Integer> seasons(Context context, long show)
    {
        TreeSet<Integer> numbers = new TreeSet<>();
        String[] projection = {VideoStore.Video.VideoColumns.SCRAPER_E_SEASON};
        try (Cursor cursor = context.getContentResolver().query(
                 VideoStore.Video.Media.EXTERNAL_CONTENT_URI, projection, SHOW_VIDEOS,
                 new String[] {Long.toString(show)}, null))
        {
            while (cursor != null && cursor.moveToNext())
            {
                numbers.add(cursor.getInt(0));
            }
        }
        catch (RuntimeException unavailable)
        {
            return numbers;
        }
        return numbers;
    }

    /**
     * Delete file(s) from a long-press menu or Details: the delete warning (LIBRARY.md, RULES §7b) with the film's
     * versions or the show's episodes, Clean Up, "Keep" focused first; then the chosen files go and {@code changed}
     * runs so the page refreshes.
     */
    public static void confirmDelete(Context context, Object media, String name, Runnable changed)
    {
        confirmDelete(context, media, name, changed, (Leaving) null);
    }

    /**
     * R108 (owner, 12 Dec): from a library page, Details or Search a show matches as a whole show (every episode in
     * one go), not as its first episode. A single episode is matched from Files or on that episode's own menu.
     */
    public static void openShowMatch(Context context, Tvshow show)
    {
        Class<?> page = com.archos.mediacenter.video.leanback.scrapping.ManualShowScrappingActivity.class;
        android.content.Intent intent = new android.content.Intent(context, page);
        intent.putExtra(ShowMatch.NAME, show.getName());
        intent.putExtra(ShowMatch.ID, show.getTvshowId());
        android.net.Uri poster = show.getPosterUri();
        if (poster != null)
        {
            intent.putExtra(ShowMatch.POSTER, poster.toString());
        }
        context.startActivity(intent);
    }

    /** The whole-show Fix match page's extras (ManualShowScrappingActivity's names). */
    static final class ShowMatch
    {
        static final String NAME = com.archos.mediacenter.video.leanback.scrapping.ManualShowScrappingActivity
            .EXTRA_TVSHOW_NAME;
        static final String ID = com.archos.mediacenter.video.leanback.scrapping.ManualShowScrappingActivity
            .EXTRA_TVSHOW_ID;
        static final String POSTER = com.archos.mediacenter.video.leanback.scrapping.ManualShowScrappingActivity
            .EXTRA_TVSHOW_POSTER;

        private ShowMatch()
        {
        }
    }

    /**
     * R100 (owner, 232024): what a page does while the files go. When the whole title is deleted its poster leaves at
     * once ({@link #gone}); if a file can't be deleted it comes back ({@link #back}) with a notice saying which file
     * and why.
     */
    public interface Leaving
    {
        void gone();

        void back();
    }

    /** "Deleting Match of the Day · 2 files". */
    static String deletingWords(String name, int files)
    {
        return "Deleting " + name + " · " + files + (files == 1 ? " file" : " files");
    }

    /** The failure notice names the file: "Pilot.mkv: Home server didn't allow this file to be deleted." */
    static String failedWords(String fileName, String reason)
    {
        return fileName == null || fileName.isEmpty() ? reason : fileName + ": " + reason;
    }

    public static void confirmDelete(Context context, Object media, String name, Runnable changed, Leaving leaving)
    {
        if (media instanceof Tvshow)
        {
            // A show's folders are listed too (network folders included), so read them away from the screen.
            android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
            new Thread(() -> {
                try
                {
                    List<DeleteWarning.File> files = warningFiles(context, media);
                    files = withFilesNotInLibrary(files);
                    List<DeleteWarning.File> found = files;
                    main.post(() -> confirmDeleteSafely(context, media, name, changed, found, leaving));
                }
                catch (RuntimeException failure)
                {
                    // R19: any failure in the delete path is a plain message, never the end of the app.
                    com.archos.mediacenter.video.diagnostics.Diagnostics.error("delete_warning_failed", failure);
                    main.post(() -> PreviewNotice.show(context, couldNotDelete(failure), true));
                }
            }, "delete-warning-files").start();
            return;
        }
        try
        {
            confirmDelete(context, media, name, changed, warningFiles(context, media), leaving);
        }
        catch (RuntimeException failure)
        {
            com.archos.mediacenter.video.diagnostics.Diagnostics.error("delete_warning_failed", failure);
            PreviewNotice.show(context, couldNotDelete(failure), true);
        }
    }

    private static void confirmDeleteSafely(Context context, Object media, String name, Runnable changed,
                                            List<DeleteWarning.File> files, Leaving leaving)
    {
        try
        {
            confirmDelete(context, media, name, changed, files, leaving);
        }
        catch (RuntimeException failure)
        {
            com.archos.mediacenter.video.diagnostics.Diagnostics.error("delete_warning_failed", failure);
            PreviewNotice.show(context, couldNotDelete(failure), true);
        }
    }

    /** R19: "Couldn't delete: …" with the failure's own words when it has any. */
    static String couldNotDelete(Throwable failure)
    {
        String why = failure == null ? null : failure.getMessage();
        if (why == null || why.trim().isEmpty())
        {
            return "Couldn't delete: something went wrong. Nothing was removed.";
        }
        return "Couldn't delete: " + why.trim() + ". Nothing was removed.";
    }

    /**
     * LIBRARY.md › a show: "Tick the episodes to delete, including any not yet in your library": the other video
     * files in the folders that hold its episodes, each with the "Not in library" pill, in season order (a file name's
     * S01E02 decides its season). Folders that can't be read add nothing.
     */
    static List<DeleteWarning.File> withFilesNotInLibrary(List<DeleteWarning.File> known)
    {
        java.util.Set<String> seen = new java.util.HashSet<>();
        java.util.Set<Uri> folders = new java.util.LinkedHashSet<>();
        for (DeleteWarning.File file : known)
        {
            seen.add(String.valueOf(file.uri));
            Uri parent = com.archos.filecorelibrary.FileUtils.getParentUrl(file.uri);
            if (parent != null)
            {
                folders.add(parent);
            }
        }
        List<DeleteWarning.File> strangers = new ArrayList<>();
        for (Uri folder : folders)
        {
            try
            {
                List<com.archos.filecorelibrary.MetaFile2> listed =
                    com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp.getRawListerForUrl(folder)
                        .getFileList();
                for (com.archos.filecorelibrary.MetaFile2 each : listed == null
                         ? java.util.Collections.<com.archos.filecorelibrary.MetaFile2>emptyList() : listed)
                {
                    if (each.isDirectory() || seen.contains(String.valueOf(each.getUri()))
                        || !com.archos.mediacenter.video.leanback.files.FolderBrowser.videoName(each.getName()))
                    {
                        continue;
                    }
                    seen.add(String.valueOf(each.getUri()));
                    DeleteWarning.File file = new DeleteWarning.File(
                        each.getUri(), each.getName(), "",
                        com.archos.mediacenter.video.browser.Delete.serverName(each.getUri()), each.length());
                    file.inLibrary = false;
                    file.season = seasonOf(each.getName());
                    int number = episodeOf(each.getName());
                    if (file.season >= 0 && number >= 0)
                    {
                        file.episode = episodeLine(file.season, number, "", each.getName());
                    }
                    strangers.add(file);
                }
            }
            catch (Exception unreadable)
            {
                // The warning still lists what the library knows.
            }
        }
        if (strangers.isEmpty())
        {
            return known;
        }
        List<DeleteWarning.File> all = new ArrayList<>(known);
        all.addAll(strangers);
        // Stable: the library's own order inside a season, files it doesn't know after them; "Other" last.
        all.sort((a, b) -> Integer.compare(a.season < 0 ? Integer.MAX_VALUE : a.season,
                                           b.season < 0 ? Integer.MAX_VALUE : b.season));
        return all;
    }

    private static final java.util.regex.Pattern SEASON_EPISODE =
        java.util.regex.Pattern.compile("(?i)s(\\d{1,4})\\s*e(\\d{1,4})");

    /** The season in a file name ("Show.S02E05.mkv" → 2, "…S2026E1202" → 2026), or -1. */
    static int seasonOf(String name)
    {
        java.util.regex.Matcher match = SEASON_EPISODE.matcher(name == null ? "" : name);
        return match.find() ? Integer.parseInt(match.group(1)) : -1;
    }

    /** The episode in a file name ("Show.S02E05.mkv" → 5), or -1. */
    static int episodeOf(String name)
    {
        java.util.regex.Matcher match = SEASON_EPISODE.matcher(name == null ? "" : name);
        return match.find() ? Integer.parseInt(match.group(2)) : -1;
    }

    /**
     * R99: "S1 E1 · The Long Tide"; an episode without a TMDB name (none, or only the file's own name, e.g. "Match of
     * the Day 1964 S2026E1202") reads "S2026 E1202 · Episode 1202".
     */
    static String episodeLine(int season, int episode, String name, String fileName)
    {
        String own = name == null ? "" : name.trim();
        String file = fileName == null ? "" : fileName;
        int dot = file.lastIndexOf('.');
        String bare = dot > 0 ? file.substring(0, dot) : file;
        if (own.isEmpty() || own.equalsIgnoreCase(file) || own.equalsIgnoreCase(bare)
            || SEASON_EPISODE.matcher(own).find())
        {
            own = "Episode " + episode;
        }
        return "S" + season + " E" + episode + " · " + own;
    }

    private static void confirmDelete(Context context, Object media, String name, Runnable changed,
                                      List<DeleteWarning.File> files, Leaving leaving)
    {
        boolean show = media instanceof Tvshow;
        if (files.isEmpty())
        {
            for (Uri uri : files(context, media))
            {
                files.add(new DeleteWarning.File(uri, uri.getLastPathSegment(), "",
                                                 com.archos.mediacenter.video.browser.Delete.serverName(uri), 0));
            }
        }
        if (files.isEmpty())
        {
            return;
        }
        boolean trakt = com.archos.mediacenter.utils.trakt.Trakt.isTraktV2Enabled(
            context, androidx.preference.PreferenceManager.getDefaultSharedPreferences(context));
        DeleteWarning.show(context, name, show, files, trakt, (chosen, history, fromTrakt, emptyFolder) -> {
            // Clean Up: clearing the viewing history marks the title unwatched; when Trakt is connected that change
            // also leaves Trakt's history (the app's usual sync), so the Trakt switch does the same here.
            if (history || fromTrakt)
            {
                markWatched(context, media, false);
            }
            // R100: the poster goes at once when the whole title goes; the files are deleted behind it.
            Leaving whole = chosen.size() == files.size() ? leaving : null;
            if (whole != null)
            {
                whole.gone();
            }
            PreviewNotice.show(context, deletingWords(name, chosen.size()), false);
            delete(context, chosen, changed, emptyFolder, whole);
        });
    }

    /**
     * The files the warning lists: every version of a film (same TMDB title), or every episode file of a show. R36:
     * never a copy on a connection the owner no longer has, and one copy of a file recorded twice.
     */
    static List<DeleteWarning.File> warningFiles(Context context, Object media)
    {
        List<DeleteWarning.File> all = everyWarningFile(context, media);
        List<Uri> connections = com.archos.mediacenter.video.leanback.files.StaleConnections.connections(context);
        List<DeleteWarning.File> reachable =
            com.archos.mediacenter.video.leanback.files.StaleConnections.reachable(connections, all, file -> file.uri);
        List<Uri> addresses = new ArrayList<>();
        for (DeleteWarning.File file : reachable)
            addresses.add(file.uri);
        List<Uri> once = com.archos.mediacenter.video.leanback.files.StaleConnections.oneCopyEach(addresses,
                                                                                                  connections);
        List<DeleteWarning.File> result = new ArrayList<>();
        for (DeleteWarning.File file : reachable)
            if (once.contains(file.uri))
            {
                result.add(file);
                once.remove(file.uri);
            }
        return result;
    }

    private static List<DeleteWarning.File> everyWarningFile(Context context, Object media)
    {
        List<DeleteWarning.File> result = new ArrayList<>();
        String selection;
        String[] args;
        if (media instanceof Movie)
        {
            long online = ((Movie) media).getOnlineId();
            if (online <= 0)
            {
                result.add(file(context, (Movie) media));
                return result;
            }
            selection = VideoStore.Video.VideoColumns.SCRAPER_M_ONLINE_ID + "=?";
            args = new String[] {Long.toString(online)};
        }
        else if (media instanceof Tvshow)
        {
            selection = VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID + "=?";
            args = new String[] {Long.toString(((Tvshow) media).getTvshowId())};
        }
        else if (media instanceof Video)
        {
            result.add(file(context, (Video) media));
            return result;
        }
        else
        {
            return result;
        }
        // R19: a plain database query, never NOVA's EpisodesLoader: a screen loader needs a main-thread handler,
        // and this runs on a background thread ("Can't create handler inside thread", 6 Dec 03:34).
        String sort = media instanceof Tvshow ? VideoStore.Video.VideoColumns.SCRAPER_E_SEASON + ", "
                                                    + VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE
                                              : null;
        try (Cursor cursor = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                                                                warningProjection(), selection, args, sort))
        {
            if (cursor == null)
            {
                return result;
            }
            com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper mapper =
                new com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper();
            mapper.bindColumns(cursor);
            while (cursor.moveToNext())
            {
                Object item = mapper.bind(cursor);
                if (item instanceof Video && ((Video) item).getFileUri() != null)
                {
                    result.add(file(context, (Video) item));
                }
            }
        }
        catch (RuntimeException unavailable)
        {
            return result;
        }
        return result;
    }

    /** The columns the delete warning reads: the library's usual video columns, no loader needed. */
    static String[] warningProjection()
    {
        return com.archos.mediacenter.video.browser.loader.VideoLoader.mProjection;
    }

    private static DeleteWarning.File file(Context context, Video video)
    {
        Uri uri = video.getFileUri();
        DeleteWarning.File file = new DeleteWarning.File(
            uri, video.getFilenameNonCryptic(), PreviewVariants.fileBadge(context, video),
            com.archos.mediacenter.video.browser.Delete.serverName(uri), video.getSize());
        if (video instanceof com.archos.mediacenter.video.browser.adapters.object.Episode)
        {
            com.archos.mediacenter.video.browser.adapters.object.Episode e =
                (com.archos.mediacenter.video.browser.adapters.object.Episode) video;
            file.season = e.getSeasonNumber();
            file.episode = episodeLine(e.getSeasonNumber(), e.getEpisodeNumber(), e.getEpisodeName(),
                                       video.getFilenameNonCryptic());
        }
        return file;
    }

    /** A folder on this device with nothing at all left in it. Remote folders are left alone. */
    static boolean emptyLocalFolder(Uri folder)
    {
        if (!"file".equals(folder.getScheme()) || folder.getPath() == null)
        {
            return false;
        }
        String[] left = new java.io.File(folder.getPath()).list();
        return left != null && left.length == 0;
    }

    private static void delete(Context context, List<Uri> files, Runnable changed, boolean emptyFolder,
                               Leaving leaving)
    {
        if (files.isEmpty() || !(context instanceof android.app.Activity))
        {
            return;
        }
        com.archos.mediacenter.video.browser.Delete[] holder = {null};
        com.archos.mediacenter.video.browser.Delete delete = new com.archos.mediacenter.video.browser.Delete(
            new com.archos.mediacenter.video.browser.Delete.DeleteListener()
            {
                public void onVideoFileRemoved(Uri videoFile, boolean askForFolderRemoval, Uri folderToDelete)
                {
                    // Clean Up › Delete the folder if it's left empty: only when nothing at all is left in it.
                    if (emptyFolder && folderToDelete != null && emptyLocalFolder(folderToDelete))
                    {
                        holder[0].deleteFolder(folderToDelete);
                    }
                    if (com.archos.mediacenter.video.browser.Delete.wasConnectionGone(videoFile))
                    {
                        PreviewNotice.show(context,
                                           com.archos.mediacenter.video.browser.Delete.connectionGoneMessage(videoFile),
                                           false);
                    }
                    else if (com.archos.mediacenter.video.browser.Delete.wasAlreadyGone(videoFile))
                    {
                        // M2: the delete warning's wording (RULES §7b).
                        PreviewNotice.show(context, "This file was already gone from "
                                           + com.archos.mediacenter.video.browser.Delete.serverName(videoFile)
                                           + ", so it's been removed from your library.", false);
                    }
                    // R36: the same file's other records (a hidden second source) leave the library with it.
                    Context app = context.getApplicationContext();
                    new Thread(() -> com.archos.mediacenter.video.leanback.files.StaleConnections.forgetOtherRecords(
                        app, videoFile), "SupernovaForgetRecords").start();
                    changed.run();
                }

                public void onDeleteVideoFailed(Uri videoFile)
                {
                    if (leaving != null)
                    {
                        leaving.back();
                    }
                    PreviewNotice.show(context, failedWords(videoFile == null ? "" : videoFile.getLastPathSegment(),
                                                            com.archos.mediacenter.video.browser.Delete.failureMessage(
                                                                videoFile)), true);
                }

                public void onFolderRemoved(Uri folder)
                {
                }

                public void onDeleteSuccess()
                {
                    PreviewNotice.show(context, "Deleted", false);
                    changed.run();
                }
            }, context);
        holder[0] = delete;
        if (files.size() == 1)
        {
            delete.startDeleteProcess(files.get(0));
        }
        else
        {
            delete.startMultipleDeleteProcess(files);
        }
    }
}
