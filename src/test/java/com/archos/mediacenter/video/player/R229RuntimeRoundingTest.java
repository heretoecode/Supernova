package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.net.Uri;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** R229 (owner, 18 Dec): one episode read 46 min on the title line and 47 min on the Episodes card. */
@RunWith(RobolectricTestRunner.class)
public class R229RuntimeRoundingTest
{
    /** 46 min 40 s: the title line used to cut it to 46 while the card rounded it to 47. */
    private static final long LENGTH = 46 * 60_000L + 40_000L;

    @Test
    public void theTitleLineAndTheEpisodesCardSayTheSameLength()
    {
        String facts = TitleBlockLine.facts(0, LENGTH, Collections.emptyList());
        String card = PlayerPartsStrip.episodeLine(episode(LENGTH), false, 0);
        assertEquals("47 min", facts);
        assertTrue(card, card.endsWith("47 min"));
    }

    @Test
    public void longFilmsRoundTheSameWay()
    {
        assertEquals("2 h 51 min", TitleBlockLine.facts(0, 170 * 60_000L + 31_000L, null));
        assertEquals("2 h 50 min", TitleBlockLine.facts(0, 170 * 60_000L + 29_000L, null));
    }

    @Test
    public void anythingUnderAMinuteIsOneAndNothingIsNothing()
    {
        assertEquals(1, TitleBlockLine.minutes(20_000L));
        assertEquals(0, TitleBlockLine.minutes(0));
    }

    private static PlaybackEpisodes.Item episode(long length)
    {
        Episode episode = mock(Episode.class);
        when(episode.getId()).thenReturn(7L);
        when(episode.getEpisodeNumber()).thenReturn(2);
        when(episode.getEpisodeName()).thenReturn("The Long Crossing");
        when(episode.getFileUri()).thenReturn(Uri.parse("file:///made-up/e2.mkv"));
        when(episode.getDurationMs()).thenReturn((int) length);
        return new PlaybackEpisodes.Item(episode);
    }
}
