package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertSame;

import android.app.Application;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;

/** Media Transfers: of two copies alike the one on this device plays; a better one elsewhere still wins. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class LocalCopyFirstTest
{
    private static Movie film(long id, String path, int width, int height)
    {
        return new Movie(id, path, "The Salt Road", 1, "", 2026, 7f, "", null, 7_200_000, 0, 0, 0, false, false,
                         false, false, 42, 0, width, height, "", "", null, null, 0, 1, 14_800_000_000L, 0);
    }

    @Test
    public void ofTwoCopiesAlikeTheOneOnThisDevicePlays()
    {
        Video there = film(1, "smb://nas/films/Salt.mkv", 1920, 1080);
        Video here = film(2, "/storage/drive/Movies/Salt.mkv", 1920, 1080);
        assertSame(here, Collections.min(Arrays.asList(there, here), PreviewVariants.BEST_FIRST));
    }

    @Test
    public void aBetterCopyOnTheNetworkStillWins()
    {
        Video there = film(1, "smb://nas/films/Salt.2160p.mkv", 3840, 2160);
        Video here = film(2, "/storage/drive/Movies/Salt.mkv", 1920, 1080);
        assertSame(there, Collections.min(Arrays.asList(here, there), PreviewVariants.BEST_FIRST));
    }
}
