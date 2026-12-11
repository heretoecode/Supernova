package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R45 + R51 (owner, 11 Dec): Preparing playback appeared with a stand-in title, swapped in the logo (asked for under
 * two ids), the badge pushed the lines down and the backdrop popped in; the player's block read only "55 min".
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28)
public class R45PreparingRevealTest
{
    @Test
    public void nothingShowsUntilEveryPartIsReadyThenAllAtOnce()
    {
        List<String> shown = new ArrayList<>();
        PreparingReveal reveal = new PreparingReveal(1_000, (why, missing, waited) -> shown.add(why + "|" + missing),
                                                     "logo", "backdrop", "age");
        reveal.start(1_000);
        reveal.ready("logo", 1_040);
        reveal.ready("age", 1_060);
        assertTrue("still hidden while the backdrop loads", shown.isEmpty());
        assertTrue(reveal.mayDraw("backdrop"));
        reveal.ready("backdrop", 1_120);
        assertEquals(List.of("all_ready|"), shown);
        reveal.timeout(1_300);
        reveal.ready("logo", 1_400);
        assertEquals("each element drawn once: the screen shows once", 1, reveal.shows());
    }

    @Test
    public void afterAbout300MsItShowsWhatItHasAndALatePartIsNeverDrawnOverIt()
    {
        List<String> shown = new ArrayList<>();
        PreparingReveal reveal = new PreparingReveal(0, (why, missing, waited) -> shown.add(why + "|" + missing),
                                                     "logo", "backdrop");
        reveal.ready("logo", 50);
        assertEquals(300, PreparingReveal.LONGEST_WAIT_MS);
        reveal.timeout(PreparingReveal.LONGEST_WAIT_MS);
        assertEquals(List.of("waited|backdrop"), shown);
        assertFalse("a late backdrop is not popped in", reveal.mayDraw("backdrop"));
        assertTrue(reveal.mayDraw("logo"));
        reveal.ready("backdrop", 900);
        assertEquals(1, reveal.shows());
    }

    @Test
    public void nothingToWaitForShowsAtOnce()
    {
        int[] shows = {0};
        PreparingReveal reveal = new PreparingReveal(0, (why, missing, waited) -> shows[0]++, null, null);
        reveal.start(0);
        assertEquals(1, shows[0]);
    }

    @Test
    public void oneIdForTheLogoTheShowsCatalogueNumber()
    {
        VideoDbInfo episode = new VideoDbInfo();
        episode.isShow = true;
        episode.scraperShowId = "94605";
        episode.scraperMovieId = "77";
        episode.id = 4321;
        assertEquals("tv/94605", PreviewPlaybackLoading.catalogueKey(episode));
        VideoDbInfo film = new VideoDbInfo();
        film.scraperMovieId = "603";
        assertEquals("movie/603", PreviewPlaybackLoading.catalogueKey(film));
        VideoDbInfo unknown = new VideoDbInfo();
        unknown.isShow = true;
        unknown.scraperShowId = "0";
        assertNull("never the file's library number", PreviewPlaybackLoading.catalogueKey(unknown));
    }

    @Test
    public void thePlayerDrawsTheSameFactsLineAsPreparingPlayback()
    {
        TitleBlockLine.remember(812, "2025 · 55 min · Drama · Mystery · Crime");
        assertEquals("2025 · 55 min · Drama · Mystery · Crime", TitleBlockLine.remembered(812));
        assertEquals("", TitleBlockLine.remembered(813));
    }

    @Test
    public void theFallBackWaitsForThePictureAndCrossFades()
    {
        assertTrue("let go only once the picture is surely on screen", PreviewPlaybackLoading.FALLBACK_POSITION_MS
                                                                       >= 700);
        assertTrue("a cross-fade, not a cut", PreviewPlaybackLoading.CROSS_FADE_MS >= 200);
    }
}
