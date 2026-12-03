package com.archos.mediacenter.video.leanback;

import android.view.View;
import android.widget.FrameLayout;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.CustomApplication;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/**
 * P12 and P30 (owner, 27 Nov): the library toolbar's buttons were the old big boxes and its line sat far below them.
 * Every toolbar button is the one small box (RULES §3) and the line sits about 12 px under the buttons at 1080p.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P12ToolbarTest {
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
    public void toolbarButtonsAreSmallBoxesWithTheLineClose() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            FrameLayout holder = new FrameLayout(host.get());
            PreviewPages movies = new PreviewPages(host.get(), (card, item) -> {
            });
            holder.addView(movies, new FrameLayout.LayoutParams(-1, -1));
            TopNavigation navigation = new TopNavigation(host.get(), holder, index -> {
            }, movies::atTop);
            host.get().setContentView(navigation);
            movies.setTab(1);
            PreviewPagesTest.layout(navigation);
            int box = Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP
                                 * navigation.getResources().getDisplayMetrics().density);
            View first = navigation.findViewWithTag("control:0");
            assertNotNull("the toolbar is there", first);
            int[] buttonAt = new int[2];
            int lowest = 0;
            for (String tag : new String[] {"control:0", "control:1", "control:2", "control:3", "control:customise"}) {
                View button = navigation.findViewWithTag(tag);
                assertNotNull(tag, button);
                assertEquals(tag + " is the small box", box, button.getHeight());
                button.getLocationInWindow(buttonAt);
                lowest = Math.max(lowest, buttonAt[1] + button.getHeight());
            }
            View line = navigation.findViewWithTag("library.toolbar.divider");
            int[] lineAt = new int[2];
            line.getLocationInWindow(lineAt);
            int gap = Math.round(12f * navigation.getResources().getDisplayMetrics().widthPixels / 1920f);
            int measured = lineAt[1] - lowest;
            assertTrue("the line sits about 12 px under the buttons (" + measured + " px)",
                       measured >= gap - 2 && measured <= gap + 4);
            PreviewPagesTest.capture(navigation, "p12-library-toolbar");
        } finally {
            host.pause().stop().destroy();
        }
    }
}
