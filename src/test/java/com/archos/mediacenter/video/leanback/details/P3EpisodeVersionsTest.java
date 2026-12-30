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

    /** An unavailable copy says why and is greyed in the shared menu (not focusable, not playable). */
    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
    public void anUnavailableCopyIsGreyedSayingWhy() throws Exception
    {
        assertEquals("4K", PreviewEpisodeMenu.versionLabel("4K", null));
        String gone = PreviewEpisodeMenu.versionLabel("1080p · H.264\n6.1 GB · Old server", "connection removed");
        assertEquals("1080p · H.264\n6.1 GB · Old server · connection removed — unavailable", gone);
        var host = org.robolectric.Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class)
                       .setup()
                       .visible();
        try
        {
            android.app.Dialog menu = com.archos.mediacenter.video.leanback.PreviewDialog.menu(
                host.get(), null, "Play", new String[] {"4K · HDR10\n18.2 GB · Fixture server", gone},
                new String[] {"network", "integration"}, 0, n -> {
                });
            android.view.View decor = menu.getWindow().getDecorView();
            android.view.View greyed = decor.findViewWithTag(1);
            android.view.View playable = decor.findViewWithTag(0);
            assertTrue("the available copy can be chosen", playable.isFocusable());
            org.junit.Assert.assertFalse("the unavailable copy can't", greyed.isFocusable());
            decor.measure(android.view.View.MeasureSpec.makeMeasureSpec(960, android.view.View.MeasureSpec.AT_MOST),
                          android.view.View.MeasureSpec.makeMeasureSpec(540, android.view.View.MeasureSpec.AT_MOST));
            decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
            com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(decor, "p3-episode-versions");
            menu.dismiss();
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }
}
