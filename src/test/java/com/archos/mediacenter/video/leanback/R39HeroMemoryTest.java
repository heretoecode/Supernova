package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.squareup.picasso.Picasso;
import java.time.Duration;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/**
 * R39 (owner, 10 Dec): Home left alone leaked about 11 MB of native memory per hero change, until Android closed the
 * app. Each change made two new full-size snapshot bitmaps for the cross-fade and cards leaving the hero's window kept
 * their pictures. The hero now reuses one pair of snapshots, drops the pictures of cards that leave, and decodes its
 * artwork at its own size. Over 60 automatic changes and 60 Left/Right presses on More, the hero never holds more
 * than its pair, every card that left has let go of its pictures, and focus stays on More.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R39HeroMemoryTest
{
    @Before
    public void setup()
    {
        PreviewAsyncFixtures.offlineTransport();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException ignored)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    private static Snapshot films(int count)
    {
        Snapshot s = new Snapshot();
        for (int i = 1; i <= count; i++)
        {
            Movie m = new Movie(i, "/fixture/" + i, "Film " + i, i, "Fixture synopsis", 2026, 7, "", null, 100000, 0,
                                0, 0, false, false, false, false, i, i, 1920, 1080, "AAC", null, null, null, 0, 1,
                                1000, 0);
            Entry e = new Entry(m, i, 0, "Drama");
            e.heroEligible = true;
            s.movies.add(e);
            s.technical.add(e);
            s.recent.add(e);
            s.featured.add(e);
        }
        return s;
    }

    private static void settle(View root, int frames)
    {
        for (int i = 0; i < frames; i++)
        {
            PreviewPagesTest.layout(root);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100));
        }
    }

    private static Bitmap[] snapshots(PreviewPages pages)
    {
        return ((Bitmap[]) ReflectionHelpers.getField(pages.heroChange, "pictures")).clone();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, PreviewFeaturedCard> window(PreviewPages pages)
    {
        return (Map<String, PreviewFeaturedCard>) ReflectionHelpers.getField(pages, "heroWindow");
    }

    private static void pictures(View v, List<ImageView> into)
    {
        if (v instanceof ImageView)
            into.add((ImageView) v);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                pictures(((ViewGroup) v).getChildAt(i), into);
    }

    /** Checks the hero after one change and remembers every card it has made, to see the ones that left. */
    private static void check(PreviewPages pages, Bitmap[] first, Map<PreviewFeaturedCard, Boolean> seen, String when)
    {
        Bitmap[] now = snapshots(pages);
        for (int i = 0; i < now.length; i++)
            if (first[i] != null)
                assertSame(when + ": the hero draws each change into the same snapshot " + i, first[i], now[i]);
        assertTrue(when + ": two snapshots at most", pages.heroChange.held() <= 2);
        Map<String, PreviewFeaturedCard> cards = window(pages);
        assertTrue(when + ": three cards at most in the window", cards.size() <= 3);
        for (PreviewFeaturedCard card : cards.values())
            seen.put(card, Boolean.TRUE);
        for (PreviewFeaturedCard card : seen.keySet())
        {
            if (cards.containsValue(card))
                continue;
            List<ImageView> images = new ArrayList<>();
            pictures(card, images);
            for (ImageView image : images)
                assertNull(when + ": a card that left the window let go of its pictures", image.getDrawable());
        }
    }

    @Test
    public void sixtyChangesAndSixtyPressesKeepOnePairOfSnapshotsAndFocusOnMore() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            LinearLayout screen = new LinearLayout(host.get());
            screen.setOrientation(LinearLayout.VERTICAL);
            TextView home = new TextView(host.get());
            home.setText("Home");
            home.setTag("topnav.home");
            home.setFocusable(true);
            screen.addView(home, new LinearLayout.LayoutParams(-2, 48));
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
            screen.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1f));
            host.get().setContentView(screen);
            pages.setSnapshot(films(12));
            settle(screen, 6);
            View info = pages.findViewWithTag("hero:info");
            assertNotNull(info);
            assertTrue(info.requestFocus());
            Map<PreviewFeaturedCard, Boolean> seen = new IdentityHashMap<>();
            Bitmap[] first = null;
            for (int change = 0; change < 60; change++)
            {
                ReflectionHelpers.callInstanceMethod(pages, "changeFeatured", ClassParameter.from(int.class, 1),
                                                     ClassParameter.from(boolean.class, false));
                // Half the changes land while the last cross-fade is still running.
                settle(screen, change % 2 == 0 ? 2 : 8);
                if (first == null)
                    first = snapshots(pages);
                check(pages, first, seen, "automatic change " + (change + 1));
                assertEquals("focus stays on More", "hero:info", screen.findFocus().getTag());
            }
            assertEquals("the cross-fade drew into a snapshot", 2, pages.heroChange.held());
            int[] keys = {KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT};
            for (int press = 0; press < 60; press++)
            {
                int key = keys[(press / 5) % 2];
                pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
                settle(screen, press % 3 == 0 ? 1 : 7);
                check(pages, first, seen, "press " + (press + 1));
                View focused = screen.findFocus();
                assertNotNull("focus is somewhere", focused);
                assertEquals("focus stays on More", "hero:info", focused.getTag());
            }
            settle(screen, 10);
            assertEquals("no fade is left over the hero", 0, overlayCount(pages));
            assertTrue("cards came and went", seen.size() > 3);
            PreviewPagesTest.capture(pages, "r39-hero-after-120-changes");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static int overlayCount(PreviewPages pages)
    {
        View info = pages.findViewWithTag("hero:info");
        View hero = info;
        while (hero != null && !(hero.getParent() instanceof androidx.recyclerview.widget.RecyclerView))
            hero = (View) hero.getParent();
        assertNotNull(hero);
        android.view.ViewGroupOverlay overlay = ((ViewGroup) hero).getOverlay();
        Object host = ReflectionHelpers.getField(overlay, "mOverlayViewGroup");
        Object drawables = ReflectionHelpers.getField(host, "mDrawables");
        return drawables == null ? 0 : ((java.util.Collection<?>) drawables).size();
    }
}
