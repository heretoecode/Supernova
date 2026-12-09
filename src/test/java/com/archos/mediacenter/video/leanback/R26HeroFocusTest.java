package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.squareup.picasso.Picasso;
import java.time.Duration;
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

/**
 * R26 (owner, 7 Dec 12:09): on the Home hero's More, Left or Right changed the hero and then focus dropped to Home in
 * the top bar. The rebind removed the card holding the focused More and Android gave focus to the first focusable view
 * on screen. Now the page holds focus while the card is swapped and the new card's More takes it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R26HeroFocusTest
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

    @Test
    public void leftAndRightOnMoreKeepFocusOnMore() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            LinearLayout screen = new LinearLayout(host.get());
            screen.setOrientation(LinearLayout.VERTICAL);
            // A focusable top bar item first on screen, where Android sends lost focus.
            TextView home = new TextView(host.get());
            home.setText("Home");
            home.setTag("topnav.home");
            home.setFocusable(true);
            screen.addView(home, new LinearLayout.LayoutParams(-2, 48));
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
            screen.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1f));
            host.get().setContentView(screen);
            pages.setSnapshot(films(8));
            settle(screen, 6);
            View info = pages.findViewWithTag("hero:info");
            assertNotNull(info);
            assertTrue(info.requestFocus());
            int[] keys = {KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT};
            for (int key : keys)
                for (int press = 0; press < 5; press++)
                {
                    int before = (int) ReflectionHelpers.getField(pages, "featuredIndex");
                    pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                    pages.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
                    // The cross-fade and the 0.1-0.5 s in which the owner saw focus drop.
                    settle(screen, 8);
                    assertNotEquals("the hero changed", before, (int) ReflectionHelpers.getField(pages,
                                                                                                "featuredIndex"));
                    View focused = screen.findFocus();
                    assertNotNull("focus is somewhere", focused);
                    assertEquals("focus stays on More", "hero:info", focused.getTag());
                }
            PreviewPagesTest.capture(pages, "r26-hero-focus-after-presses");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void focusTakenFromAViewThatLeftTheScreenIsLost()
    {
        assertTrue(Diagnostics.focusLost(false, false));
        assertTrue(Diagnostics.focusLost(true, false));
        assertEquals(false, Diagnostics.focusLost(true, true));
    }
}
