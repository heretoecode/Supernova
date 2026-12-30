package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediascraper.ScraperTrailer;
import com.archos.mediascraper.ShowTags;
import com.squareup.picasso.Picasso;
import java.util.*;
import java.util.Locale;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** Checks Details page geometry, readable overflow and remote focus across viewport sizes. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Details139AcceptanceTest {
    @Before
    public void isolate() {
        PreviewAsyncFixtures.offlineTransport();
        try {
            Picasso.get();
        } catch (IllegalStateException absent) {
            Picasso.setSingletonInstance(
                new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    private void key(View root, int key) {
        root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private void layout(View view) {
        var c = view.getResources().getConfiguration();
        float d = view.getResources().getDisplayMetrics().density;
        int w = Math.round(c.screenWidthDp * d), h = Math.round(c.screenHeightDp * d);
        for (int i = 0; i < 3; i++) {
            view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            view.layout(0, 0, w, h);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }

    private Rect bounds(View v) {
        Rect r = new Rect();
        v.getGlobalVisibleRect(r);
        return r;
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-xhdpi")
    public void hdPhysicalViewportFitsSixRegions() throws Exception {
        verify(true);
    }

    @Test
    @Config(qualifiers = "w960dp-h540dp-land-xhdpi")
    public void fullHdPhysicalViewportFitsSixRegions() throws Exception {
        verify(false);
    }

    @Test
    public void connectedSelectionSurvivesInteractiveFocusAndTabRebuild() throws Exception {
        verify(false);
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    public void compactLongContentRemainsReadableAndRemoteOperable() throws Exception {
        verify(true);
    }

    @Test
    @Config(qualifiers = "w1920dp-h1080dp-land-mdpi")
    public void largeTextOverflowKeepsEveryFact() throws Exception {
        RuntimeEnvironment.setFontScale(1.5f);
        try {
            verify(false);
        } finally {
            RuntimeEnvironment.setFontScale(1f);
        }
    }

    @Test
    @Config(qualifiers = "w960dp-h540dp-land-xxxhdpi")
    public void ultraHdDensityRetainsProportionalFrame() throws Exception {
        verify(false);
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    public void fourCompactTabsRemainCompleteAndBounded() throws Exception {
        fourTabs();
    }

    @Test
    public void fourTabsKeepAStableFrameAtLargeText() throws Exception {
        RuntimeEnvironment.setFontScale(1.5f);
        try {
            fourTabs();
        } finally {
            RuntimeEnvironment.setFontScale(1f);
        }
    }

    private void fourTabs() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
                });
            TopNavigation root = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(root);
            var show =
                new Tvshow(8, "Series", null, 1, 1, 0, "/fixture");
            page.bindShow(show, () -> {
            });
            var tags = new ShowTags();
            tags.addGenreIfAbsent("Drama");
            page.setTags(tags,
                List.of(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Trailer", "abcdefghijk", "YouTube", "")),
                null);
            var snapshot = new PreviewLibraryLoader.Snapshot();
            snapshot.shows.add(new PreviewLibraryLoader.Entry(
                new Tvshow(9, "Related", null, 1, 1, 0, "/other"),
                1, 9, "Drama"));
            page.setSnapshot(snapshot);
            layout(root);
            View details = page.findViewWithTag("section:Details");
            details.requestFocus();
            key(root, KeyEvent.KEYCODE_DPAD_DOWN);
            layout(root);
            View frame = page.findViewWithTag("details.connected.frame");
            Rect stable = bounds(frame);
            for (String name : List.of("Details", "Episodes", "Extras", "More Like This")) {
                TextView tab = page.findViewWithTag("section:" + name);
                assertNotNull(name, tab);
                tab.requestFocus();
                layout(root);
                Rect visible = bounds(tab);
                assertEquals(name, tab.getWidth(), visible.width());
                assertEquals(name, 1, tab.getLineCount());
                assertEquals(name, 0, tab.getLayout().getEllipsisCount(0));
                assertTrue(name,
                    tab.getLayout().getLineWidth(0)
                        <= tab.getWidth() - tab.getCompoundPaddingLeft() - tab.getCompoundPaddingRight());
                // A tab of rows runs to the screen's foot under its fade (#320); nothing else of the frame moves.
                Rect now = bounds(frame);
                stable.bottom = now.bottom;
                assertEquals(stable, now);
            }
            key(root, KeyEvent.KEYCODE_DPAD_RIGHT);
            assertEquals("section:More Like This", page.findFocus().getTag());
            PreviewPagesTest.capture(root,
                "0139-details-four-tabs-" + root.getWidth() + "-" + root.getResources().getConfiguration().fontScale);
            page.focusPrimary();
            key(root, KeyEvent.KEYCODE_DPAD_DOWN);
            key(root, KeyEvent.KEYCODE_DPAD_UP);
            assertEquals("action:Play", page.findFocus().getTag());
        } finally {
            host.pause().stop().destroy();
        }
    }

    private int[] headerPixels(View root, View frame, View reading) {
        Rect a = bounds(frame), b = bounds(reading);
        Bitmap bitmap =
            Bitmap.createBitmap(a.width(), b.top - a.top, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.translate(-a.left, -a.top);
        root.draw(canvas);
        int[] pixels = new int[bitmap.getWidth() * bitmap.getHeight()];
        bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        bitmap.recycle();
        return pixels;
    }

    // 0.140 supersedes the old scrolling Details contract with the approved fixed six regions.
    private void verify(boolean compact) throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
                });
            TopNavigation root = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(root);
            String synopsis = "Complete synopsis sentence with meaningful information. ".repeat(90);
            page.bindRemote(new JSONObject()
                                .put("name", "Long series fixture")
                                .put("overview", synopsis)
                                .put("original_name", "Original title"),
                "tv", 0);
            page.setTags(null,
                List.of(new ScraperTrailer(
                    ScraperTrailer.Type.SHOW_TRAILER, "Fixture trailer", "abcdefghijk", "YouTube", "")),
                null);
            layout(root);
            View tab = page.findViewWithTag("section:Details");
            tab.requestFocus();
            key(root, KeyEvent.KEYCODE_DPAD_DOWN);
            layout(root);
            View frame = page.findViewWithTag("details.connected.frame");
            ScrollView reading = page.findViewWithTag("details.reading.overflow");
            // DETAILS.md (21 Nov): the top bar stays over the dimmed content; the hero's foot peeks above the tabs.
            assertTrue("The top bar stays on a tab",
                root.findViewWithTag("semantic:topnav.home").isShown());
            assertTrue("The tab content sits below the top bar", bounds(frame).top > 0);
            // DT3 (BRIEF_0158_C item 12): the frame spans the screen so nothing in it is cut at the sides; the 4 %
            // margin is on the tab row inside it.
            assertEquals(0, frame.getLeft());
            assertEquals(page.getWidth(), frame.getRight());
            View tabRow = ((android.view.ViewGroup)frame).getChildAt(0);
            // R181 (owner, 14 Dec): on the one side margin, the top bar's edges (was 4 %).
            int margin = com.archos.mediacenter.video.leanback.TvLayout.sideMargin(page.getContext());
            assertEquals(margin, tabRow.getLeft());
            assertEquals(page.getWidth() - margin, tabRow.getRight());
            assertEquals("Four percent viewport bottom inset", page.getHeight() - Math.round(page.getHeight() * .04f),
                bounds(frame).bottom - page.getTop());
            // Details tab v20 (approved 14 Nov 2026): three columns on the first screen; Cast and Crew below them.
            for (String section : List.of("Key Information", "Reception", "Technical Information")) {
                View region = page.findViewWithTag("details.region:" + section);
                if (region == null)
                    region = page.findViewWithTag("details.region." + section);
                if (region == null)
                    region = page.findViewWithTag(
                        "semantic:details.panel." + section.toLowerCase(Locale.ROOT).replace(' ', '.'));
                assertNotNull(section, region);
                assertFalse(region.isFocusable());
                assertTrue(section + " has height", region.getHeight() > 0);
                // Details v20 runs about two screens: each section is reachable by scrolling the tab.
                Rect place = new Rect(0, 0, region.getWidth(), region.getHeight());
                reading.offsetDescendantRectToMyCoords(region, place);
                reading.scrollTo(0, Math.max(0, place.top - reading.getPaddingTop()));
                assertTrue(section + " reachable", region.getGlobalVisibleRect(new Rect()));
                reading.scrollTo(0, 0);
            }
            assertNotNull("Reception remains explicit without reliable ratings",
                page.findViewWithTag("semantic:details.panel.reception"));
            assertNotNull(page.findViewWithTag("details.reception.slot.0"));
            TextView full = page.findViewWithTag("details.full.synopsis");
            assertEquals(synopsis, full.getText().toString());
            assertFalse(full.isFocusable());
            assertEquals("The description is in the hero, not repeated on the tab", View.GONE, full.getVisibility());
            for (String people : List.of("Cast", "Crew"))
                assertNotNull(people, page.findViewWithTag("details.region." + people));
            List<Integer> still = places(page);
            assertEquals("the whole tab is on the page", 0, reading.getScrollY());
            View people = page.findViewWithTag("details.region.Cast");
            assertTrue("Cast ends at " + bounds(people).bottom + " of " + bounds(frame).bottom,
                bounds(people).bottom <= bounds(frame).bottom);
            for (int n = 0; n < 5; n++) {
                key(root, KeyEvent.KEYCODE_DPAD_DOWN);
                layout(root);
                assertEquals("#317: Down leaves every section where it was", still, places(page));
            }
            assertSame("Nothing on the tab takes focus", tab, page.findFocus());
            key(root, KeyEvent.KEYCODE_DPAD_UP);
            layout(root);
            key(root, KeyEvent.KEYCODE_DPAD_DOWN);
            layout(root);
            assertSame(tab, page.findFocus());
            assertEquals("and Down finds it all as it was", still, places(page));
            assertFalse(root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)));
            PreviewPagesTest.capture(
                root, "0140-details-fixed-" + root.getWidth() + "-" + root.getResources().getConfiguration().fontScale);
            View extras = page.findViewWithTag("section:Extras");
            // 0.157 master order: Details · Episodes · Extras · More Like This.
            for (int step = 0; step < 3 && page.findFocus() != extras; step++)
                key(root, KeyEvent.KEYCODE_DPAD_RIGHT);
            assertSame(extras, page.findFocus());
            key(root, KeyEvent.KEYCODE_DPAD_DOWN);
            layout(root);
            assertEquals("extra:abcdefghijk", page.findFocus().getTag());
            PreviewPagesTest.capture(
                root, "0140-extras-card-" + root.getWidth() + "-" + root.getResources().getConfiguration().fontScale);
            key(root, KeyEvent.KEYCODE_DPAD_UP);
            layout(root);
            assertSame(extras, page.findFocus());
            assertEquals("Heading is recoverable without switching tabs", 0, reading.getScrollY());
            assertTrue(
                "Extras heading remains visible", bounds(PreviewPagesTest.findText(page, "Trailers")).height() > 0);
            PreviewPagesTest.capture(
                root, "0140-extras-tab-" + root.getWidth() + "-" + root.getResources().getConfiguration().fontScale);
            key(root, KeyEvent.KEYCODE_DPAD_UP);
            layout(root);
            assertTrue("Up restores the existing application navigation",
                root.findViewWithTag("semantic:topnav.home").isShown());
            assertEquals(0, page.getScrollY());
        } finally {
            host.pause().stop().destroy();
        }
    }

    /** Where the Details tab's sections stand on the screen. */
    private List<Integer> places(View page) {
        List<Integer> tops = new java.util.ArrayList<>();
        for (String region : List.of("semantic:details.panel.reception", "semantic:details.panel.key.information",
                                     "semantic:details.panel.technical.information", "details.region.Cast",
                                     "details.region.Crew"))
            tops.add(bounds(page.findViewWithTag(region)).top);
        return tops;
    }
}
