package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The titles somebody has watched or begun, which Home's hero leaves out. Looked up once for each library: every title
 * used to be held against every watched one, and every show against every episode there is (R340).
 */
final class BegunTitles
{
    private final Set<String> titles = new HashSet<>();
    private final Set<Long> shows = new HashSet<>();

    BegunTitles(Snapshot library)
    {
        for (List<Entry> some : Arrays.asList(library.watched, library.continuingMovies, library.continuingShows))
        {
            for (Entry entry : some)
            {
                titles.add(entry.key());
            }
        }
        for (Entry episode : library.episodes)
        {
            Video video = (Video) episode.media;
            if (video.getResumeMs() > 0 || PreviewLibraryLoader.watched(video))
            {
                shows.add(episode.show);
            }
        }
    }

    boolean has(Entry title)
    {
        return titles.contains(title.key()) || title.media instanceof Tvshow && shows.contains(title.show);
    }
}
