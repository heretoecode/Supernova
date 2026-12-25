package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.List;

/**
 * Numbers that stand for all that the pages show of a title, or of the whole library: the same number again, and
 * nothing has to be drawn again. No text is written for it (0.161.1): with ten thousand films that was tens of
 * megabytes at each reading of the library, and each open page kept its own.
 */
final class LibraryMark
{
    private LibraryMark()
    {
    }

    static long of(Snapshot library)
    {
        long mark = with(0, library.technical);
        mark = with(mark, library.episodes);
        mark = with(mark, library.unmatched);
        mark = with(mark, library.movies);
        mark = with(mark, library.shows);
        mark = with(mark, library.featured);
        mark = with(mark, library.recent);
        mark = with(mark, library.played);
        mark = with(mark, library.watched);
        mark = with(mark, library.continuingMovies);
        return with(mark, library.continuingShows);
    }

    static long with(long mark, List<Entry> titles)
    {
        mark = with(mark, titles.size());
        for (Entry title : titles)
        {
            mark = with(mark, of(title));
        }
        return mark;
    }

    static long of(Entry title)
    {
        long mark = with(facts(title.media), title.show);
        mark = with(mark, title.onlineId);
        mark = with(mark, PreviewPages.displayName(title));
        mark = with(mark, title.backdrop);
        mark = with(mark, title.media.getPosterUri());
        mark = with(mark, title.secondary);
        mark = with(mark, title.tagline);
        mark = with(mark, title.genres);
        mark = with(mark, title.releaseDate);
        mark = with(mark, title.resolution);
        mark = with(mark, title.audio);
        mark = with(mark, title.codec);
        mark = with(mark, title.hdr);
        mark = with(mark, title.added);
        mark = with(mark, title.modified);
        mark = with(mark, title.bytes);
        mark = with(mark, title.runtime);
        mark = with(mark, title.bitrate);
        mark = with(mark, title.seasons);
        mark = with(mark, title.episodes);
        mark = with(mark, title.watchedEpisodes);
        mark = with(mark, (title.active ? 1 : 0) + (title.started ? 2 : 0) + (title.heroEligible ? 4 : 0)
                          + (title.heroSequential ? 8 : 0));
        mark = with(mark, title.path);
        mark = with(mark, title.language);
        mark = with(mark, title.studio);
        mark = with(mark, title.collection);
        mark = with(mark, title.sortTitle);
        mark = with(mark, title.playedAt);
        return with(mark, title.homeMetadata);
    }

    private static long facts(Base media)
    {
        if (media instanceof Tvshow)
        {
            Tvshow show = (Tvshow) media;
            long mark = with(1, show.getTvshowId());
            mark = with(mark, show.getYear());
            mark = with(mark, show.getSeasonCount());
            mark = with(mark, show.getEpisodeCount());
            return with(mark, show.getEpisodeWatchedCount());
        }
        if (!(media instanceof Video))
        {
            return 0;
        }
        Video video = (Video) media;
        long mark = with(2, video.getId());
        mark = with(mark, video.getResumeMs());
        mark = with(mark, video.getDurationMs());
        mark = with(mark, video.getLastPlayed());
        mark = with(mark, (video.isWatched() ? 1 : 0) + (video.isUserHidden() ? 2 : 0));
        mark = with(mark, video.getDescriptionBody());
        if (media instanceof Episode)
        {
            Episode episode = (Episode) media;
            mark = with(mark, episode.getSeasonNumber());
            mark = with(mark, episode.getEpisodeNumber());
            mark = with(mark, episode.getEpisodeDate());
            mark = with(mark, episode.getEpisodeName());
            mark = with(mark, Float.floatToIntBits(episode.getEpisodeRating()));
            mark = with(mark, episode.getPictureUri());
        }
        else if (media instanceof Movie)
        {
            Movie film = (Movie) media;
            mark = with(mark, film.getMovieId());
            mark = with(mark, film.getName());
            mark = with(mark, film.getYear());
            mark = with(mark, Float.floatToIntBits(film.getRating()));
            mark = with(mark, film.isPinned() ? 1 : 0);
        }
        return mark;
    }

    private static long with(long mark, SharedMetadata.Facts facts)
    {
        if (facts == null)
        {
            return with(mark, -1);
        }
        mark = with(mark, facts.certificate);
        mark = with(mark, facts.year);
        mark = with(mark, facts.genres);
        mark = with(mark, facts.context);
        mark = with(mark, Double.doubleToLongBits(facts.rating));
        mark = with(mark, facts.votes);
        return with(mark, facts.technical);
    }

    /** Words, or a picture's address: by their own number. */
    static long with(long mark, Object fact)
    {
        return with(mark, fact == null ? -1 : fact.hashCode());
    }

    /** Every fact reaches every part of the mark, and the same facts in another order make another. */
    static long with(long mark, long fact)
    {
        long mixed = (mark + 0x9E3779B97F4A7C15L ^ fact) * 0xBF58476D1CE4E5B9L;
        return mixed ^ mixed >>> 32;
    }
}
