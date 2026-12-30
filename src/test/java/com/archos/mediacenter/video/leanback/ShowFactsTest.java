package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ScrollView;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/** A show's tabs on its page: its files summed up (#318), and seasons that stay put under the remote (#319). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class ShowFactsTest
{
    @Before
    public void setUp()
    {
        PreviewAsyncFixtures.offlineTransport();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    private ActivityController<TopNavigationTest.Host> host;
    private PreviewMoviePage page;
    private TopNavigation shell;

    private void show(int seasons)
    {
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
        });
        shell = new TopNavigation(host.get(), page, i -> {
        }, page::atTop);
        host.get().setContentView(shell);
        page.bindShow(new Tvshow(7, "Harbour Lights", null, seasons, 10 * seasons, 0, "/fixture/tv"), () -> {
        });
        List<PreviewLibraryLoader.Entry> files = new ArrayList<>();
        for (int i = 0; i < 10 * seasons; i++)
        {
            int season = 1 + i / 10;
            Episode episode = new Episode(i + 1, i + 1, season, 1 + i % 10, "Episode", 0, 0, "", "", "Harbour Lights",
                                          "/storage/1A2B-3C4D/TV Shows/Harbour Lights/Season " + season + "/" + i
                                              + ".mkv",
                                          null, null, 0, 0, 0, 0, false, false, false, false, 0, 0, 1920, 1080, null,
                                          null, null, null, 0, 1, 493_000_000);
            PreviewLibraryLoader.Entry file = new PreviewLibraryLoader.Entry(episode, 0, 7, "");
            file.codec = i < 1 ? "AV1" : i < 6 ? "H.264" : "HEVC/H.265";
            EntryFacts.looked(file, "", "23.976|en|" + (i % 2 == 0 ? "en" : "en,fr"));
            files.add(file);
        }
        page.setFiles(files, PreviewSeriesJourney.inSeason(files));
        layout(shell);
    }

    private void press(int key)
    {
        shell.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        layout(shell);
    }

    @Test
    public void aShowSaysWhatItsEpisodesFilesAre() throws Exception
    {
        show(2);
        page.findViewWithTag("section:Details").requestFocus();
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        View panel = page.findViewWithTag("semantic:details.panel.technical.information");
        for (String fact : new String[] {"1080p", "1080p HEVC · 14 episodes, and 2 more", "SDR", "23.976 fps",
                                         "English", "English, French", "Average 493 MB · total 9.9 GB", "Files",
                                         "20 episodes", "USB drive · Harbour Lights"})
        {
            assertNotNull(fact, PreviewPagesTest.findText(panel, fact));
        }
        PreviewPagesTest.capture(shell, "show-technical-facts");
        host.pause().stop().destroy();
    }

    /** #319: two seasons on screen, and Down from one to the other moves nothing but the remote. */
    @Test
    public void downToASeasonAlreadyOnScreenLeavesThePageWhereItIs() throws Exception
    {
        show(3);
        View tab = page.findViewWithTag("section:Episodes");
        tab.requestFocus();
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        ScrollView reading = page.findViewWithTag("details.reading.overflow");
        int before = reading.getScrollY();
        int pageBefore = page.getScrollY();
        View first = page.findFocus();
        assertNotSame(tab, first);
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        View second = page.findFocus();
        assertNotSame(first, second);
        assertEquals("the list stays", before, reading.getScrollY());
        assertEquals("the page stays", pageBefore, page.getScrollY());
        PreviewPagesTest.capture(shell, "episodes-second-season");
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue("the third season is below the screen, so a whole row goes", reading.getScrollY() > before + 100);
        press(KeyEvent.KEYCODE_DPAD_UP);
        press(KeyEvent.KEYCODE_DPAD_UP);
        assertEquals("and back at the top", before, reading.getScrollY());
        host.pause().stop().destroy();
    }

    /** The TV's own size, 1920 by 1080. */
    private static void layout(View shell)
    {
        for (int i = 0; i < 3; i++)
        {
            shell.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                          View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            shell.layout(0, 0, 1920, 1080);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }
}
