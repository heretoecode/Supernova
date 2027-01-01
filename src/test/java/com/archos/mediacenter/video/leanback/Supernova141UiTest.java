package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.view.*;
import android.widget.*;
import android.widget.TextView;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.*;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;
import java.util.List;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;
import java.time.Duration;
import static org.junit.Assert.*;

/** Checks keyboard actions, library focus, toolbar placement and explicit regional language metadata. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Supernova141UiTest {
    @Before
    public void setup() {
        PreviewAsyncFixtures.offlineTransport();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        try {
            Picasso.get();
        } catch (IllegalStateException ignored) {
            Picasso.setSingletonInstance(
                new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    private Snapshot source(int count) {
        Snapshot s = new Snapshot();
        for (int i = 1; i <= count; i++) {
            Movie m =
                new Movie(i, "/fixture/" + i, "Film " + i, i, "Fixture synopsis", 2026, 7, "", null, 100000, 0, 0, 0,
                          false, false, false, false, i, i, 1920, 1080, "AAC", null, null, null, 0, 1, 1000, 0);
            Entry e = new Entry(m, i, 0, "Drama");
            e.heroEligible = true;
            s.movies.add(e);
            s.technical.add(e);
            s.recent.add(e);
            s.featured.add(e);
        }
        return s;
    }

    private static boolean saysCustomisePage(View v) {
        if (v instanceof TextView && "Customise page".contentEquals(((TextView) v).getText()))
            return v.isShown();
        if (!(v instanceof ViewGroup))
            return false;
        ViewGroup group = (ViewGroup) v;
        for (int i = 0; i < group.getChildCount(); i++) {
            if (saysCustomisePage(group.getChildAt(i)))
                return true;
        }
        return false;
    }

    private void settle(View root) {
        for (int i = 0; i < 6; i++) {
            PreviewPagesTest.layout(root);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
        }
    }

    @Test
    public void punctuationAndCapsLockUseSharedKeysAndPreserveSelection() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            LinearLayout panel = new LinearLayout(host.get());
            panel.setOrientation(LinearLayout.VERTICAL);
            KeyboardInput input = new KeyboardInput(host.get());
            panel.addView(input, new LinearLayout.LayoutParams(-1, KeyboardInput.compactHeight(host.get())));
            PreviewKeyboard keyboard = new PreviewKeyboard(host.get(), input, null);
            panel.addView(keyboard);
            host.get().setContentView(panel);
            settle(panel);
            for (String key : new String[] {".", ",", "/", "\\"})
                panel.findViewWithTag("semantic:keyboard:" + key).performClick();
            assertEquals(".,/\\", input.getText().toString());
            View caps = panel.findViewWithTag("semantic:keyboard:Caps Lock");
            assertEquals(0, ((ViewGroup)caps.getParent()).indexOfChild(caps));
            // Approved 0.156 keyboard: lower case by default, Shift for capitals.
            assertFalse(keyboard.capsLocked());
            // R252 (owner, 18 Dec): Shift is an icon at the letters' size, not a thin grey ⇧.
            assertEquals("", ((TextView)caps).getText().toString().trim());
            panel.findViewWithTag("semantic:keyboard:A").performClick();
            assertEquals(".,/\\a", input.getText().toString());
            caps.performClick();
            assertTrue(keyboard.capsLocked());
            panel.findViewWithTag("semantic:keyboard:A").performClick();
            assertEquals(".,/\\aA", input.getText().toString());
            assertTrue(caps.isSelected());
            input.setSelection(0, 2);
            panel.findViewWithTag("semantic:keyboard:/").performClick();
            assertEquals("//\\aA", input.getText().toString());
            assertEquals(1, input.getMaxLines());
            assertTrue(input.getHeight() < 36);
            for (String action : new String[] {"Space", "Backspace", "Clear"})
                assertNotNull(panel.findViewWithTag("semantic:keyboard:" + action));
            // R211 (owner, 17 Dec): no Done and no Cancel keys.
            for (String action : new String[] {"Done", "Cancel"})
                assertNull(panel.findViewWithTag("semantic:keyboard:" + action));
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void cachedHeroReversalsNeverRetainInnerTranslationsAndEveryInputIsAccepted() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
            host.get().setContentView(pages);
            pages.setSnapshot(source(8));
            settle(pages);
            View info = pages.findViewWithTag("hero:info");
            assertNotNull(info);
            info.requestFocus();
            // 0.158.8: More is the hero's one button; Right and Left on it show the next and previous hero.
            int[] keys = {KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_LEFT,
                          KeyEvent.KEYCODE_DPAD_RIGHT};
            int[] shown = {1, 0, -1, 0};
            for (int i = 0; i < 24; i++) {
                int key = keys[i % 4];
                pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
                PreviewPagesTest.layout(pages);
                assertEquals(shown[i % 4], (int)ReflectionHelpers.getField(pages, "featuredIndex"));
            }
            settle(pages);
            View card = pages.findViewWithTag("semantic:featured.active");
            assertEquals(0, card.getTranslationX(), .01);
            assertEquals(0, card.getTranslationY(), .01);
            assertNotNull(pages.findViewWithTag("semantic:featured.previous"));
            assertNotNull(pages.findViewWithTag("semantic:featured.next"));
            assertEquals("hero:info", pages.findFocus().getTag());
            PreviewPagesTest.capture(pages, "0141-hero-after-rapid-reversals");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void focusedGridAndListRowsSettleInLibraryViewportIncludingFinalRow() throws Exception {
        for (boolean listMode : new boolean[] {false, true}) {
            var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
            try {
                PreferenceManager.getDefaultSharedPreferences(host.get())
                    .edit()
                    .putBoolean("preview_library_1_list", listMode)
                    .commit();
                PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
                host.get().setContentView(pages);
                pages.setSnapshot(source(60));
                pages.setTab(1);
                settle(pages);
                RecyclerView list = (RecyclerView)pages.getChildAt(0);
                GridLayoutManager manager = (GridLayoutManager)list.getLayoutManager();
                List<PreviewPages.Cell> cells = ReflectionHelpers.getField(pages, "cells");
                for (int position : new int[] {Math.min(cells.size() - 1, 25), cells.size() - 1}) {
                    list.scrollToPosition(position);
                    settle(pages);
                    View item = manager.findViewByPosition(position);
                    // The card can be re-bound while its poster arrives (failed three runs in four on 9-10 Dec), and a
                    // refresh landing now returns the page to the row that last had focus, as it should (22 Dec; a
                    // remote never scrolls without focus): go to the row and ask again, so the test measures the
                    // settling, not those races.
                    boolean focused = item != null && item.requestFocus();
                    for (int retry = 0; retry < 5 && !focused; retry++) {
                        list.scrollToPosition(position);
                        settle(pages);
                        item = manager.findViewByPosition(position);
                        focused = item != null && item.requestFocus();
                    }
                    assertTrue("row " + position + " takes focus (list=" + listMode + ")", focused);
                    settle(pages);
                    item = manager.findViewByPosition(position);
                    float centre = (list.getPaddingTop() + list.getHeight() - PreviewDialog.dp(host.get(), 12)) / 2f;
                    assertEquals("Focused row centre (list=" + listMode + ")", centre,
                                 (item.getTop() + item.getBottom()) / 2f, 2f);
                    assertTrue(item.hasFocus());
                }
            } finally {
                host.pause().stop().destroy();
            }
        }
    }

    /**
     * R42 (owner, 11 Dec): Movies and TV Shows have no Customise page in their toolbar (LIBRARY.md); only your own
     * pages (Documentaries is one) keep it. Failed on 0.158.24: both built-in pages showed "control:customise".
     */
    @Test
    public void r42BuiltInPagesHaveNoCustomisePageAndOwnPagesDo() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            for (int tab : new int[] {1, 2}) {
                PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
                host.get().setContentView(pages);
                Snapshot library = source(8);
                for (int id = 100; id < 106; id++)
                    library.shows.add(new Entry(new Tvshow(id, "Series " + id, null, 1, 4, 0, "/fixture/tv/" + id), id,
                                                id, "Drama"));
                pages.setSnapshot(library);
                pages.setTab(tab);
                settle(pages);
                assertNotNull("the toolbar is there on tab " + tab, pages.findViewWithTag("control:0"));
                assertNull("no Customise page on tab " + tab, pages.findViewWithTag("control:customise"));
                assertNull("no Customise page on tab " + tab, pages.findViewWithTag("custom.control.edit"));
                assertFalse("no Customise page words on tab " + tab, saysCustomisePage(pages));
                PreviewPagesTest.capture(pages, tab == 1 ? "r42-movies-toolbar" : "r42-tv-shows-toolbar");
            }
            PreviewPages own = new PreviewPages(host.get(), (h, item) -> {});
            host.get().setContentView(own);
            own.setSnapshot(source(8));
            own.configureCustomLibrary(new CustomLibraryPage(), () -> {});
            settle(own);
            assertNotNull("your own page keeps Customise page", own.findViewWithTag("custom.control.edit"));
            PreviewPagesTest.capture(own, "r42-own-page-toolbar");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void customToolbarPinsEditToRightAndSkipsFlexibleSpaceDuringRemoteTraversal() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
            host.get().setContentView(pages);
            pages.setSnapshot(source(8));
            int[] edited = {0};
            pages.configureCustomLibrary(new CustomLibraryPage(), () -> edited[0]++);
            settle(pages);
            View edit = pages.findViewWithTag("custom.control.edit"),
                 view = pages.findViewWithTag("custom.control.view"),
                 filters = pages.findViewWithTag("custom.control.filters");
            assertNotNull(edit);
            Rect e = new Rect(), f = new Rect();
            assertTrue(edit.getGlobalVisibleRect(e));
            assertTrue(filters.getGlobalVisibleRect(f));
            assertTrue(e.left > f.right);
            // R181 (owner, 14 Dec): the last box ends on the one side margin, the top bar's right edge.
            assertEquals(960 - TvLayout.sideMargin(host.get()), e.right, 3);
            view.requestFocus();
            view.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            View surprise = pages.findViewWithTag("custom.control.surprise");
            assertTrue(surprise.hasFocus());
            surprise.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            assertTrue(edit.hasFocus());
            edit.performClick();
            assertEquals(1, edited[0]);
            PreviewPagesTest.capture(pages, "0141-custom-toolbar");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    public void editRemainsVisibleAtSmallViewportWithLargeText() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Configuration config =
                new Configuration(host.get().getResources().getConfiguration());
            config.fontScale = 1.5f;
            host.get().getResources().updateConfiguration(config, host.get().getResources().getDisplayMetrics());
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
            host.get().setContentView(pages);
            pages.setSnapshot(source(4));
            pages.configureCustomLibrary(new CustomLibraryPage(), () -> {});
            for (int i = 0; i < 4; i++) {
                pages.measure(View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY),
                              View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY));
                pages.layout(0, 0, 640, 360);
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
            }
            View edit = pages.findViewWithTag("custom.control.edit");
            Rect bounds = new Rect();
            assertTrue(edit.getGlobalVisibleRect(bounds));
            assertEquals(edit.getWidth(), bounds.width());
            assertTrue(bounds.right <= 640);
            assertTrue(edit.requestFocus());
            edit.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
            assertEquals("custom.control.surprise", pages.findFocus().getTag());
            PreviewPagesTest.capture(pages, "0141-custom-toolbar-small-large-text");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void movieAndSeriesKeepCardAndTabsSeparated() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            for (boolean television : new boolean[] {false, true}) {
                var page = new PreviewMoviePage(
                    host.get(), ArrayObjectAdapter::new, a -> {});
                host.get().setContentView(page);
                if (television)
                    page.bindShow(new Tvshow(7, "Series", null, 1,
                                                                                                  2, 0, "/series"),
                                  () -> {});
                else
                    page.bind((Movie)source(1).movies.get(0).media);
                settle(page);
                View card = page.findViewWithTag("semantic:details.card"), tab =
                                                                               page.findViewWithTag("section:Details");
                Rect cardBounds = new Rect(), tabBounds = new Rect();
                card.getGlobalVisibleRect(cardBounds);
                tab.getGlobalVisibleRect(tabBounds);
                assertEquals("Card retains its original bottom alignment inside the hero", 0,
                             ((View)card.getParent()).getPaddingBottom());
                // R178 (owner, 14 Dec): the 66 px boxes sit lower under the hero (the knock-on spacing is
                // 0.158.27's: JUDGEMENT_CALLS_0158_H); the tabs still never touch the card.
                // R233 (owner, 18 Dec): the tabs 12 dp under the card (Home's heading place; was 34).
                assertEquals(PreviewDialog.dp(host.get(), 12), tabBounds.top - cardBounds.bottom, 2);
                assertTrue(tab.requestFocus());
                PreviewPagesTest.capture(page, "0141-details-gap-" + television);
            }
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void mixedMetadataPreservesNamesAndUsesNeutralIconsForUnknownLanguages() {
        Context context = RuntimeEnvironment.getApplication();
        SpannableStringBuilder text = new SpannableStringBuilder();
        text.append(PreviewLanguageIcon.inline(context, "en-GB", "English (United Kingdom) · AAC"));
        text.append("\n");
        text.append(PreviewLanguageIcon.inline(context, "pt", "Portuguese · text"));
        assertEquals(2, text.getSpans(0, text.length(), ImageSpan.class).length);
        assertTrue(text.toString().contains("English (United Kingdom) · AAC"));
        assertTrue(text.toString().endsWith("Portuguese · text"));
        for (String[] sample : new String[][] {{"commentary", "Commentary"}, {"und", "Unknown"}}) {
            CharSequence label = PreviewLanguageIcon.inline(context, sample[0], sample[1]);
            assertTrue(label.toString().endsWith(sample[1]));
            assertTrue(label instanceof Spanned);
            ImageSpan[] icons =
                ((Spanned)label).getSpans(0, label.length(), ImageSpan.class);
            assertEquals(1, icons.length);
            assertNull(ReflectionHelpers.getField(icons[0].getDrawable(), "flag"));
        }
    }

    /** Superseded 2 Nov 2026: language-only codes now take their default flag (en/eng → GB). */
    @Test
    public void flagsRequireValidExplicitRegionAndProviderAliasesCannotInventNationality() throws Exception {
        assertEquals("HK", PreviewLanguageIcon.country("zh-ca"));
        assertEquals("GB", PreviewLanguageIcon.country("en-GB"));
        assertEquals("BR", PreviewLanguageIcon.country("pt_BR"));
        assertEquals("GB", PreviewLanguageIcon.country("en"));
        assertEquals("GB", PreviewLanguageIcon.country("eng"));
        assertEquals("", PreviewLanguageIcon.country("und-US"));
        assertEquals("", PreviewLanguageIcon.country("qqq-US"));
        assertEquals("", PreviewLanguageIcon.country("commentary"));
        assertEquals("HK", PreviewLanguageIcon.country(PreviewLanguageIcon.providerCode("zh-ca")));
    }
}
