package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.settings.VideoSettingsFragment;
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
 * R208 (owner, 17 Dec; Files 23:14:30, measured at 1080p): the open tab's underline sat 26 px under its word. It now
 * sits about 12 px under the letters (the word's baseline), one shared value; the line under the tab row stays put.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R208UnderlineGapTest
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
    public void theSharedPlaceIs12PxUnderTheLetters()
    {
        android.content.Context c = RuntimeEnvironment.getApplication();
        assertEquals("52 px below the box's top at 1080p", 52, PageTabs.underlineTop(c));
        assertEquals("inside the 66 px box", 66, PageTabs.boxHeight(c));
    }

    @Test
    public void filesUnderlineSits12PxUnderItsWord() throws Exception
    {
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
            nav.selectTab(3);
            pages.setTab(3);
            Review0158Fixture.settle(nav);
            ViewGroup tab = (ViewGroup) nav.findViewWithTag("semantic:tabs.0");
            assertNotNull("Files' tabs", tab);
            ViewGroup box = (ViewGroup) tab.getChildAt(0);
            TextView word = (TextView) box.getChildAt(0);
            View underline = tab.getChildAt(1);
            int baseline = top(nav, word) + word.getBaseline();
            int lineTop = top(nav, underline);
            assertEquals("Files: underline 12 px under the letters (was 26)", 12, lineTop - baseline, 3);
            int rowLine = top(nav, nav.findViewWithTag("tabs.row-line"));
            assertEquals("the row's line stays 12 px under the boxes", 12,
                         rowLine - (top(nav, box) + box.getHeight()), 1);
            PreviewPagesTest.capture(nav, "r208-files-underline");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void settingsUnderlineSits12PxUnderItsWord() throws Exception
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
            TextView tab = nav.findViewWithTag("settings.tab.0");
            assertNotNull("Settings' tabs", tab);
            int baseline = top(nav, tab) + tab.getBaseline();
            int lineTop = top(nav, tab) + PageTabs.underlineTop(tab.getContext());
            assertEquals("Settings: underline 12 px under the letters", 12, lineTop - baseline, 3);
            PreviewPagesTest.capture(nav, "r208-settings-underline");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static int top(View root, View view)
    {
        assertNotNull(view);
        int[] at = new int[2];
        int[] base = new int[2];
        view.getLocationInWindow(at);
        root.getLocationInWindow(base);
        return at[1] - base[1];
    }
}
