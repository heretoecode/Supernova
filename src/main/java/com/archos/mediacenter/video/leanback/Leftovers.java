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
 * again; nothing here ever leaves the app's own folders.
 */
final class Leftovers
{
    private static final long DAY = 24L * 60 * 60 * 1000;
    static final long ANSWERS_AFTER = 30 * DAY;
    private static final Pattern ANSWER = Pattern.compile("(movie|tv|collection)_(\\d+)_.*");

    private Leftovers()
    {
    }

    @WorkerThread
    static void clear(Context context, Snapshot library, long now)
    {
        int answers = answers(new File(context.getFilesDir(), PreviewMetadataCache.FOLDER), library, now);
        int posters = CardPosters.clearUnused(context, now);
        if (answers + posters > 0)
        {
            Diagnostics.event("leftovers_cleared", "answers", answers, "posters", posters);
        }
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
