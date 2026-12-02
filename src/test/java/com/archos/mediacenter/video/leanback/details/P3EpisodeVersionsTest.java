package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P3 (owner, 27 Nov): episodes get the films' version choice. An episode card with two available copies offers both
 * (best first, the bound one included); with one copy OK plays it at once.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P3EpisodeVersionsTest
{
    private static Episode copy(long id, int width, int height, String path)
    {
        return new Episode(id, 900, 2, 10, "Episode 10", 1642377600000L, 0, "", "Synopsis", "Fixture Show", path,
                           null, null, 0, 0, 0, 0, false, false, false, false, 1, 0, width, height, null, null, null,
                           null, 0, 1, 2000);
    }

    @Test
    public void twoCopiesAreBothOffered()
    {
        Episode hd = copy(1, 1920, 1080, "/fixture/one/S02E10.mkv");
        Episode uhd = copy(2, 3840, 2160, "/fixture/two/S02E10.mkv");
        List<Episode> versions = PreviewEpisodeMenu.versions(hd, Arrays.asList(hd, uhd));
        assertEquals(2, versions.size());
        assertTrue(versions.stream().anyMatch(v -> v.getId() == 1));
        assertTrue(versions.stream().anyMatch(v -> v.getId() == 2));
    }

    @Test
    public void oneCopyPlaysAtOnce()
    {
        Episode only = copy(3, 1920, 1080, "/fixture/one/S02E11.mkv");
        assertEquals(1, PreviewEpisodeMenu.versions(only, Collections.singletonList(only)).size());
        assertEquals("the bound episode is never lost", 1, PreviewEpisodeMenu.versions(only, null).size());
    }

    @Test
    public void duplicatesOfOneCopyCountOnce()
    {
        Episode hd = copy(4, 1920, 1080, "/fixture/one/S02E12.mkv");
        assertEquals(1, PreviewEpisodeMenu.versions(hd, Arrays.asList(hd, hd)).size());
    }
}
