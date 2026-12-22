package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import androidx.recyclerview.widget.RecyclerView;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.squareup.picasso.Picasso;
import java.util.Locale;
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
 * R170 (owner, 14 Dec, video): scrolling Home down brought in the band behind the top bar, and scrolling back up left
 * it over the hero's top edge. The band follows the scroll and is fully gone (opacity 0) at the top.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R170BandGoneAtTopTest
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
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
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
    public void theTopOfThePageIsAlwaysZero()
    {
        assertEquals(0, PreviewPages.scrollOffset(false, 37));
        assertEquals(1, PreviewPages.scrollOffset(true, 0));
        assertEquals(240, PreviewPages.scrollOffset(true, 240));
    }

    @Test
    public void scrollDownThenUpLeavesNoBand() throws Exception
    {
        androidx.preference.PreferenceManager
            .getDefaultSharedPreferences(org.robolectric.RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewPages pages = new PreviewPages(host.get(), (holder, item) -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setScrollOffsetListener(nav::setScrollOffset);
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(Review0158Fixture.snapshot());
            Review0158Fixture.settle(nav);
            RecyclerView list = ReflectionHelpers.getField(pages, "list");
            list.scrollBy(0, 600);
            Review0158Fixture.settle(nav);
            assertTrue("scrolled down, the band is there", nav.fadeAlpha() > 0);
            list.scrollBy(0, -10_000);
            Review0158Fixture.settle(nav);
            assertEquals("back at the top, no band at all", 0, nav.fadeAlpha());
            PreviewPagesTest.capture(nav, "r170-home-top-no-band");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }
}
