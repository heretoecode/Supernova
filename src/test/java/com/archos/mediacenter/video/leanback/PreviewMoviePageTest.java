package com.archos.mediacenter.video.leanback;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Looper;
import android.text.format.Formatter;
import android.view.*;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.leanback.widget.*;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.NonIndexedVideo;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.*;
import com.archos.mediacenter.video.leanback.filebrowsing.UniversalFileBrowser;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ScraperTrailer;
import com.archos.mediascraper.ShowTags;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.junit.*;
import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import org.robolectric.util.ReflectionHelpers;

/** Checks Details page facts, missing-data presentation, playback delegation and read-only focus behavior. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PreviewMoviePageTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void detailsPeopleAreReadOnlyWhileBrowserRetainsWhiteFocus() {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {}, () -> {}, uri -> {});
            LinearLayout people = new LinearLayout(host.get());
            ReflectionHelpers.callInstanceMethod(
                page, "person",
                ReflectionHelpers.ClassParameter.from(LinearLayout.class, people),
                ReflectionHelpers.ClassParameter.from(String.class, "Actor"),
                ReflectionHelpers.ClassParameter.from(String.class, "Role"));
            assertFalse(people.getChildAt(0).isFocusable());
            assertNull(people.getChildAt(0).getBackground());
            var browser = new UniversalFileBrowser(host.get());
            Drawable navigation =
                browser.findViewWithTag("semantic:network.category.overview").getBackground();
            navigation.setState(new int[] {android.R.attr.state_focused});
            assertEquals("browser keeps a focus outline, now the shared white one", Color.WHITE,
                         ((SupernovaStyle.Box)navigation.getCurrent()).edge());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void seriesInformationDoesNotCountUnknownFileSizesAsZero() {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {}, () -> {}, uri -> {});
            host.get().setContentView(page);
            page.bindShow(
                new Tvshow(7, "Series", null, 1, 2, 0, "/series"),
                () -> {});
            for (boolean complete : new boolean[] {false, true}) {
                PreviewLibraryLoader.Snapshot snapshot = new PreviewLibraryLoader.Snapshot();
                for (int id = 1; id <= 2; id++) {
                    var episode = new Episode(
                        id, id, 1, id, "Episode", 0, 0, "", "Synopsis", "Series", "/fixture/" + id, null, null, 0, 0, 0,
                        0, false, false, false, false, 0, 0, 1920, 1080, null, null, null, null, 0, 1,
                        id == 1 || complete ? 1000 : 0);
                    snapshot.episodes.add(new PreviewLibraryLoader.Entry(episode, 0, 7, ""));
                }
                page.setSnapshot(snapshot);
                View panel = page.findViewWithTag("semantic:details.panel.technical.information");
                assertNotNull(panel);
                assertNotNull(PreviewPagesTest.findText(panel, "Size"));
                if (complete) {
                    assertNull(PreviewPagesTest.findText(panel, "≥ "));
                    assertNotNull(PreviewPagesTest.findText(
                        panel, Formatter.formatShortFileSize(host.get(), 2000)));
                    assertNotNull(PreviewPagesTest.findText(panel, "avg "));
                } else {
                    assertNotNull(PreviewPagesTest.findText(panel, "≥ "));
                    assertNull(PreviewPagesTest.findText(panel, "avg "));
                }
            }
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void unmatchedHeroExposesTheExistingMatchHandlerAndHonestPlaceholders() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            ArrayObjectAdapter actions = new ArrayObjectAdapter();
            actions.add(new Action(VideoActionAdapter.ACTION_SCRAP, "Find a Match"));
            long[] chosen = {-1};
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), () -> actions, a -> chosen[0] = a.getId(), () -> {}, uri -> {});
            host.get().setContentView(page);
            Uri file = Uri.parse("file:///storage/unmatched.mkv");
            page.bind(new NonIndexedVideo(
                file, file, "Unmatched fixture", null));
            PreviewPagesTest.layout(page);
            View match = page.findViewWithTag("action:Match Metadata"), play = page.findViewWithTag("action:Play");
            assertNotNull(match);
            assertEquals(View.VISIBLE, match.getVisibility());
            assertNotNull(PreviewPagesTest.findText(page, "Not matched"));
            assertNotNull(PreviewPagesTest.findText(page, "Not matched · Synopsis unavailable"));
            play.requestFocus();
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
            assertSame(match, page.findFocus());
            match.performClick();
            assertEquals(VideoActionAdapter.ACTION_SCRAP, chosen[0]);
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
            assertSame(play, page.findFocus());
            actions.clear();
            assertEquals(View.GONE, match.getVisibility());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void scrolledTitleDoesNotIntroduceAFocusTarget() throws Exception {
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(
                new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {}, () -> {}, uri -> {});
            TopNavigation nav = new TopNavigation(host.get(), page, i -> {}, page::atTop);
            host.get().setContentView(nav);
            page.bindRemote(new JSONObject().put("title", "Compact title fixture"), "movie", 0);
            PreviewPagesTest.layout(nav);
            View panel = page.findViewWithTag("semantic:details.panel.key.information");
            assertFalse(panel.requestFocus());
            View detailsTab = page.findViewWithTag("section:Details");
            assertTrue(detailsTab.requestFocus());
            page.scrollTo(0, 250);
            Bitmap bitmap =
                Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
            nav.draw(new Canvas(bitmap));
            assertSame(detailsTab, page.findFocus());
            File out = new File("build/reports/preview-ui/details-compact-title.png");
            out.getParentFile().mkdirs();
            try (FileOutputStream stream = new FileOutputStream(out)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            }
            bitmap.recycle();
            page.scrollTo(0, 0);
            assertSame(detailsTab, page.findFocus());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void backgroundSnapshotRetainsInformationPanelFocus() throws Exception {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {}, () -> {}, uri -> {});
            host.get().setContentView(page);
            page.bindRemote(new JSONObject().put("title", "Fixture"), "movie", 0);
            PreviewPagesTest.layout(page);
            View panel = page.findViewWithTag("semantic:details.panel.key.information");
            assertNotNull(panel);
            assertFalse(panel.requestFocus());
            View detailsTab = page.findViewWithTag("section:Details");
            assertTrue(detailsTab.requestFocus());
            page.setSnapshot(new PreviewLibraryLoader.Snapshot());
            assertNotNull(page.findFocus());
            assertEquals("section:Details", page.findFocus().getTag());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void remotePanelsKeepSixRegionsWithHonestMissingRatings() throws Exception {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {}, () -> {}, uri -> {});
            host.get().setContentView(page);
            page.bindRemote(new JSONObject()
                                .put("title", "Remote fixture")
                                .put("tagline", "A real supplied tagline")
                                .put("revenue", 1234),
                            "movie", 0);
            assertNotNull(PreviewPagesTest.findText(page, "Technical information"));
            assertNotNull(PreviewPagesTest.findText(page, "Unknown"));
            assertNotNull(PreviewPagesTest.findText(page, "Reception"));
            assertNotNull(PreviewPagesTest.findText(page, "Unavailable"));
            assertNull(PreviewPagesTest.findText(page, "Reviews unavailable"));
            assertNull(PreviewPagesTest.findText(page, "No rating available"));
            // Details v20: the description is in the hero, so the tab has no Description section.
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void extrasHavePopulatedCategoriesOnly() throws Exception {
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(
                new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {}, () -> {}, uri -> {});
            host.get().setContentView(page);
            page.setTags(
                null,
                Arrays.asList(
                    new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER,
                                                               "Official Trailer", "abcdefghijk", "YouTube", ""),
                    new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER,
                                                               "Official Teaser", "lmnopqrstuv", "YouTube", "")),
                Collections.emptyList());
            assertNotNull(PreviewPagesTest.findText(page, "Trailers"));
            assertNotNull(PreviewPagesTest.findText(page, "Teasers"));
            assertNull(PreviewPagesTest.findText(page, "Interviews"));
            assertNotNull(page.findViewWithTag("section:Extras"));
            View card = page.findViewWithTag("extra:abcdefghijk");
            assertNotNull(card);
            assertTrue(card.isFocusable());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void episodeMetadataDoesNotBorrowSeriesRating() throws Exception {
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(
                new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup();
        try {
            ArrayObjectAdapter actions = new ArrayObjectAdapter();
            PreviewMoviePage page = new PreviewMoviePage(host.get(), () -> actions, a -> {}, () -> {}, uri -> {});
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {}, () -> page.getScrollY() == 0);
            host.get().setContentView(shell);
            Episode episode =
                new Episode(
                    1, 1, 1, 1, "Pilot", 1642377600000L, 0, "", "An episode synopsis", "Example show", "/episode", null,
                    null, 0, 0, 0, 0, false, false, false, false, 1, 0, 1920, 1080, null, null, null, null, 0, 1, 2000);
            ShowTags series = new ShowTags();
            series.setRating(9.8f);
            series.addGenreIfAbsent("Drama");
            EpisodeTags tags = new EpisodeTags(series, 1, 1);
            tags.setRuntime(45, TimeUnit.MINUTES);
            page.bind(episode);
            page.setTags(tags, Collections.emptyList(), Collections.emptyList());
            assertNotNull(PreviewPagesTest.findText(page, "Season 1 · Episode 1 · Pilot"));
            assertNotNull(PreviewPagesTest.findText(page, "45 min"));
            assertNotNull(PreviewPagesTest.findText(page, "Drama"));
            assertNull(PreviewPagesTest.findText(page, "9.8"));
            tags.setRating(7.4f);
            page.setTags(tags, Collections.emptyList(), Collections.emptyList());
            // R119: the indexed rating fills the TMDB row.
            assertNotNull(PreviewPagesTest.findText(page, "7.4/10"));
            assertNull(PreviewPagesTest.findText(page, "9.8"));
            PreviewPagesTest.layout(shell);
            PreviewPagesTest.capture(shell, "episode-details");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void moviePageDelegatesPlaybackAndRenders() throws Exception {
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(
                new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup();
        try {
            ArrayObjectAdapter actions = new ArrayObjectAdapter();
            actions.add(new Action(VideoActionAdapter.ACTION_RESUME, "Resume"));
            final long[] selected = {-1};
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), () -> actions, a -> selected[0] = a.getId(), () -> {}, uri -> {});
            TopNavigation nav = new TopNavigation(host.get(), page, i -> {}, page::atTop);
            nav.selectTab(1);
            host.get().setContentView(nav);
            // R205: a button shows its white box only in a window with focus.
            host.visible().windowFocusChanged(true);
            Movie m = new Movie(1, "smb://server/movies/film.mkv", "The Last Horizon", 1,
                                "A journey through the mountains brings a family together.", 2024, 7.5f, "12", null,
                                7200000, 1000, 0, 0, false, false, false, false, 1, 0, 3840, 2160, "Atmos", "HEVC",
                                null, null, 0, 1, 1000, 0);
            page.bind(m);
            page.play();
            assertEquals(VideoActionAdapter.ACTION_RESUME, selected[0]);
            View primary = page.findViewWithTag("action:Play"), more = page.findViewWithTag("action:More");
            assertEquals("Resume", ((TextView)primary).getText().toString());
            primary.requestFocus();
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
            assertSame(primary, page.findFocus());
            primary.requestFocus();
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            assertSame(more, page.findFocus());
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            assertSame(more, page.findFocus());
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
            assertSame(primary, page.findFocus());
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
            assertSame(page.findViewWithTag("section:Details"), page.findFocus());
            primary.requestFocus();
            // DETAILS.md (21 Nov): Technical ends with File and Location; no Container row (the file name shows it).
            assertNull(PreviewPagesTest.findText(page, "MKV"));
            assertNotNull(PreviewPagesTest.findText(page, "File"));
            ShowTags cast = new ShowTags();
            for (int person = 1; person <= 10; person++)
                cast.addActorIfAbsent("Fixture Person " + person, "Role " + person);
            page.setTags(cast, Collections.emptyList(), Collections.emptyList());
            ViewGroup body = (ViewGroup)page.getChildAt(0);
            ViewGroup hero = (ViewGroup)body.getChildAt(0);
            assertNotNull("Card and connected section frame are retained",
                          page.findViewWithTag("details.connected.frame"));
            // 0.157: the full tab set shows while data arrives; empty tabs hide once it has had time to load.
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofMillis(PreviewMoviePage.TAB_SETTLE_MS + 100));
            assertNull(PreviewPagesTest.findText(page, "See All"));
            assertNull(PreviewPagesTest.findText(page, "Fixture Person 10"));
            assertNotNull(PreviewPagesTest.findText(page, "Fixture Person 8"));
            assertNull("Empty recommendations have no navigation entry",
                       page.findViewWithTag("section:More Like This"));
            assertNotNull(page.findViewWithTag("section:Details"));
            assertNull(page.findViewWithTag("section:Extras"));
            for (int frame = 0; frame < 4; frame++) {
                nav.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
                nav.layout(0, 0, 960, 540);
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
            }
            assertTrue("Initial hero leaves at least 32dp of lower content visible",
                       page.getPaddingTop() + hero.getBottom() <= page.getHeight() - 32);
            PreviewPagesTest.addTestArtwork(nav);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(210));
            Bitmap bitmap =
                Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
            nav.draw(new Canvas(bitmap));
            File out = new File("build/reports/preview-ui/movie-details.png");
            out.getParentFile().mkdirs();
            try (FileOutputStream stream = new FileOutputStream(out)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            }
            {
                TextView playButton = (TextView)page.findViewWithTag("action:Play");
                assertNotNull(playButton);
                StringBuilder chain = new StringBuilder();
                for (View v = playButton; v != null; v = v.getParent() instanceof View ? (View)v.getParent() : null)
                    chain.append(v.getClass().getSimpleName())
                        .append(" a=")
                        .append(v.getAlpha())
                        .append(v.getForeground() != null ? " fg=" + v.getForeground().getClass().getSimpleName() : "")
                        .append("; ");
                if (playButton.hasFocus())
                    assertEquals("Focused Resume must be black on white. state=" +
                                     Arrays.toString(playButton.getDrawableState()) +
                                     " colour=" + Integer.toHexString(playButton.getCurrentTextColor()) +
                                     " paintAlpha=" + playButton.getPaint().getAlpha() + " chain=" + chain,
                                 SupernovaStyle.FOCUS_TEXT, playButton.getCurrentTextColor());
                else
                    fail("Resume shows the focus box without focus? state=" +
                         Arrays.toString(playButton.getDrawableState()) + " chain=" + chain);
            }
            View tab = page.findViewWithTag("section:Details");
            assertNotNull(tab);
            tab.requestFocus();
            page.setTags(cast, Collections.emptyList(), Collections.emptyList());
            View restored = page.findViewWithTag("section:Details");
            assertTrue(restored.isSelected());
            assertTrue(restored.hasFocus());
            restored.performClick();
            PreviewPagesTest.layout(nav);
            assertNotNull(PreviewPagesTest.findText(page, "Key information"));
            assertNotNull(PreviewPagesTest.findText(page, "Reception"));
            assertNotNull(PreviewPagesTest.findText(page, "Technical information"));
            View keyPanel = page.findViewWithTag("semantic:details.panel.key.information");
            assertNotNull(keyPanel);
            assertFalse(keyPanel.requestFocus());
            assertSame(restored, page.findFocus());
            for (int frame = 0; frame < 8; frame++) {
                page.computeScroll();
                PreviewPagesTest.layout(nav);
            }
            Rect visible = new Rect();
            assertTrue("Information fixture must actually show its panel", keyPanel.getGlobalVisibleRect(visible));
            assertEquals("Entire compact information panel must be visible", keyPanel.getHeight(), visible.height());
            assertNotNull(PreviewPagesTest.findText(keyPanel, "Released"));
            assertNotNull(PreviewPagesTest.findText(keyPanel, "2024"));
            PreviewPagesTest.capture(nav, "details-information-next");
        } finally {
            host.pause().stop().destroy();
        }
    }
}
