package com.archos.mediacenter.video.leanback;

import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediascraper.ScraperTrailer;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/**
 * P44 (owner approved, 30 Nov 2026): an automatic focus walker. From every focusable item on a page it presses Up,
 * Down, Left and Right, and fails if focus is ever lost (nothing focused) after a press. First pages: Details and the
 * own library page; more pages join as their fixtures allow.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P44FocusWalkerTest {
    private static final int[] KEYS = {KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                                       KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT};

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
    public void detailsNeverLosesFocus() throws Exception {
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
            page.bind(new Movie(1, "/fixture/film", "Focus Walk Film", 0, "Synopsis", 2026, 7, "", null, 100000, 0,
                                0, 0, false, false, false, false, 1, 1, 1920, 1080, "AAC", null, null, null, 0, 1,
                                1000, 0));
            page.setTags(null, Collections.singletonList(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER,
                                                                            "Trailer", "abcdefghijk", "YouTube",
                                                                            "")),
                         Collections.emptyList());
            walk(shell, "details");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void ownLibraryPageNeverLosesFocus() throws Exception {
        CustomLibraryPage saved = new CustomLibraryPage();
        saved.name = "Documentaries";
        assertTrue(saved.save(RuntimeEnvironment.getApplication()));
        var host = Robolectric.buildActivity(CustomLibraryActivity.class).setup().visible();
        try {
            walk(host.get().findViewById(android.R.id.content), "own page");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void moviesPageNeverLosesFocus() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            android.widget.FrameLayout holder = new android.widget.FrameLayout(host.get());
            PreviewPages movies = new PreviewPages(host.get(), (card, item) -> {
            });
            holder.addView(movies, new android.widget.FrameLayout.LayoutParams(-1, -1));
            TopNavigation navigation = new TopNavigation(host.get(), holder, index -> {
            }, movies::atTop);
            host.get().setContentView(navigation);
            movies.setTab(1);
            walk(navigation, "movies");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void homePageNeverLosesFocus() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewPages home = new PreviewPages(host.get(), (card, item) -> {
            });
            TopNavigation navigation = new TopNavigation(host.get(), home, home::setTab, home::atTop);
            host.get().setContentView(navigation);
            home.setDiscovery(new PreviewDiscovery());
            PreviewLibraryLoader.Snapshot snapshot = new PreviewLibraryLoader.Snapshot();
            for (int i = 1; i <= 12; i++) {
                Movie movie = new Movie(i, "/movie" + i, "Film " + i, i, "A synopsis.", 2024, 7, "", null, 100000,
                                        i == 1 ? 10000 : 0, 0, 0, false, false, false, false, i, i, 1920, 1080, "AAC",
                                        null, null, null, 0, 1, 1000, 0);
                PreviewLibraryLoader.Entry entry = new PreviewLibraryLoader.Entry(movie, i, 0, "Drama");
                snapshot.movies.add(entry);
                snapshot.recent.add(entry);
                if (i == 1)
                    snapshot.continuingMovies.add(entry);
            }
            home.setSnapshot(snapshot);
            home.setTab(0);
            walk(navigation, "home");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void filesPageNeverLosesFocus() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            com.archos.mediacenter.video.leanback.files.FilesPage files =
                new com.archos.mediacenter.video.leanback.files.FilesPage(host.get());
            host.get().setContentView(files);
            files.update(com.archos.mediacenter.video.leanback.files.LibraryCareCounts.count(
                             Collections.emptyList(), false, video -> false), 1808, System.currentTimeMillis(), false);
            walk(files, "files");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void searchPageNeverLosesFocus() throws Exception {
        var host = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class).setup().visible();
        try {
            com.archos.mediacenter.video.leanback.search.PreviewSearch search =
                new com.archos.mediacenter.video.leanback.search.PreviewSearch(host.get(), 0, null);
            host.get().setContentView(search);
            walk(search, "search");
        } finally {
            host.pause().stop().destroy();
        }
    }

    /** Every focusable item, every direction: after each press something still has focus. */
    public static void walk(View root, String page) throws Exception {
        PreviewPagesTest.layout(root);
        List<View> stops = new ArrayList<>();
        collect(root, stops);
        assertFalse(page + " has something to focus", stops.isEmpty());
        int pressed = 0;
        for (View stop : stops) {
            for (int key : KEYS) {
                if (!stop.isShown() || !stop.requestFocus())
                    continue;
                PreviewPagesTest.layout(root);
                root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
                PreviewPagesTest.layout(root);
                assertNotNull(page + ": focus lost after " + KeyEvent.keyCodeToString(key) + " from "
                                  + describe(stop),
                              root.findFocus());
                pressed++;
            }
        }
        assertTrue(page + ": the walker pressed keys", pressed > 0);
    }

    private static void collect(View view, List<View> stops) {
        if (view.getVisibility() != View.VISIBLE)
            return;
        if (view.isFocusable() && view.isEnabled())
            stops.add(view);
        if (view instanceof ViewGroup
            && ((ViewGroup)view).getDescendantFocusability() != ViewGroup.FOCUS_BLOCK_DESCENDANTS)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                collect(((ViewGroup)view).getChildAt(i), stops);
    }

    private static String describe(View view) {
        Object tag = view.getTag();
        CharSequence words = view.getContentDescription();
        return view.getClass().getSimpleName() + (tag == null ? "" : " [" + tag + "]")
            + (words == null ? "" : " \"" + words + "\"");
    }
}
