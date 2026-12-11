package com.archos.mediacenter.video.leanback;

import android.animation.ValueAnimator;
import android.app.Application;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Looper;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.*;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.squareup.picasso.Picasso;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import org.robolectric.util.ReflectionHelpers;

/** Checks home hero selection, artwork layout, remote navigation and lifecycle-aware rotation. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FoundationHomeRegressionTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Before
    public void configuredLibraryFixture() {
        PreferenceManager
            .getDefaultSharedPreferences(org.robolectric.RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
    }

    private Snapshot source() {
        Snapshot s = new Snapshot();
        for (int id = 1; id <= 24; id++) {
            Movie m = new Movie(id, "/fixture/" + id, "Film " + id, id,
                "A family discovers an unexpected path through a changing world.", 2024, 7, "12", null, 100000, 0, 0, 0,
                false, false, false, false, id, id, 1920, 1080, null, null, null, null, 0, 1, 1000, 0);
            s.movies.add(new Entry(m, id, 0, "Drama"));
        }
        s.continuingMovies.addAll(s.movies.subList(0, 12));
        s.recent.addAll(s.movies.subList(12, 24));
        for (Entry e : s.recent) {
            e.heroEligible = true;
            s.featured.add(e);
        }
        for (Entry e : s.recent)
            e.backdrop = Uri.parse("file:///fixture/backdrop" + e.key());
        return s;
    }

    private void init() {
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(
                new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @Test
    public void titleHeroPoolExcludesSequentialEpisodesAndCapsUniqueIndexedTitles() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            host.get().setContentView(pages);
            Snapshot snapshot = source();
            Entry next = new Entry(new PreviewPagesTest().episode(4, 0, false, 0, 200).media, 200, 123, "Drama");
            next.heroEligible = true;
            next.heroSequential = true;
            next.secondary = "Next Episode · S1 E4";
            next.backdrop = Uri.parse("file:///fixture/next");
            Entry another = new Entry(new PreviewPagesTest().episode(2, 0, false, 0, 199).media, 199, 456, "Drama");
            another.heroEligible = true;
            another.heroSequential = true;
            another.secondary = "Next Episode · S1 E2";
            another.backdrop = Uri.parse("file:///fixture/another");
            snapshot.featured.add(next);
            snapshot.featured.add(another);
            pages.setSnapshot(snapshot);
            List<Entry> candidates =
                ReflectionHelpers.callInstanceMethod(pages, "featuredCandidates");
            assertEquals(10, candidates.size());
            assertFalse(candidates.contains(next));
            assertFalse(candidates.contains(another));
            assertTrue(candidates.stream().allMatch(e -> e.media instanceof Movie && !e.heroSequential));
            assertEquals(10, candidates.stream().map(HeroPlaybackEligibility::identity).distinct().count());
            assertTrue(snapshot.movies.containsAll(candidates));
            assertTrue(candidates.stream().noneMatch(snapshot.continuingMovies::contains));
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void homeViewportHasEqualNeighboursSixtyPercentTeaserAndNoBackgroundDuplicate() throws Exception {
        init();
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            List<Uri> background = new ArrayList<>();
            pages.setArtworkListener(background::add);
            pages.setDiscovery(new PreviewDiscovery());
            Snapshot s = source();
            for (Entry e : s.recent)
                e.backdrop = Uri.parse("file:///fixture/backdrop" + e.key());
            pages.setSnapshot(s);
            for (int i = 0; i < 8; i++)
                PreviewPagesTest.layout(nav);
            View active = nav.findViewWithTag("semantic:featured.active");
            assertNotNull(active);
            View previous = nav.findViewWithTag("semantic:featured.previous"),
                 next = nav.findViewWithTag("semantic:featured.next");
            int[] a = new int[2], p = new int[2], n = new int[2];
            active.getLocationOnScreen(a);
            previous.getLocationOnScreen(p);
            next.getLocationOnScreen(n);
            assertEquals(a[1], p[1]);
            assertEquals(a[1], n[1]);
            assertEquals(active.getHeight(), previous.getHeight());
            assertEquals(active.getHeight(), next.getHeight());
            View home = nav.findViewWithTag("semantic:topnav.home");
            int[] homeAt = new int[2];
            home.getLocationOnScreen(homeAt);
            assertTrue(a[1] > homeAt[1] + home.getHeight());
            // 0.158.8 (HOME.md, owner 19 Nov): the hero has one button, More.
            assertNull(nav.findViewWithTag("hero:play"));
            assertNotNull(nav.findViewWithTag("hero:info"));
            assertTrue(background.stream().allMatch(Objects::isNull));
            RecyclerView list = (RecyclerView) pages.getChildAt(0);
            GridLayoutManager layout = (GridLayoutManager) list.getLayoutManager();
            ViewGroup row = (ViewGroup) layout.findViewByPosition(2);
            assertNotNull(row);
            RecyclerView rail = (RecyclerView) row.getChildAt(0);
            View card = rail.findViewHolderForAdapterPosition(0).itemView;
            int[] cardAt = new int[2];
            card.getLocationOnScreen(cardAt);
            float visible = (540 - cardAt[1]) / (float) card.getHeight();
            // 0.158: the first row peeks below the hero (HOME.md); its cards are taller with the caption box under.
            // H1 (owner's 0.158 review): the hero is exactly 1776 x 820 at 1080p, so less of the row shows.
            assertTrue("First row peeks below the hero, got " + visible, visible >= .05f && visible <= .65f);
            View second = layout.findViewByPosition(3);
            if (second != null) {
                int[] at = new int[2];
                second.getLocationOnScreen(at);
                assertTrue("No second ordinary row visible", at[1] >= 540);
            }
            assertFalse(row.getClipChildren());
            assertFalse(rail.getClipChildren());
            int[] railAt = new int[2];
            rail.getLocationOnScreen(railAt);
            assertEquals(0, railAt[0]);
            assertEquals(960, rail.getWidth());
            paintArtwork(nav);
            PreviewPagesTest.capture(nav, "foundation-home-initial");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void variableLogoProportionsKeepStableMetadataAndSingleAction() throws Exception {
        init();
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Snapshot s = source();
            s.movies.add(new Entry(new Tvshow(
                                       99, "TV fixture", null, 2, 10, 0, "/show"),
                99, 99, "Drama"));
            int baseline = -1;
            for (int[] dimensions : new int[][] {
                {
                320, 35
            }, {
                70, 85
            }, {
                140, 60
            }
            }) {
                PreviewFeaturedCard card = new PreviewFeaturedCard(
                    host.get(), s.movies, dimensions[0] == 70 ? s.movies.size() - 1 : 0, () -> {
                    }, () -> {
                    });
                host.get().setContentView(card);
                TextView title = card.findViewWithTag("semantic:featured.title");
                Bitmap logoBitmap = Bitmap.createBitmap(dimensions[0], dimensions[1], Bitmap.Config.ARGB_8888);
                logoBitmap.eraseColor(Color.WHITE);
                Drawable logo =
                    (Drawable) ReflectionHelpers.callConstructor(
                        Class.forName("com.archos.mediacenter.video.leanback.OfficialTitleArtwork$Logo"),
                        ReflectionHelpers.ClassParameter.from(Bitmap.class, logoBitmap));
                title.setForeground(logo);
                title.setTextColor(Color.TRANSPARENT);
                card.measure(View.MeasureSpec.makeMeasureSpec(904, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(340, View.MeasureSpec.EXACTLY));
                card.layout(0, 0, 904, 340);
                View meta = card.findViewWithTag("semantic:featured.metadata"),
                     plot = card.findViewWithTag("semantic:featured.synopsis"),
                     info = card.findViewWithTag("hero:info");
                assertEquals(86, title.getHeight());
                // RULES §14d: the facts line 24 px under the logo, the description 16 px under the facts (at 1080p).
                float density = card.getResources().getDisplayMetrics().density;
                if (meta.getVisibility() == View.VISIBLE) {
                    assertTrue(meta.getTop() - title.getBottom() >= Math.round(12 * density));
                    if (plot.getVisibility() == View.VISIBLE)
                        assertTrue(plot.getTop() - meta.getBottom() >= Math.round(8 * density));
                }
                assertTrue(info.getTop() >= 0);
                // RULES §14d: the text block is anchored to the foot, so the button never moves, whatever the logo.
                if (meta.getVisibility() == View.VISIBLE) {
                    if (baseline < 0)
                        baseline = info.getTop();
                    else
                        assertEquals(baseline, info.getTop());
                } else
                    assertEquals("No unverified series score reserves a metadata row", View.GONE, meta.getVisibility());
                assertNull("0.158.8: the hero's one button is More", card.findViewWithTag("hero:play"));
                PreviewPagesTest.capture(card, "foundation-home-logo-" + dimensions[0]);
            }
        } finally {
            host.pause().stop().destroy();
        }
    }

    private void paintArtwork(View v) {
        if (v instanceof ImageView)
            ((ImageView) v)
                .setImageDrawable(new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[] {
                        0xff597c93, 0xff253c54, 0xff986842
                    }));
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                paintArtwork(((ViewGroup) v).getChildAt(i));
    }

    @Test
    public void ordinaryCardArtworkPaintsPastInsetWhileAcceptedUnitStaysAligned() throws Exception {
        init();
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            host.get().setContentView(pages);
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(source());
            PreviewPagesTest.layout(pages);
            RecyclerView list = (RecyclerView) pages.getChildAt(0);
            GridLayoutManager outer = (GridLayoutManager) list.getLayoutManager();
            outer.scrollToPositionWithOffset(2, 100);
            PreviewPagesTest.layout(pages);
            RecyclerView rail = (RecyclerView) ((ViewGroup) outer.findViewByPosition(2)).getChildAt(0);
            rail.scrollBy(90, 0);
            PreviewPagesTest.layout(pages);
            for (int i = 0; i < rail.getChildCount(); i++) {
                PreviewCardPresenter.Card card =
                    (PreviewCardPresenter.Card) rail.getChildAt(i);
                card.image.setImageDrawable(new ColorDrawable(Color.MAGENTA));
            }
            View first = rail.findViewHolderForAdapterPosition(0).itemView;
            int[] at = new int[2];
            first.getLocationOnScreen(at);
            assertTrue(at[0] < 28);
            Bitmap picture = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
            pages.draw(new Canvas(picture));
            assertEquals("Card artwork crosses old x=28 parent clip", Color.MAGENTA, picture.getPixel(10, at[1] + 40));
            picture.recycle();
            PreviewPagesTest.capture(pages, "foundation-home-physical-edge");
            for (int position : new int[] {
                0, 5, 11
            }) {
                ((LinearLayoutManager) rail.getLayoutManager()).scrollToPositionWithOffset(position, 0);
                PreviewPagesTest.layout(pages);
                View item = rail.findViewHolderForAdapterPosition(position).itemView;
                assertTrue(item.requestFocus());
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200));
                assertEquals(1f, item.getScaleX(), .001f);
                View unit = ((ViewGroup) item).getChildAt(0);
                assertEquals(PreviewCardPresenter.Card.FOCUS_SCALE, unit.getScaleX(), .001f);
                assertSame(unit,
                    ((PreviewCardPresenter.Card) item)
                        .image.getParent());
                paintArtwork(rail);
                PreviewPagesTest.capture(pages, "foundation-home-focus-position-" + position);
                if (position == 11) {
                    pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
                    assertSame(item, pages.findFocus());
                }
            }
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void remoteCarouselCyclesBothDirectionsOpensSelectedDetailsAndPreservesRows() {
        init();
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            List<Object> opened = new ArrayList<>();
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> opened.add(item));
            host.get().setContentView(pages);
            pages.setDiscovery(new PreviewDiscovery());
            Snapshot source = source();
            pages.setSnapshot(source);
            for (int i = 0; i < 6; i++)
                PreviewPagesTest.layout(pages);
            RecyclerView list = (RecyclerView) pages.getChildAt(0);
            GridLayoutManager manager = (GridLayoutManager) list.getLayoutManager();
            View firstRow = manager.findViewByPosition(2);
            assertNotNull(firstRow);
            RecyclerView rail = (RecyclerView) ((ViewGroup) firstRow).getChildAt(0);
            Object rowAdapter = rail.getAdapter();
            View firstCard = rail.findViewHolderForAdapterPosition(0).itemView;
            TextView original = pages.findViewWithTag("semantic:featured.title");
            String title = original.getText().toString();
            assertEquals("Film 24", title);
            assertTrue(pages.findViewWithTag("hero:info").requestFocus());
            assertTrue(pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT)));
            pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT));
            for (int i = 0; i < 8; i++)
                PreviewPagesTest.layout(pages);
            assertEquals("Film 23", ((TextView) pages.findViewWithTag("semantic:featured.title")).getText().toString());
            assertTrue(pages.findViewWithTag("hero:info").hasFocus());
            // 0.158: More opens beside the button with Details first.
            pages.findViewWithTag("hero:info").performClick();
            android.app.Dialog more = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            assertNotNull(more);
            View details = menuLabel(more.getWindow().getDecorView(), "Details");
            assertNotNull("More lists Details", details);
            View row = details;
            while (!row.isClickable() && row.getParent() instanceof View)
                row = (View) row.getParent();
            row.performClick();
            assertSame(source.recent.get(10).media, opened.get(0));
            if (more.isShowing())
                more.dismiss();
            // 0.158.8 (one button, More): Left on More shows the previous hero, focus staying on More.
            assertTrue(pages.findViewWithTag("hero:info").requestFocus());
            assertTrue(pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)));
            pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT));
            for (int i = 0; i < 8; i++)
                PreviewPagesTest.layout(pages);
            assertTrue(pages.findViewWithTag("hero:info").hasFocus());
            assertEquals(title, ((TextView) pages.findViewWithTag("semantic:featured.title")).getText().toString());
            assertSame(rowAdapter, rail.getAdapter());
            assertSame(firstCard, rail.findViewHolderForAdapterPosition(0).itemView);
            assertTrue(pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)));
            for (int i = 0; i < 6; i++)
                PreviewPagesTest.layout(pages);
            assertTrue(firstCard.hasFocus());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void emptyHomeRemainsNavigableAndLibraryBackgroundStaysStatic() {
        init();
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            host.get().setContentView(pages);
            pages.setDiscovery(new PreviewDiscovery());
            List<Uri> artwork = new ArrayList<>();
            pages.setArtworkListener(artwork::add);
            pages.setSnapshot(new Snapshot());
            PreviewPagesTest.layout(pages);
            assertNotNull(pages.findViewWithTag("semantic:featured.active"));
            assertTrue(artwork.stream().allMatch(Objects::isNull));
            Snapshot source = source();
            source.movies.get(0).backdrop = Uri.parse("https://example.invalid/movie.jpg");
            pages.setSnapshot(source);
            PreviewPagesTest.layout(pages);
            pages.setTab(1);
            PreviewPagesTest.layout(pages);
            List<Entry> displayed =
                ReflectionHelpers.callInstanceMethod(pages, "filtered");
            assertNull("Library focus must not request scene artwork", artwork.get(artwork.size() - 1));
            pages.setTab(0);
            for (int i = 0; i < 5; i++)
                PreviewPagesTest.layout(pages);
            assertNull(artwork.get(artwork.size() - 1));
            assertNotNull(pages.findViewWithTag("semantic:featured.active"));
        } finally {
            host.pause().stop().destroy();
        }
    }

    private String heroMetrics(PreviewPages pages) {
        HeroRotationPolicy.Clock clock = ReflectionHelpers.getField(pages, "heroClock");
        return "attached=" + pages.isAttachedToWindow() + ", windowFocus=" + pages.hasWindowFocus()
            + ", shown=" + pages.isShown() + ", scroll=" + ((RecyclerView) pages.getChildAt(0)).canScrollVertically(-1)
            + ", motion=" + ValueAnimator.areAnimatorsEnabled()
            + ", elapsed=" + SystemClock.elapsedRealtime()
            + ", active=" + ReflectionHelpers.getField(clock, "active")
            + ", input=" + ReflectionHelpers.getField(clock, "inputAt")
            + ", next=" + ReflectionHelpers.getField(clock, "nextAt")
            + ", moving=" + ReflectionHelpers.getField(pages, "featuredMoving");
    }

    private int heroIndex(PreviewPages pages) {
        return ReflectionHelpers.getField(pages, "featuredIndex");
    }

    private void heroLayout(View root) {
        root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 960, 540);
        root.getViewTreeObserver().dispatchOnPreDraw();
    }

    private void beforeHeroDeadline(PreviewPages pages, View root) {
        HeroRotationPolicy.Clock clock = ReflectionHelpers.getField(pages, "heroClock");
        long input = ReflectionHelpers.getField(clock, "inputAt"),
             next = ReflectionHelpers.getField(clock, "nextAt");
        // R40: the first change one interval (8 s by default) after the last key press.
        assertEquals(8000, next - input);
        heroTime(root, Math.max(0, next - SystemClock.elapsedRealtime() - 1));
    }

    private void heroTime(View root, long millis) {
        root.getViewTreeObserver().dispatchOnPreDraw();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis));
        heroLayout(root);
    }

    @Test
    public void productionHeroClockSuspendsOnWindowLossAndDetachAndResetsOnReattachment() throws Exception {
        init();
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        okhttp3.OkHttpClient http =
            ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "HTTP");
        var old = http.interceptors();
        ReflectionHelpers.setField(http, "interceptors",
            List.<okhttp3.Interceptor>of(
                chain -> {
                    throw new IOException("Offline hero fixture");
                }));
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(source());
            heroLayout(nav);
            host.windowFocusChanged(true);
            assertTrue(pages.hasWindowFocus());
            beforeHeroDeadline(pages, nav);
            assertEquals(heroMetrics(pages), 0, heroIndex(pages));
            heroTime(nav, 400);
            assertEquals(heroMetrics(pages), 1, heroIndex(pages));
            heroTime(nav, 8000);
            assertEquals(2, heroIndex(pages));
            host.windowFocusChanged(false);
            assertFalse(pages.hasWindowFocus());
            heroTime(nav, 60000);
            assertEquals(2, heroIndex(pages));
            host.windowFocusChanged(true);
            assertTrue(pages.hasWindowFocus());
            beforeHeroDeadline(pages, nav);
            assertEquals(heroMetrics(pages), 2, heroIndex(pages));
            heroTime(nav, 400);
            assertEquals(3, heroIndex(pages));
            host.get().setContentView(new FrameLayout(host.get()));
            heroTime(nav, 60000);
            assertEquals(3, heroIndex(pages));
            host.get().setContentView(nav);
            heroLayout(nav);
            host.windowFocusChanged(true);
            assertTrue(pages.hasWindowFocus());
            beforeHeroDeadline(pages, nav);
            assertEquals(heroMetrics(pages), 3, heroIndex(pages));
            heroTime(nav, 400);
            assertEquals(4, heroIndex(pages));
        } finally {
            host.pause().stop().destroy();
            ThreadPoolExecutor io =
                ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "IO");
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (io.getActiveCount() != 0 || !io.getQueue().isEmpty()) {
                if (System.nanoTime() > end)
                    throw new AssertionError("Artwork worker did not finish");
                Thread.sleep(2);
            }
            ReflectionHelpers.setField(http, "interceptors", old);
        }
    }

    @Test
    public void actualHomeInputResetsAutomaticCadenceAndKeepsUnderlyingRowOffset() throws Exception {
        init();
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        okhttp3.OkHttpClient http =
            ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "HTTP");
        var old = http.interceptors();
        ReflectionHelpers.setField(http, "interceptors",
            List.<okhttp3.Interceptor>of(
                chain -> {
                    throw new IOException("Offline hero fixture");
                }));
        try {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(source());
            heroLayout(nav);
            host.windowFocusChanged(true);
            assertTrue(pages.hasWindowFocus());
            heroTime(nav, 20000);
            View active = nav.findViewWithTag("semantic:featured.active");
            View info = active.findViewWithTag("hero:info");
            assertTrue(info.requestFocus());
            RecyclerView list = (RecyclerView) pages.getChildAt(0);
            int offset = list.computeVerticalScrollOffset();
            // R40: the hero has been changing by itself every 8 s, so Right moves one along from where it is.
            int before = heroIndex(pages);
            nav.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            nav.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT));
            heroTime(nav, 400);
            int manual = heroIndex(pages);
            assertEquals(before + 1, manual);
            assertEquals(offset, list.computeVerticalScrollOffset());
            // R40: the next change comes one interval (8 s by default) after the press, not 30 s.
            heroTime(nav, 7000);
            assertEquals(manual, heroIndex(pages));
            heroTime(nav, 1000);
            assertEquals(heroMetrics(pages), manual + 1, heroIndex(pages));
            assertEquals(offset, list.computeVerticalScrollOffset());
        } finally {
            host.pause().stop().destroy();
            ThreadPoolExecutor io =
                ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "IO");
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (io.getActiveCount() != 0 || !io.getQueue().isEmpty()) {
                if (System.nanoTime() > end)
                    throw new AssertionError("Artwork worker did not finish");
                Thread.sleep(2);
            }
            ReflectionHelpers.setField(http, "interceptors", old);
        }
    }

    private static View menuLabel(View view, String words) {
        if (view instanceof TextView && words.equals(((TextView) view).getText().toString()))
            return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View match = menuLabel(group.getChildAt(i), words);
                if (match != null)
                    return match;
            }
        }
        return null;
    }
}
