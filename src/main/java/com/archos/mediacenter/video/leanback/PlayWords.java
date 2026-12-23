package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.player.TitleBlockLine;

/** What a title's play button says (RULES §6): "Play", "Resume · 42 min left", "Resume S1 E5 · 16 min left". */
public final class PlayWords
{
    private PlayWords()
    {
    }

    /** A film, or an episode by itself. */
    public static String of(Video video)
    {
        boolean begun = PreviewSeriesJourney.resumable(video) && !PreviewSeriesJourney.completed(video);
        return begun ? "Resume" + left(video) : "Play";
    }

    /** The episode a show, or a season of it, goes on with once it has been begun. */
    public static String goOn(Episode episode)
    {
        return "Resume S" + episode.getSeasonNumber() + " E" + episode.getEpisodeNumber() + left(episode);
    }

    private static String left(Video video)
    {
        long left = video.getDurationMs() - video.getResumeMs();
        return PreviewSeriesJourney.resumable(video) && left > 0 ? " · " + TitleBlockLine.length(left) + " left" : "";
    }
}
