package com.archos.mediacenter.video.leanback;

import android.view.View;
import android.widget.FrameLayout;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/**
 * P31 (owner, 27 Nov: "the first tab should always be the first focus item on that page"): Down from the top bar into
 * Files lands on the open tab (This Device), never straight on Internal storage.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P31FilesEntryTest {
    @Before
    public void offline() {
        Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreviewAsyncFixtures.offlineTransport();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("try_new_ui", true)
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
    }

    @After
    public void drain() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void downFromTheTopBarLandsOnTheOpenTab() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            FrameLayout holder = new FrameLayout(host.get());
            PreviewPages pages = new PreviewPages(host.get(), (card, item) -> {
            });
            holder.addView(pages, new FrameLayout.LayoutParams(-1, -1));
            TopNavigation navigation = new TopNavigation(host.get(), holder, index -> {
            }, pages::atTop);
            host.get().setContentView(navigation);
            pages.setTab(3);
            PreviewPagesTest.layout(navigation);
            FilesPage files = ReflectionHelpers.getField(pages, "filesPage");
            assertNotNull("Files is open", files);
            assertTrue("entering Files focuses something", pages.focusFromNavigation());
            PreviewPagesTest.layout(navigation);
            View focused = navigation.findFocus();
            PageTabs tabs = ReflectionHelpers.getField(files, "tabs");
            assertSame("the open tab has focus, not the content", tabs.tab(tabs.openTab()), focused);
        } finally {
            host.pause().stop().destroy();
        }
    }
}
