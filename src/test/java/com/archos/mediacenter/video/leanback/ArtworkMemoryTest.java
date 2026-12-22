package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.data.ArtworkMemory;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.squareup.picasso.LruCache;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.Request;
import com.squareup.picasso.RequestHandler;
import java.time.Duration;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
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

/** 0.160.3 item 6: Home keeps the hero on screen and its two neighbours, never a whole 4K file or eight heroes. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ArtworkMemoryTest
{
    private static final long MB = 1024 * 1024;

    private final LruCache cache = new LruCache((int) (400 * MB));
    private final Set<String> asked = Collections.synchronizedSet(new HashSet<>());
    private Picasso before;

    @Before
    public void setup()
    {
        PreviewAsyncFixtures.offlineTransport();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        before = ReflectionHelpers.getStaticField(Picasso.class, "singleton");
        Picasso ours = new Picasso.Builder(RuntimeEnvironment.getApplication())
                           .memoryCache(cache)
                           .addRequestHandler(new BackdropsIn4K())
                           .build();
        ReflectionHelpers.setStaticField(Picasso.class, "singleton", ours);
    }

    @After
    public void drain() throws Exception
    {
        ReflectionHelpers.setStaticField(Picasso.class, "singleton", before);
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void theCapIsAShareOfTheAppsMemory()
    {
        assertEquals(64 * MB, ArtworkMemory.cacheBytes(512 * MB));
        assertEquals(48 * MB, ArtworkMemory.cacheBytes(384 * MB));
        assertEquals("the hero, its neighbours and the rows still fit", 36 * MB, ArtworkMemory.cacheBytes(96 * MB));
        assertEquals("never more than a library page needs", 64 * MB, ArtworkMemory.cacheBytes(4096 * MB));
    }

    @Test
    public void onlyTheHerosNeighboursAreKept()
    {
        assertTrue(ArtworkMemory.keepsHero(0, 12));
        assertTrue(ArtworkMemory.keepsHero(1, 12));
        assertTrue("its edge shows beside the next one", ArtworkMemory.keepsHero(2, 12));
        assertFalse(ArtworkMemory.keepsHero(3, 12));
        assertFalse(ArtworkMemory.keepsHero(7, 12));
        assertTrue("the one before the first", ArtworkMemory.keepsHero(11, 12));
        assertTrue(ArtworkMemory.keepsHero(0, 1));
    }

    @Test
    public void homeKeepsFiveHeroesHoweverManyWereSeen() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            LinearLayout screen = new LinearLayout(host.get());
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {});
            screen.addView(pages, new LinearLayout.LayoutParams(-1, -1));
            host.get().setContentView(screen);
            pages.setSnapshot(films(12));
            settle(screen, 30);
            for (int press = 0; press < 6; press++)
            {
                ReflectionHelpers.callInstanceMethod(pages, "changeFeatured",
                                                     ReflectionHelpers.ClassParameter.from(int.class, 1));
                settle(screen, 10);
            }
            assertTrue("the fixture's pictures were asked for: " + asked, asked.size() >= 10);
            int hero = TvLayout.heroWidth(host.get()) * TvLayout.heroHeight(host.get()) * 4;
            assertTrue("held " + cache.size() / 1024 + " KB, a hero is " + hero / 1024 + " KB: " + asked,
                       cache.size() <= 5 * hero + 2 * MB);
        }
        finally
        {
            host.pause().stop().destroy();
        }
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
            e.backdrop = Uri.parse("fixture4k://backdrop/" + i);
            s.movies.add(e);
            s.technical.add(e);
            s.featured.add(e);
        }
        return s;
    }

    private static void settle(View root, int frames) throws Exception
    {
        for (int i = 0; i < frames; i++)
        {
            PreviewPagesTest.layout(root);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100));
            Thread.sleep(20);
        }
    }

    private final class BackdropsIn4K extends RequestHandler
    {
        @Override
        public boolean canHandleRequest(Request data)
        {
            return data.uri != null && "fixture4k".equals(data.uri.getScheme());
        }

        @Override
        public Result load(Request request, int networkPolicy)
        {
            asked.add(String.valueOf(request.uri));
            return new Result(Bitmap.createBitmap(3840, 2160, Bitmap.Config.ARGB_8888), Picasso.LoadedFrom.DISK);
        }
    }
}
