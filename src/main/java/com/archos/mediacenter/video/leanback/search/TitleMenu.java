package com.archos.mediacenter.video.leanback.search;

import android.app.Activity;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.LibraryActions;
import com.archos.mediacenter.video.leanback.LibraryItemMenu;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.utils.PlayUtils;
import java.util.Collections;
import java.util.List;

/**
 * A library title's long-press menu away from the library pages: Playback, then its watch status and Tags. Search adds
 * Fix match, Remove and Delete; Details › More Like This shows it as it is (DETAILS.md, USERS_TAGS.md).
 */
public final class TitleMenu
{
    private TitleMenu()
    {
    }

    /** A show's episodes, for "Resume S2 E3" and Play from the start; none for a film. */
    public static List<PreviewLibraryLoader.Entry> episodes(Activity activity, Tvshow show)
    {
        return show == null ? Collections.emptyList() : SearchShowEpisodes.of(activity, show.getTvshowId());
    }

    /** {@code changed}: run once the title's watch status is another. */
    public static LibraryItemMenu.Spec of(Activity activity, Base media, List<PreviewLibraryLoader.Entry> episodes,
                                          Runnable changed)
    {
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        spec.title = media.getName();
        spec.show = media instanceof Tvshow;
        Video play;
        Video start;
        if (spec.show)
        {
            Tvshow show = (Tvshow) media;
            PreviewSeriesJourney.Selection next = PreviewSeriesJourney.select(activity, episodes);
            play = next.episode == null ? null : (Video) next.episode.media;
            start = SearchShowEpisodes.first(episodes);
            spec.started = next.started && play != null;
            spec.playLabel = PreviewSeriesJourney.playLabel(next);
            spec.watched = show.getEpisodeCount() > 0 && show.isWatched();
        }
        else
        {
            play = (Video) media;
            start = play;
            spec.watched = play.isWatched();
            spec.started = play.getResumeMs() > 0 && !spec.watched;
            long left = play.getDurationMs() - play.getResumeMs();
            String resume = left > 0 ? "Resume · " + PreviewSearch.length(left) + " left" : "Resume";
            spec.playLabel = spec.started ? resume : "Play";
        }
        if (play != null)
        {
            spec.play = () -> play(activity, play, PlayerActivity.RESUME_FROM_LAST_POS);
        }
        if (start != null)
        {
            spec.playFromStart = () -> play(activity, start, PlayerActivity.RESUME_NO);
        }
        spec.markWatched = () -> watched(activity, media, true, changed);
        spec.resetWatch = () -> watched(activity, media, false, changed);
        TagsList.into(activity, spec, Titles.of(media));
        return spec;
    }

    private static void play(Activity activity, Video video, int from)
    {
        PlayUtils.startVideo(activity, video, from, false, -1, null, -1);
    }

    private static void watched(Activity activity, Base media, boolean watched, Runnable changed)
    {
        LibraryActions.markWatched(activity, media, watched);
        changed.run();
    }
}
