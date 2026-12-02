package com.archos.mediacenter.video.leanback;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.HorizontalScrollView;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediascraper.ScraperTrailer;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/**
 * DT3 (BRIEF_0158_C item 12; owner 18 Nov, 21 Nov, 27 Nov, 2 Dec): the Details hero and its rows were cut off left and
 * right by an invisible frame. The hero and every row sat in parents narrower than themselves (the hero, 1816 px at
 * 1080p, centred in a parent 4 % in from each side; rows pulled out with negative margins), so any clip of a parent's
 * bounds cut them. Proof: on all four Details kinds, the hero and each row lie inside the bounds of every ancestor
 * (clamped to the screen for rows that run off it), and their global visible rect is their full size.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DT3DetailsEdgesTest {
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
    public void movieHeroAndRowsAreWhole() throws Exception {
        check("movie", page -> page.bind(movie()), "More Like This", "Extras");
    }

    @Test
    public void episodeHeroAndRowsAreWhole() throws Exception {
        check("episode", page -> page.bind(episode(1, 1)), "More Like This", "Extras");
    }

    @Test
    public void showHeroAndRowsAreWhole() throws Exception {
        check("show", page -> {
            page.bindShow(show(), () -> {
            });
            page.setSeason(1, episodes(1));
            page.setSeason(2, episodes(2));
        }, "Episodes", "More Like This", "Extras");
    }

    @Test
    public void seasonHeroAndRowsAreWhole() throws Exception {
        check("season", page -> page.bindSeason(show(), 2, episodes(2), () -> {
        }), "Episodes", "More Like This", "Extras");
    }

    private interface Binder {
        void bind(PreviewMoviePage page);
    }

    private void check(String kind, Binder binder, String... tabs) throws Exception {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
                }, () -> {
                }, uri -> {
                });
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(shell);
            binder.bind(page);
            page.setTags(null, extras(), Collections.emptyList());
            addRelated(page);
            PreviewPagesTest.layout(shell);
            View hero = page.findViewWithTag("semantic:details.card");
            assertNotNull(hero);
            assertWhole(kind + " hero", hero, shell, false);
            for (String tab : tabs) {
                ReflectionHelpers.callInstanceMethod(page, "showSection",
                                                     ReflectionHelpers.ClassParameter.from(String.class, tab),
                                                     ReflectionHelpers.ClassParameter.from(boolean.class, false));
                PreviewPagesTest.layout(shell);
                List<View> rows = rows(page, tab);
                assertFalse(kind + " " + tab + " has rows", rows.isEmpty());
                for (View row : rows) {
                    // Bring the row into view (it may sit below the fold on this small test screen).
                    row.requestRectangleOnScreen(new Rect(0, 0, row.getWidth(), row.getHeight()), true);
                    PreviewPagesTest.layout(shell);
                    assertWhole(kind + " " + tab + " row", row, shell, true);
                    ViewGroup cards = row instanceof HorizontalScrollView ? (ViewGroup)((ViewGroup)row).getChildAt(0)
                                                                          : (ViewGroup)row;
                    if (cards.getChildCount() > 0)
                        assertWhole(kind + " " + tab + " first card", cards.getChildAt(0), shell, true);
                }
                rows.get(0).requestRectangleOnScreen(new Rect(0, 0, rows.get(0).getWidth(), rows.get(0).getHeight()),
                                                     true);
                PreviewPagesTest.layout(shell);
                if (rows.get(0) instanceof HorizontalScrollView)
                    ((HorizontalScrollView)rows.get(0)).scrollBy(400, 0);
                else
                    rows.get(0).scrollBy(400, 0);
                PreviewPagesTest.layout(shell);
                assertWhole(kind + " " + tab + " row scrolled sideways", rows.get(0), shell, true);
                PreviewPagesTest.capture(shell, "dt3-" + kind + "-" + tab.toLowerCase().replace(' ', '-'));
            }
        } finally {
            host.pause().stop().destroy();
        }
    }

    /** The rows of the open tab: the episode rows, or the horizontal rails of More Like This and Extras. */
    private static List<View> rows(View root, String tab) {
        List<View> found = new ArrayList<>();
        collect(root, tab.equals("Episodes"), found);
        return found;
    }

    private static void collect(View view, boolean episodes, List<View> found) {
        if (view.getVisibility() != View.VISIBLE)
            return;
        String name = view.getClass().getSimpleName();
        if (episodes ? name.equals("PreviewEpisodeRow") : view instanceof HorizontalScrollView) {
            if (view.getWidth() > 0)
                found.add(view);
            return;
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                collect(((ViewGroup)view).getChildAt(i), episodes, found);
    }

    private static Rect windowRect(View view) {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        return new Rect(at[0], at[1], at[0] + view.getWidth(), at[1] + view.getHeight());
    }

    /**
     * Every ancestor's bounds hold the item's sides (clamped to the screen when the item runs off it), so no clip of a
     * parent's bounds can cut it; and Android reports its whole width as visible.
     */
    private static void assertWhole(String what, View item, View root, boolean mayRunOffScreen) {
        Rect screen = windowRect(root);
        Rect target = windowRect(item);
        assertTrue(what + " has a size", target.width() > 0 && target.height() > 0);
        if (mayRunOffScreen) {
            target.left = Math.max(target.left, screen.left);
            target.right = Math.min(target.right, screen.right);
        } else {
            assertTrue(what + " lies on the screen: " + target + " in " + screen,
                       target.left >= screen.left && target.right <= screen.right);
        }
        ViewParent parent = item.getParent();
        while (parent instanceof View) {
            View ancestor = (View)parent;
            Rect bounds = windowRect(ancestor);
            assertTrue(what + ": " + ancestor.getClass().getSimpleName() + " " + tag(ancestor) + " " + bounds
                           + " is narrower than it (" + target.left + ".." + target.right + ")",
                       bounds.left <= target.left && bounds.right >= target.right);
            if (ancestor == root)
                break;
            parent = ancestor.getParent();
        }
        Rect visible = new Rect();
        assertTrue(what + " is visible", item.getGlobalVisibleRect(visible));
        assertTrue(what + " is whole across: visible " + visible + ", expected " + target.left + ".." + target.right,
                   visible.left <= target.left && visible.right >= target.right);
    }

    private static String tag(View view) {
        return view.getTag() == null ? "" : "[" + view.getTag() + "]";
    }

    private static void addRelated(PreviewMoviePage page) throws Exception {
        Class<?> cardClass = Class.forName("com.archos.mediacenter.video.leanback.details.PreviewLandscapeCard");
        java.lang.reflect.Constructor<?> make = cardClass.getDeclaredConstructor(android.content.Context.class);
        make.setAccessible(true);
        Class<?> provider = Class.forName("com.archos.mediacenter.video.streaming.StreamingRepository$Provider");
        java.lang.reflect.Method add =
            PreviewMoviePage.class.getDeclaredMethod("addRecommendation", cardClass, provider);
        add.setAccessible(true);
        for (int i = 0; i < 8; i++) {
            View card = (View)make.newInstance(page.getContext());
            card.setTag("related:fixture:" + i);
            add.invoke(page, card, null);
        }
        ReflectionHelpers.callInstanceMethod(page, "layoutRelatedRows");
    }

    private static List<ScraperTrailer> extras() {
        List<ScraperTrailer> list = new ArrayList<>();
        String[] keys = {"abcdefghijk", "lmnopqrstuv", "wxyzabcdefg", "hijklmnopqr", "stuvwxyzabc", "defghijklmn"};
        for (String key : keys)
            list.add(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Official Trailer " + key, key, "YouTube",
                                        ""));
        return list;
    }

    private static Movie movie() {
        return new Movie(1, "/fixture/film", "A Very Long Film Title For The Edge Check", 0, "Fixture synopsis",
                         2026, 7, "", null, 100000, 0, 0, 0, false, false, false, false, 1, 1, 1920, 1080, "AAC",
                         null, null, null, 0, 1, 1000, 0);
    }

    private static Tvshow show() {
        return new Tvshow(100, "Fixture Series With A Long Name", null, 2, 16, 0, "/fixture/tv");
    }

    private static Episode episode(int season, int number) {
        long id = 100 * season + number;
        return new Episode(id, id, season, number, "Episode " + number, 1642377600000L, 0, "",
                           "An episode synopsis", "Fixture Series With A Long Name",
                           "/fixture/tv/S" + season + "E" + number, null, null, 0, 0, 0, 0, false, false, false, false,
                           1, 0, 1920, 1080, null, null, null, null, 0, 1, 2000);
    }

    private static List<Episode> episodes(int season) {
        List<Episode> list = new ArrayList<>();
        for (int n = 1; n <= 8; n++)
            list.add(episode(season, n));
        return list;
    }
}
