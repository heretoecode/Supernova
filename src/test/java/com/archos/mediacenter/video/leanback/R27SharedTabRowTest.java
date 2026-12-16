package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * R27 (owner, 10 Dec 2026): Files and Settings drew their tab rows differently (Files: 66 px box, centre about
 * 186 px; Settings: words a third smaller, centre about 200 px, no line). One shared row: Files' words, the 52 px box
 * with 20 px corners, its centre about 130 px down at 1080p, the line under the row. Both pages are measured under
 * the real top bar.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R27SharedTabRowTest
{
    /** What one tab row measures: word size, box height, box centre and the line under the row (px at 1080p). */
    private static final class Row
    {
        float words;
        int box;
        int centre;
        int lineBelow;
        int left;
        int contentLeft;
        int contentRight;
        int icon;
        int iconGap;

        @Override
        public String toString()
        {
            return "words " + words + " px, box " + box + " px, centre " + centre + " px, line " + lineBelow
                + " px below";
        }
    }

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

    @Test
    public void filesAndSettingsTabRowsMeasureTheSame() throws Exception
    {
        Row files = files();
        Row settings = settings();
        String both = "Files: " + files + "; Settings: " + settings;
        assertEquals("Same words: " + both, files.words, settings.words, 0.5f);
        // R127 (RULES §4): words 28 px and icons 26 px at 1080p, identical on both.
        assertEquals("Words 28 px: " + both, 28f, files.words, 0.5f);
        assertEquals("Icons 26 px on Files: " + both, 26, files.icon);
        assertEquals("Icons 26 px on Settings: " + both, 26, settings.icon);
        assertEquals("12 px from icon to word: " + both, 12, files.iconGap);
        assertEquals("12 px from icon to word: " + both, 12, settings.iconGap);
        // R178 (owner, 14 Dec): the one small box is 66 px; its top stays where the 52 px box's was.
        assertEquals("The 66 px box on Files: " + both, 66, files.box);
        assertEquals("The 66 px box on Settings: " + both, 66, settings.box);
        assertEquals("Same place: " + both, files.centre, settings.centre, 4);
        assertEquals("Box top about 116 px down (R127): " + both, 149, files.centre, 14);
        // R179: the line exactly 12 px under the boxes on both (Files had 7, Settings 4-5).
        assertEquals("12 px from Files' boxes to the line: " + both, 12, files.lineBelow, 1);
        assertEquals("12 px from Settings' boxes to the line: " + both, 12, settings.lineBelow, 1);
        // R181 + R185: the first box, and Settings' rows, on the top bar's left edge (52 px at 1080p).
        assertEquals("Files' first box on the margin: " + both, 52, files.left);
        assertEquals("Settings' first box on the margin: " + both, 52, settings.left);
        assertEquals("Settings' rows span the margins: " + both, 52, settings.contentLeft);
        assertEquals("Settings' rows span the margins: " + both, 1920 - 52, settings.contentRight);
    }

    private Row files() throws Exception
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
            View tab = nav.findViewWithTag("semantic:tabs.0");
            assertNotNull("Files' tabs", tab);
            ViewGroup box = (ViewGroup)((ViewGroup)tab).getChildAt(0);
            tab.requestFocus();
            Review0158Fixture.settle(nav);
            Drawable face = box.getBackground();
            assertTrue("Files' focus box", face instanceof GradientDrawable);
            assertEquals("20 px corners", 20f, ((GradientDrawable)face).getCornerRadius(), 0.5f);
            Row row = new Row();
            TextView word = (TextView)box.getChildAt(0);
            row.words = word.getTextSize();
            row.icon = word.getCompoundDrawables()[0].getBounds().width();
            row.iconGap = word.getCompoundDrawablePadding();
            row.box = box.getHeight();
            row.centre = top(nav, box) + box.getHeight() / 2;
            row.lineBelow = top(nav, nav.findViewWithTag("tabs.row-line")) - (top(nav, box) + box.getHeight());
            row.left = left(nav, box);
            PreviewPagesTest.capture(nav, "r127-files-tabs");
            return row;
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private Row settings() throws Exception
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
            tab.requestFocus();
            Review0158Fixture.settle(nav);
            assertTrue("Settings' focus box is the shared face", tab.getBackground() instanceof PageTabs.Face);
            Row row = new Row();
            row.words = tab.getTextSize();
            row.icon = tab.getCompoundDrawables()[0].getBounds().width();
            row.iconGap = tab.getCompoundDrawablePadding();
            row.box = PageTabs.boxHeight(tab.getContext());
            assertEquals("The tab holds the box and its underline",
                         row.box + PageTabs.underlineHeight(tab.getContext()), tab.getHeight());
            row.centre = top(nav, tab) + row.box / 2;
            row.lineBelow = top(nav, nav.findViewWithTag("tabs.row-line")) - (top(nav, tab) + row.box);
            row.left = left(nav, tab);
            View content = nav.findViewWithTag("settings.content");
            row.contentLeft = left(nav, content);
            row.contentRight = left(nav, content) + content.getWidth();
            PreviewPagesTest.capture(nav, "r127-settings-tabs");
            return row;
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static int left(View root, View view)
    {
        assertNotNull(view);
        int[] at = new int[2];
        int[] base = new int[2];
        view.getLocationInWindow(at);
        root.getLocationInWindow(base);
        return at[0] - base[0];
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
