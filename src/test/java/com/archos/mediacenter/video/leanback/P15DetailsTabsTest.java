package com.archos.mediacenter.video.leanback;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.TextView;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediascraper.ScraperTrailer;
import com.squareup.picasso.Picasso;
import java.util.Collections;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/**
 * P15–P17 (owner, 27 Nov): the Details tab's icon sat far from its word; tabs were big boxes; the focused tab sat on
 * the separator line. Every tab is the small box (RULES §3), no wider than its icon and word, with about 12 px clear
 * above the line.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P15DetailsTabsTest {
    @Before
    public void offline() {
        PreviewAsyncFixtures.offlineTransport();
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void tabsAreSmallBoxesSizedToTheirWordsAndClearOfTheLine() throws Exception {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(shell);
            page.bind(new Movie(1, "/fixture/film", "Tab Film", 0, "Synopsis", 2026, 7, "", null, 100000, 0, 0, 0,
                                false, false, false, false, 1, 1, 1920, 1080, "AAC", null, null, null, 0, 1, 1000,
                                0));
            page.setTags(null, Collections.singletonList(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER,
                                                                            "Trailer", "abcdefghijk", "YouTube",
                                                                            "")),
                         Collections.emptyList());
            PreviewPagesTest.layout(shell);
            float density = shell.getResources().getDisplayMetrics().density;
            int box = Math.round(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP) * density);
            int gap = Math.round(12f * shell.getResources().getDisplayMetrics().widthPixels / 1920f);
            int checked = 0;
            for (String label : new String[] {"Details", "Extras", "More Like This"}) {
                TextView tab = page.findViewWithTag("section:" + label);
                assertNotNull(label, tab);
                assertEquals(label + " is the small box", box, tab.getHeight());
                View row = (View) tab.getParent();
                assertTrue(label + " leaves a gap above the line", row.getHeight() - tab.getBottom() >= gap);
                Drawable icon = tab.getCompoundDrawablesRelative()[0] != null ? tab.getCompoundDrawablesRelative()[0]
                                                                            : tab.getCompoundDrawables()[0];
                int content = Math.round(tab.getPaint().measureText(tab.getText().toString()))
                    + (icon == null ? 0 : icon.getBounds().width() + tab.getCompoundDrawablePadding())
                    + tab.getPaddingLeft() + tab.getPaddingRight();
                assertTrue(label + " is no wider than its icon and word (" + tab.getWidth() + " > " + content + ")",
                           tab.getWidth() <= content + 2);
                checked++;
            }
            assertEquals(3, checked);
            // The render shows the tab row whole, with focus on a tab (the page scrolls to it as on the Shield).
            View details = page.findViewWithTag("section:Details");
            details.requestFocus();
            int[] at = new int[2];
            ((View) details.getParent()).getLocationInWindow(at);
            int[] pageAt = new int[2];
            page.getLocationInWindow(pageAt);
            page.scrollTo(0, Math.max(0, at[1] - pageAt[1] + page.getScrollY() - 120));
            PreviewPagesTest.layout(shell);
            PreviewPagesTest.capture(shell, "p15-details-tabs");
            // R281: the focused tab's icon is as black as its word, also while another window has the focus.
            TextView focused = (TextView) details;
            Drawable icon = focused.getCompoundDrawables()[0];
            assertEquals(focused.getCurrentTextColor(), ((SupernovaStyle.StateIcon) icon).colour());
        } finally {
            host.pause().stop().destroy();
        }
    }
}
