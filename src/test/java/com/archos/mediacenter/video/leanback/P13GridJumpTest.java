package com.archos.mediacenter.video.leanback;

import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/**
 * P13 (REVIEW_0158_12): a jump when focus moves from the toolbar to the first poster on Movies, TV Shows and the own
 * page. Proof: frame by frame after Down from the toolbar, the first poster only ever moves one way (no back and
 * forth), settles, and settles in the same place every time the move is repeated.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P13GridJumpTest {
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
            com.squareup.picasso.Picasso.get();
        } catch (IllegalStateException e) {
            com.squareup.picasso.Picasso.setSingletonInstance(
                new com.squareup.picasso.Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void firstPosterDoesNotJump() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            FrameLayout holder = new FrameLayout(host.get());
            PreviewPages movies = new PreviewPages(host.get(), (card, item) -> {
            });
            holder.addView(movies, new FrameLayout.LayoutParams(-1, -1));
            TopNavigation navigation = new TopNavigation(host.get(), holder, index -> {
            }, movies::atTop);
            host.get().setContentView(navigation);
            movies.setSnapshot(snapshot());
            movies.setTab(1);
            PreviewPagesTest.layout(navigation);
            List<String> runs = new ArrayList<>();
            Integer settled = null;
            for (int round = 0; round < 3; round++) {
                View toolbar = navigation.findViewWithTag("control:0");
                assertNotNull("the toolbar is there", toolbar);
                assertTrue(toolbar.requestFocus());
                settle(navigation);
                navigation.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
                navigation.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN));
                View poster = navigation.findFocus();
                assertNotNull("focus is on a poster", poster);
                List<Integer> path = new ArrayList<>();
                for (int frame = 0; frame < 30; frame++) {
                    frame(navigation, 16);
                    path.add(top(navigation.findFocus()));
                }
                runs.add(path.toString());
                assertOneWay("round " + round + " " + path, path);
                int end = path.get(path.size() - 1);
                assertEquals("round " + round + " settles " + path, end, (int)path.get(path.size() - 5));
                if (settled == null)
                    settled = end;
                assertEquals("round " + round + " ends where the first did: " + runs, (int)settled, end);
            }
            PreviewPagesTest.capture(navigation, "p13-first-poster-focused");
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static void assertOneWay(String what, List<Integer> path) {
        int direction = 0;
        for (int i = 1; i < path.size(); i++) {
            int step = Integer.signum(path.get(i) - path.get(i - 1));
            if (step == 0)
                continue;
            if (direction != 0 && step != direction)
                fail("the poster moves back and forth: " + what);
            direction = step;
        }
    }

    private static int top(View view) {
        View item = view;
        int[] at = new int[2];
        item.getLocationInWindow(at);
        return at[1];
    }

    private static void frame(View root, int ms) {
        root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 960, 540);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    private static void settle(View root) {
        for (int i = 0; i < 40; i++)
            frame(root, 16);
    }

    private static Snapshot snapshot() {
        Snapshot s = new Snapshot();
        for (int i = 1; i <= 24; i++) {
            Movie movie = new Movie(i, "/movie" + i, "Film " + i, i, "A synopsis.", 2024, 7, "", null, 100000, 0, 0, 0,
                                    false, false, false, false, i, i, 3840, 2160, "Atmos", null, null, null, 0, 1,
                                    1000, 0);
            Entry entry = new Entry(movie, i, 0, "Drama");
            s.movies.add(entry);
            s.recent.add(entry);
        }
        return s;
    }
}
