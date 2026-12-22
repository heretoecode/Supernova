package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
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
 * R183 (owner, 14 Dec, measured at 1080p): Home's hero was 1816 x 819 from y 124 and Details' 1816 x 843 from y 112.
 * RULES §14d: one size, 1816 x 820 at y 112, on both.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R183OneHeroTest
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
    public void homesHeroIs1816By820At112() throws Exception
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
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(Review0158Fixture.snapshot());
            Review0158Fixture.settle(nav);
            Review0158Fixture.settle(nav);
            View hero = find(nav, PreviewFeaturedCard.class);
            assertNotNull("Home's hero", hero);
            assertHero("Home", hero);
            PreviewPagesTest.capture(nav, "r183-home-hero");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void detailsHeroIs1816By820At112() throws Exception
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
            page.bind(new Movie(7, "/fixture/7", "Hero Film", 7, "Synopsis", 2024, 7, "12", null, 100000, 0, 0, 0,
                                false, false, false, false, 1, 0, 1920, 1080, "", "", null, null, 0, 1, 0, 0));
            Review0158Fixture.settle(nav);
            View card = ReflectionHelpers.getField(page, "detailsCard");
            assertHero("Details", card);
            PreviewPagesTest.capture(nav, "r183-details-hero");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static void assertHero(String page, View card)
    {
        int[] at = new int[2];
        card.getLocationInWindow(at);
        assertEquals(page + " hero width", 1816, card.getWidth());
        assertEquals(page + " hero height", 820, card.getHeight());
        assertEquals(page + " hero left", 52, at[0]);
        assertEquals(page + " hero top", 112, at[1]);
    }

    private static View find(View view, Class<?> type)
    {
        if (type.isInstance(view))
            return view;
        if (view instanceof ViewGroup)
        {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                View found = find(group.getChildAt(i), type);
                if (found != null)
                    return found;
            }
        }
        return null;
    }
}
