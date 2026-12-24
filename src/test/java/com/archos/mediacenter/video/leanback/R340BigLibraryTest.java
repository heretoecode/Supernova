package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/** R340: Home's hero knows what has been begun without holding every title against every other. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public final class R340BigLibraryTest
{
    /** The rule as it was written until 0.161: title by title. */
    private static boolean asItWas(Snapshot library, Entry title)
    {
        for (List<Entry> some : List.of(library.watched, library.continuingMovies, library.continuingShows))
        {
            for (Entry one : some)
            {
                if (one.key().equals(title.key()))
                {
                    return true;
                }
            }
        }
        for (Entry episode : library.episodes)
        {
            Video video = (Video) episode.media;
            if (title.media instanceof Tvshow && episode.show == title.show
                && (PreviewLibraryLoader.watched(video) || video.getResumeMs() > 0))
            {
                return true;
            }
        }
        return false;
    }

    @Test
    public void begunTitlesAreTheSameAsBefore()
    {
        Snapshot library = BigLibrary.of(200, 40, 12);
        BegunTitles begun = new BegunTitles(library);
        int left = 0;
        for (List<Entry> titles : List.of(library.movies, library.shows))
        {
            for (Entry title : titles)
            {
                assertEquals(title.key(), asItWas(library, title), begun.has(title));
                left += begun.has(title) ? 0 : 1;
            }
        }
        assertTrue("some are begun and some not: " + left, left > 0 && left < 240);
    }

    @Test
    public void tenThousandTitlesAreLookedAtOnce()
    {
        Snapshot library = BigLibrary.of(BigLibrary.FILMS, BigLibrary.SHOWS, BigLibrary.EPISODES);
        double each = BigLibrary.timed("the hero's begun titles, " + library.technical.size() + " files", () -> {
            BegunTitles begun = new BegunTitles(library);
            library.movies.forEach(begun::has);
            library.shows.forEach(begun::has);
        });
        assertTrue(each + " ms", each < 1_000);
    }

    /** R433: a logo asks for its episode's show; it walked through every episode of the library each time. */
    @Test
    public void anEpisodeKnowsItsShowAtOnce()
    {
        Snapshot library = BigLibrary.of(10, BigLibrary.SHOWS, BigLibrary.EPISODES);
        Entry last = library.episodes.get(library.episodes.size() - 1);
        assertEquals(last.onlineId, library.showOf(((Video) last.media).getId()));
        assertEquals("a film is no episode", 0, library.showOf(5));
        double each = BigLibrary.timed("the show of a hundred episodes", () -> {
            for (int turn = 0; turn < 100; turn++)
            {
                library.showOf(((Video) last.media).getId());
            }
        });
        assertTrue(each + " ms", each < 50);
    }
}
