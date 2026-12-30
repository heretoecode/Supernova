package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.time.Duration;
import java.util.Set;
import java.util.TreeSet;

/** #299: holding Right through Home's heroes; the hero keeps its size and place, whatever each title brings. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HeldHeroTest
{
    private static final int FRAME_MS = 16;

    private ActivityController<TopNavigationTest.Host> host;
    private PreviewPages pages;
    private TopNavigation shell;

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
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        pages = new PreviewPages(host.get(), (h, item) -> {
        });
        shell = new TopNavigation(host.get(), pages, i -> {
        }, pages::atTop);
        host.get().setContentView(shell);
        pages.setSnapshot(films());
        frames(60);
    }

    @After
    public void drain() throws Exception
    {
        host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
    }

    /** Titles as different as the owner's: long and short names, no description, two lines of one. */
    private static Snapshot films()
    {
        String[] names = {"Tide", "The Long Way Round the Harbour and Back Again Before the Lights Go Out", "Slow Burn"};
        String[] plots = {"", "One line.", "A made-up film with a great deal to say for itself. ".repeat(6)};
        Snapshot s = new Snapshot();
        for (int i = 1; i <= 12; i++)
        {
            Movie m = new Movie(i, "/fixture/" + i, names[i % 3] + " " + i, i, plots[i % 3], 2026, 7, "", null,
                                100000, i % 2 == 0 ? 1000 : 0, 0, 0, false, false, false, false, i, i, 1920, 1080,
                                "AAC", null, null, null, 0, 1, 1000, 0);
            Entry e = new Entry(m, i, 0, "Drama");
            e.heroEligible = true;
            s.movies.add(e);
            s.technical.add(e);
            s.recent.add(e);
            s.featured.add(e);
        }
        return s;
    }

    private void frames(int count)
    {
        for (int i = 0; i < count; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME_MS));
        }
    }

    private static int top(View view)
    {
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        return at[1];
    }

    /** The owner's recording: the page was 183 px down when Right was held, and stayed there. */
    @Test
    public void aPageLeftPartWayDownComesBackToItsTop()
    {
        RecyclerView list = ReflectionHelpers.getField(pages, "list");
        View more = pages.findViewWithTag("hero:info");
        more.requestFocus();
        frames(10);
        int home = top(pages.findViewWithTag("semantic:featured.active"));
        list.scrollBy(0, 183);
        frames(2);
        pages.dispatchKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, 0));
        frames(2);
        assertEquals(home, top(pages.findViewWithTag("semantic:featured.active")));
        frames(60);
        list.smoothScrollBy(0, 183);
        frames(3);
        pages.dispatchKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, 0));
        frames(60);
        assertEquals("a scroll on its way is stopped too", home,
                     top(pages.findViewWithTag("semantic:featured.active")));
    }

    @Test
    public void aHeldKeyGoesThroughThemAtAnEvenPace()
    {
        pages.findViewWithTag("hero:info").requestFocus();
        frames(10);
        int from = ReflectionHelpers.getField(pages, "featuredIndex");
        for (int press = 0; press <= 40; press++)
        {
            pages.dispatchKeyEvent(new KeyEvent(0, 50L * press, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, press));
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
        }
        int moved = ReflectionHelpers.<Integer>getField(pages, "featuredIndex") - from;
        assertEquals("the press, then one hero every fifth of a second for two seconds", 11, moved);
    }

    @Test
    public void theHeroKeepsItsSizeAndPlaceWhileRightIsHeld() throws Exception
    {
        View more = pages.findViewWithTag("hero:info");
        assertNotNull(more);
        assertTrue(more.requestFocus());
        frames(10);
        Set<String> places = new TreeSet<>();
        for (int press = 0; press < 40; press++)
        {
            pages.dispatchKeyEvent(new KeyEvent(0, 50L * press, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, press));
            for (int frame = 0; frame < 3; frame++)
            {
                frames(1);
                View hero = pages.findViewWithTag("semantic:featured.active");
                View button = pages.findViewWithTag("hero:info");
                places.add("top " + top(hero) + " foot " + (top(hero) + hero.getHeight()) + " More "
                               + (top(button) + button.getHeight()));
            }
        }
        assertEquals("one size, one place: " + places, 1, places.size());
        PreviewPagesTest.capture(shell, "hero-held-right");
    }
}
