package com.archos.mediacenter.video.leanback;

import android.content.Context;

import androidx.annotation.WorkerThread;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.presenter.CardPosters;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * R434: what the app kept for itself and no longer needs: the catalogue's answers about titles that aren't in the
 * library (looked at once, or gone since) and card-sized posters no card has asked for. Both can be fetched or made
 * again. And half-finished files of an upload, a restore or an export that was cut off. Only the app's own folders
 * are ever looked at.
 */
final class Leftovers
{
    private static final long DAY = 24L * 60 * 60 * 1000;
    static final long ANSWERS_AFTER = 30 * DAY;
    private static final Pattern ANSWER = Pattern.compile("(movie|tv|collection)_(\\d+)_.*");

    static final long CUT_OFF_AFTER = 2 * DAY;
    private static final Pattern CUT_OFF = Pattern.compile(
        "webdav_upload_.*\\.tmp|subtitle-transfer-.*\\.tmp|supernova-format-.*\\.part|" +
        "supernova-diagnostic-export-[a-f0-9-]{36}|restore-[a-f0-9-]{36}");
    private static final Pattern ANY = Pattern.compile(".*");
    /** Folders of the cache where every file is one backup or restore on its way. */
    private static final String[] ON_THEIR_WAY = {"supernova-logical-backups", "supernova-logical-restore"};

    private Leftovers()
    {
    }

    @WorkerThread
    static void clear(Context context, Snapshot library, long now)
    {
        int answers = answers(new File(context.getFilesDir(), PreviewMetadataCache.FOLDER), library, now);
        int posters = CardPosters.clearUnused(context, now);
        int cutOff = cutOff(context.getCacheDir(), CUT_OFF, now);
        for (String folder : ON_THEIR_WAY)
        {
            cutOff += cutOff(new File(context.getCacheDir(), folder), ANY, now);
        }
        if (answers + posters + cutOff > 0)
        {
            Diagnostics.event("leftovers_cleared", "answers", answers, "posters", posters, "cut_off", cutOff);
        }
    }

    private static int cutOff(File folder, Pattern names, long now)
    {
        File[] files = folder.listFiles();
        if (files == null)
        {
            return 0;
        }
        int gone = 0;
        for (File file : files)
        {
            if (names.matcher(file.getName()).matches() && now - file.lastModified() > CUT_OFF_AFTER && remove(file))
            {
                gone++;
            }
        }
        return gone;
    }

    private static boolean remove(File file)
    {
        File[] inside = file.isDirectory() ? file.listFiles() : null;
        if (inside != null)
        {
            for (File each : inside)
            {
                remove(each);
            }
        }
        return file.delete();
    }

    private static int answers(File folder, Snapshot library, long now)
    {
        File[] files = folder.listFiles();
        if (files == null)
        {
            return 0;
        }
        Set<String> ours = new HashSet<>();
        add(ours, library.technical);
        add(ours, library.episodes);
        add(ours, library.shows);
        int gone = 0;
        for (File file : files)
        {
            Matcher name = ANSWER.matcher(file.getName());
            if (name.matches() && !ours.contains(name.group(1) + "_" + name.group(2)) &&
                now - file.lastModified() > ANSWERS_AFTER && file.delete())
            {
                gone++;
            }
        }
        return gone;
    }

    private static void add(Set<String> ours, List<Entry> titles)
    {
        for (Entry title : titles)
        {
            ours.add((title.media instanceof Movie ? "movie_" : "tv_") + title.onlineId);
        }
    }
}
