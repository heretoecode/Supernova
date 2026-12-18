package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediacenter.video.leanback.settings.VideoSettingsFragment;
import com.squareup.picasso.Picasso;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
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
import org.robolectric.annotation.SQLiteMode;
import org.robolectric.util.ReflectionHelpers;
import org.slf4j.LoggerFactory;

/**
 * R200 (owner, 17 Dec, measured on a Hold-Home screenshot of 0.159.1): the page was #111215 with speckle, not black.
 * The speckle bitmap was opaque with the old base baked into every pixel, and R176's test only read constants. This
 * test reads the rendered pixels: on Home, Details, a library page, Files and Settings the most common colour is pure
 * black, and grains are still there (RULES §1).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R200BlackPixelsTest
{
    @Before
    public void setup()
    {
        Application app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PreviewAsyncFixtures.offlineTransport();
        ReflectionHelpers.setStaticField(ViewModelProvider.AndroidViewModelFactory.class, "_instance", null);
        ReflectionHelpers.setStaticField(CustomApplication.class, "systemLocale", Locale.getDefault());
        ReflectionHelpers.setStaticField(CustomApplication.class, "mContext", app);
        ReflectionHelpers.setStaticField(CustomApplication.class, "log",
                                         LoggerFactory.getLogger(CustomApplication.class));
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().putBoolean("try_new_ui", true).commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException absent)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void theBackgroundItselfIsBlackBetweenItsGrains()
    {
        int[] pixels = PreviewUtilityBackground.speckle(400, 300);
        int black = 0;
        int grains = 0;
        for (int pixel : pixels)
        {
            if ((pixel & 0xFFFFFF) == 0)
                black++;
            else if (Color.red(pixel) == Color.green(pixel) && Color.green(pixel) == Color.blue(pixel))
                grains++;
        }
        assertEquals("every pixel is black or a neutral grain", pixels.length, black + grains);
        assertTrue("about 2% grains: " + grains, grains > pixels.length / 100 && grains < pixels.length / 25);
    }

    @Test
    public void homeIsBlack() throws Exception
    {
        View home = pages(0);
        PreviewPagesTest.capture(home, "r200-home-black");
        assertBlack("Home", home);
    }

    @Test
    public void aLibraryPageIsBlack() throws Exception
    {
        View movies = pages(1);
        PreviewPagesTest.capture(movies, "r200-library-black");
        assertBlack("Movies", movies);
    }

    @Test
    public void filesIsBlack() throws Exception
    {
        View files = pages(3);
        PreviewPagesTest.capture(files, "r200-files-black");
        assertBlack("Files", files);
    }

    @Test
    public void detailsIsBlack() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            nav.selectTab(1);
            host.get().setContentView(nav);
            page.bind(new Movie(7, "/fixture/7", "Example Film", 7, "Synopsis", 2024, 7, "12", null, 100000, 0, 0,
                                0, false, false, false, false, 1, 0, 1920, 1080, "", "", null, null, 0, 1, 0, 0));
            Review0158Fixture.settle(nav);
            PreviewPagesTest.capture(nav, "r200-details-black");
            assertBlack("Details", nav);
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void settingsIsBlack() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            FrameLayout full = new FrameLayout(host.get());
            full.setId(com.archos.mediacenter.video.R.id.settingsFragment);
            TopNavigation nav = new TopNavigation(host.get(), full, index -> {
            }, () -> false);
            nav.selectTab(4);
            host.get().setContentView(nav);
            host.get()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(com.archos.mediacenter.video.R.id.settingsFragment, new VideoSettingsFragment.PrefsFragment())
                .commitNow();
            Review0158Fixture.settle(nav);
            PreviewPagesTest.capture(nav, "r200-settings-black");
            assertBlack("Settings", nav);
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private ActivityController<TopNavigationTest.Host> open;

    private View pages(int tab) throws Exception
    {
        open = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        PreviewPages pages = new PreviewPages(open.get(), (holder, item) -> {
        });
        TopNavigation nav = new TopNavigation(open.get(), pages, pages::setTab, pages::atTop);
        open.get().setContentView(nav);
        pages.setDiscovery(new PreviewDiscovery());
        pages.setSnapshot(Review0158Fixture.snapshot());
        Review0158Fixture.settle(nav);
        if (tab != 0)
        {
            nav.selectTab(tab);
            pages.setTab(tab);
        }
        Review0158Fixture.settle(nav);
        return nav;
    }

    @After
    public void closeOpen()
    {
        if (open != null)
            open.pause().stop().destroy();
        open = null;
    }

    /**
     * The page's own background, in the side margins (no card, hero or poster reaches the screen edge; the fixture's
     * heroes have no artwork, so their grey stand-in would fill the middle): its commonest colour is #000000 and its
     * neutral grains are still there.
     */
    static void assertBlack(String page, View root) throws Exception
    {
        Bitmap image = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(image));
        Map<Integer, Integer> counts = new HashMap<>();
        int grains = 0;
        int strip = 20;
        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                if (x == strip)
                    x = image.getWidth() - strip;
                int pixel = image.getPixel(x, y) & 0xFFFFFF;
                counts.merge(pixel, 1, Integer::sum);
                int r = pixel >> 16 & 0xFF;
                int g = pixel >> 8 & 0xFF;
                int b = pixel & 0xFF;
                if (r == g && g == b && r >= 12 && r <= 120)
                    grains++;
            }
        }
        int commonest = 0;
        int most = -1;
        for (Map.Entry<Integer, Integer> entry : counts.entrySet())
        {
            if (entry.getValue() > most)
            {
                most = entry.getValue();
                commonest = entry.getKey();
            }
        }
        assertEquals(page + ": the background is pure black (was #111215)", "000000",
                     String.format("%06X", commonest));
        assertTrue(page + ": the speckle is still there (" + grains + " grains)", grains > 10);
    }
}
