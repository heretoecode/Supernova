package com.archos.mediacenter.video.leanback.search;

import android.view.View;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.TopNavigation;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** P25 (owner, 27 Nov): Up from the top of Search's results goes to the top bar, never sideways to the keyboard. */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P25SearchUpTest {
    @Test
    public void upFromTheTopReachesTheTopBar() {
        var host = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class).setup().visible();
        try {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            TopNavigation navigation = new TopNavigation(host.get(), search, index -> {
            }, () -> true);
            navigation.selectTab(5);
            host.get().setContentView(navigation);
            assertTrue("Search can hand focus to the top bar", search.focusTopBar());
            View focused = navigation.findFocus();
            assertNotNull(focused);
            assertFalse("focus left Search's own views (keyboard, results)", isInside(search, focused));
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static boolean isInside(View parent, View child) {
        for (View node = child; node != null; node = node.getParent() instanceof View ? (View) node.getParent() : null)
            if (node == parent)
                return true;
        return false;
    }
}
