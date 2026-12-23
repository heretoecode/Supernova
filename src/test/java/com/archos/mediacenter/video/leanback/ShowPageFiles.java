package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;

import java.util.ArrayList;
import java.util.List;

/** A show's Details given its files the way its own page gives them: every file, and the episode to go on with. */
public final class ShowPageFiles
{
    private ShowPageFiles()
    {
    }

    @SafeVarargs
    public static void give(PreviewMoviePage page, List<Episode>... seasons)
    {
        List<Entry> files = new ArrayList<>();
        for (List<Episode> season : seasons)
        {
            for (Episode episode : season)
            {
                files.add(new Entry(episode, 1, 8, "Drama"));
            }
        }
        page.setFiles(files, PreviewSeriesJourney.inSeason(files));
    }
}
