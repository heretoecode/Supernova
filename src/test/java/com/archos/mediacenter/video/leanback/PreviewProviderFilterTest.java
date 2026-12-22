package com.archos.mediacenter.video.leanback;

import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.squareup.picasso.Picasso;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

/** Checks provider filters preserve multiple selections across reopening and recreation. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class PreviewProviderFilterTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }
    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }
    @Test
    public void actualFiltersRetainMultiSelectionAcrossReopenAndRecreation() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            try {
                Picasso.get();
            } catch (IllegalStateException missing) {
                Picasso.setSingletonInstance(new Picasso.Builder(host.get().getApplicationContext()).build());
            }
            var prefs = StreamingRepository.prefs(host.get());
            prefs.edit()
                .clear()
                .putString(StreamingRepository.COUNTRY, "IE")
                .putStringSet(StreamingRepository.PROVIDERS + "IE", new HashSet<>(Arrays.asList("8", "9")))
                // Known provider names use bundled original white marks even without remote logo data.
                // This persistence test makes no live artwork requests.
                .putString("streaming_catalogue_IE",
                    "[{\"id\":8,\"name\":\"Netflix\",\"logo\":\"\"},{\"id\":9,\"name\":\"Prime Video\",\"logo\":\"\"}]")
                .putString("preview_library_1_genre", "Drama")
                .putString("preview_library_1_years", "2024|2025")
                .putString("preview_library_2_providers", "9")
                .commit();
            PreviewPages pages = page(host.get());
            pages.setTab(1);
            Dialog menu = providers(pages);
            assertOriginalMark(menu, 0);
            assertOriginalMark(menu, 1);
            // 0.158 (LIBRARY.md, RULES §9): ticks apply at once, the list stays open, no Done row; Back closes.
            row(menu, 0).performClick();
            row(menu, 1).performClick();
            assertTrue(menu.isShowing());
            assertChecked(menu, 0, true);
            assertChecked(menu, 1, true);
            menu.dismiss();
            assertEquals(Set.of("8", "9"), PreviewGenres.parse(prefs.getString("preview_library_1_providers", "")));
            assertEquals("9", prefs.getString("preview_library_2_providers", ""));
            menu = providers(pages);
            assertChecked(menu, 0, true);
            assertChecked(menu, 1, true);
            menu.dismiss();
            pages = page(host.get());
            pages.setTab(1);
            menu = providers(pages);
            assertChecked(menu, 0, true);
            assertChecked(menu, 1, true);
            row(menu, 0).performClick();
            row(menu, 1).performClick();
            assertTrue(menu.isShowing());
            assertChecked(menu, 0, false);
            assertChecked(menu, 1, false);
            menu.dismiss();
            assertEquals("", prefs.getString("preview_library_1_providers", "not saved"));
            // Clear filters (at the foot, apart by a line) resets the other persisted dimensions as well.
            Dialog filters = filters(pages);
            row(filters, 5).performClick();
            assertEquals("", prefs.getString("preview_library_1_genre", "not saved"));
            assertEquals("", prefs.getString("preview_library_1_years", "not saved"));
            pages.setTab(2);
            menu = providers(pages);
            assertChecked(menu, 0, false);
            assertChecked(menu, 1, true);
            menu.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }
    private static PreviewPages page(Activity host) {
        PreviewPages page = new PreviewPages(host, (holder, item) -> {});
        host.setContentView(page);
        page.setSnapshot(new PreviewLibraryLoader.Snapshot());
        return page;
    }
    private static Dialog filters(PreviewPages pages) throws Exception {
        var filter = PreviewPages.class.getDeclaredMethod("filter", View.class);
        filter.setAccessible(true);
        filter.invoke(pages, (View) null);
        return ShadowDialog.getLatestDialog();
    }
    /** Filters › Streaming services (row 3 once you have services: Watched · Genre · Year · Streaming services). */
    private static Dialog providers(PreviewPages pages) throws Exception {
        row(filters(pages), 3).performClick();
        return ShadowDialog.getLatestDialog();
    }
    private static View row(Dialog menu, int index) {
        return (View) menu.getWindow().getDecorView().findViewWithTag("preview-label:" + index).getParent();
    }
    private static void assertChecked(Dialog menu, int index, boolean selected) {
        assertEquals(selected ? View.VISIBLE : View.INVISIBLE,
            menu.getWindow().getDecorView().findViewWithTag("preview-check:" + index).getVisibility());
    }
    private static void assertOriginalMark(Dialog menu, int index) {
        ImageView icon = (ImageView) ((ViewGroup) row(menu, index)).getChildAt(0);
        assertNotNull(icon.getDrawable());
        assertNull(icon.getBackground());
        assertEquals(ImageView.ScaleType.FIT_CENTER, icon.getScaleType());
        assertTrue(icon.getDrawable().getIntrinsicWidth() > 0);
        assertTrue(icon.getDrawable().getIntrinsicHeight() > 0);
        // Original geometry, white pixels and transparent backgrounds have independent native gallery checks.
    }
}
