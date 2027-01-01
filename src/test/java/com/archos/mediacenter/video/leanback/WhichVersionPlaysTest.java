package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Context;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/** #367, F8: Settings › Playback › Which version plays. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class WhichVersionPlaysTest
{
    private final Context context = RuntimeEnvironment.getApplication();

    @Before
    public void nothingChosenYet()
    {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
        context.getSharedPreferences(PlayWhichCopy.SHOWS, 0).edit().clear().commit();
    }

    private void choose(String which)
    {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString(PlayWhichCopy.WHICH, which).commit();
    }

    private static <T extends Video> T copy(Class<T> kind, long id, int width, int height)
    {
        T video = mock(kind);
        Uri file = Uri.parse("file:///storage/emulated/0/Movies/Made Up " + id + ".mkv");
        when(video.getId()).thenReturn(id);
        when(video.getFileUri()).thenReturn(file);
        when(video.getFilePath()).thenReturn(file.toString());
        when(video.getMeasuredWidth()).thenReturn(width);
        when(video.getMeasuredHeight()).thenReturn(height);
        when(video.getPreviewDynamicRange()).thenReturn("");
        return video;
    }

    private static Episode episode(long id, long show, int number, int width, int height)
    {
        Episode episode = copy(Episode.class, id, width, height);
        when(episode.getOnlineId()).thenReturn(show);
        when(episode.getSeasonNumber()).thenReturn(1);
        when(episode.getEpisodeNumber()).thenReturn(number);
        return episode;
    }

    @Test
    public void itAsksUntilToldOtherwise()
    {
        List<Movie> copies = List.of(copy(Movie.class, 1, 1920, 1080), copy(Movie.class, 2, 3840, 2160));
        assertNull(PlayWhichCopy.settled(context, copies));
    }

    @Test
    public void theBestPlaysWhateverWasOncePicked()
    {
        Movie small = copy(Movie.class, 1, 1280, 720);
        Movie large = copy(Movie.class, 2, 3840, 2160);
        PreviewVariants.remember(context, small);
        assertSame(small, PreviewVariants.choose(context, List.of(small, large)));
        choose(PlayWhichCopy.BEST);
        assertSame(large, PlayWhichCopy.settled(context, List.of(small, large)));
        assertSame("its page shows the one that plays", large,
                   PreviewVariants.choose(context, List.of(small, large)));
    }

    @Test
    public void aShowKeepsTheKindChosenForOneEpisode()
    {
        choose(PlayWhichCopy.PER_SHOW);
        Episode small = episode(1, 40, 1, 1280, 720);
        Episode large = episode(2, 40, 1, 3840, 2160);
        assertNull("the first time it asks", PlayWhichCopy.settled(context, List.of(small, large)));
        PlayWhichCopy.picked(context, small);
        Episode nextSmall = episode(3, 40, 2, 1280, 720);
        Episode nextLarge = episode(4, 40, 2, 3840, 2160);
        assertSame(nextSmall, PlayWhichCopy.settled(context, List.of(nextLarge, nextSmall)));
        assertSame(nextSmall, PreviewVariants.choose(context, List.of(nextLarge, nextSmall)));
        assertNull("another show still asks",
                   PlayWhichCopy.settled(context, List.of(episode(5, 41, 1, 1280, 720),
                                                          episode(6, 41, 1, 3840, 2160))));
        Episode onlyLarge = episode(7, 40, 3, 3840, 2160);
        Episode middling = episode(8, 40, 3, 1920, 1080);
        assertSame("without that kind, the best", onlyLarge,
                   PlayWhichCopy.settled(context, List.of(middling, onlyLarge)));
        assertNull("a film is asked about each time",
                   PlayWhichCopy.settled(context, List.of(copy(Movie.class, 9, 1280, 720),
                                                          copy(Movie.class, 10, 3840, 2160))));
    }
}
