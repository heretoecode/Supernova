package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.view.ViewTreeObserver;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.squareup.picasso.Picasso;
import java.lang.ref.WeakReference;
import java.time.Duration;
import java.util.ArrayList;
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
 * R346 (the audit's hour of sitting still): with nothing pressed, Home kept every hero card it had ever shown, about
 * sixteen views for each change, and looked at all of them again before every picture it drew. The text block asked the
 * window to be told before each picture and never took that back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R346HeroLetsGoTest
{
    private static final int CHANGES = 24;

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

    /** How many ask to be told before each picture this window draws. */
    private static int askedBeforeEachPicture(View inWindow)
    {
        ViewTreeObserver window = inWindow.getViewTreeObserver();
        Object listeners = ReflectionHelpers.getField(window, "mOnPreDrawListeners");
        return listeners == null ? 0 : ReflectionHelpers.<Integer>callInstanceMethod(listeners, "size");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, PreviewFeaturedCard> window(PreviewPages pages)
    {
        return (Map<String, PreviewFeaturedCard>) ReflectionHelpers.getField(pages, "heroWindow");
    }

    private static int stillHeld(List<WeakReference<PreviewFeaturedCard>> cards) throws Exception
    {
        int held = 0;
        for (int go = 0; go < 20; go++)
        {
            System.gc();
            Thread.sleep(50);
            held = 0;
            for (WeakReference<PreviewFeaturedCard> card : cards)
            {
                held += card.get() == null ? 0 : 1;
            }
            if (held <= 4)
            {
                return held;
            }
        }
        return held;
    }

    @Test
    public void aHeroThatHasGoneIsForgotten() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
        host.get().setContentView(pages);
        pages.setSnapshot(films(12));
        settle(pages, 6);
        assertNotNull(pages.findViewWithTag("hero:info"));

        List<WeakReference<PreviewFeaturedCard>> shown = new ArrayList<>();
        int asked = askedBeforeEachPicture(pages);
        for (int change = 0; change < CHANGES; change++)
        {
            ReflectionHelpers.callInstanceMethod(pages, "changeFeatured", ClassParameter.from(int.class, 1),
                                                 ClassParameter.from(boolean.class, false));
            settle(pages, 8);
            shown.add(new WeakReference<>(window(pages).values().iterator().next()));
        }
        assertEquals("the window is asked no more often than at the start", asked, askedBeforeEachPicture(pages));

        int held = stillHeld(shown);
        assertTrue(held + " of " + CHANGES + " cards that have gone are still held", held <= 4);
        host.pause().stop().destroy();
    }
}
