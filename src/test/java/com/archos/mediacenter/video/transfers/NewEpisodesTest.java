package com.archos.mediacenter.video.transfers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.transfers.NewEpisodes.Listed;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;
import java.util.Set;

/** "Bring new episodes to this device" (TRANSFERS.md, frame 07): which files are new, and which are left alone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public final class NewEpisodesTest
{
    private static final String SHARE = "smb://nas/series/Harbour Lights/";

    private static Listed file(int episode, String address)
    {
        return new Listed(episode, address, 1, episode, "");
    }

    private static FollowedSeries following(String... known)
    {
        FollowedSeries series = new FollowedSeries(500, "Harbour Lights", "");
        series.known.addAll(Set.of(known));
        return series;
    }

    @Test public void onlyEpisodesThatWereNotThereBeforeAreBrought()
    {
        Listed fourth = file(4, SHARE + "4.mkv");
        Listed fifth = file(5, SHARE + "5.mkv");
        assertEquals(List.of(fifth), NewEpisodes.wanted(following("1x4"), List.of(fourth, fifth)));
        assertEquals("nothing twice", List.of(), NewEpisodes.wanted(following("1x4", "1x5"), List.of(fourth, fifth)));
    }

    @Test public void twoFilesOfOneEpisodeAreOneCopy()
    {
        Listed first = file(5, SHARE + "5.1080p.mkv");
        Listed second = file(5, "webdav://seedbox/5.2160p.mkv");
        assertEquals(List.of(first), NewEpisodes.wanted(following(), List.of(first, second)));
    }

    @Test public void anEpisodeThisDeviceHasAlreadyIsNotFetchedAgain()
    {
        Listed there = file(5, SHARE + "5.mkv");
        assertTrue(NewEpisodes.wanted(following(), List.of(there, file(5, "/storage/drive/TV/5.mkv"))).isEmpty());
        assertTrue(NewEpisodes.wanted(following(), List.of(file(5, "file:///storage/drive/TV/5.mkv"), there)).isEmpty());
    }

    @Test public void aMediaServersFilesAreLeftAlone()
    {
        assertTrue(NewEpisodes.wanted(following(), List.of(file(5, "upnp://server/5"))).isEmpty());
    }

    @Test public void whatItKnowsIsKeptWithTheSeries() throws Exception
    {
        FollowedSeries series = following("1x4", "1x5");
        series.last = "S1 E5";
        series.lastAt = 77;
        FollowedSeries read = FollowedSeries.read(series.write());
        assertEquals(series.known, read.known);
        assertEquals("S1 E5", read.last);
        assertEquals(77, read.lastAt);
        assertEquals("Harbour Lights", read.name);
        assertEquals(500, read.online);
    }
}
