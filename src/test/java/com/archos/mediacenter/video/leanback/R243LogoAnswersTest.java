package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediascraper.MovieTags;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/**
 * R243 (19 Dec report: 307 of 559 title-logo requests got no answer, 275 of them for logos held in memory): answers
 * went through the logo view's own queue, which a rebuilt or never-shown view never runs. Every request now ends
 * with an answer (logo, none, failed, cancelled). Made-up catalogue numbers, no real titles.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R243LogoAnswersTest
{
    private ActivityController<Activity> host;
    private FrameLayout page;
    private List<okhttp3.Interceptor> realInterceptors;
    private Locale previous;

    @Before
    public void setUp()
    {
        previous = Locale.getDefault();
        Locale.setDefault(Locale.US);
        for (String cache : List.of("ALIASES", "MEMORY", "PREFETCHED")) {
            LruCache<?, ?> value = ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, cache);
            value.evictAll();
        }
        for (String map : List.of("BOUND", "READY", "TRACES", "ANSWERS")) {
            Map<?, ?> value = ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, map);
            value.clear();
        }
        realInterceptors = client().interceptors();
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        host.get().getSharedPreferences("preview_title_logos", 0).edit().clear().commit();
        page = new FrameLayout(host.get());
        host.get().setContentView(page);
    }

    @After
    public void tearDown() throws Exception
    {
        settle();
        ReflectionHelpers.setField(client(), "interceptors", realInterceptors);
        host.pause().stop().destroy();
        Locale.setDefault(previous);
    }

    /** The app's one network client: its interceptors are swapped, as OfficialTitleBindingTest does. */
    private static OkHttpClient client()
    {
        return ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "HTTP");
    }

    private void settle() throws Exception
    {
        ThreadPoolExecutor io = ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "IO");
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        int quiet = 0;
        while (quiet < 3) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            quiet = io.getActiveCount() == 0 && io.getQueue().isEmpty() ? quiet + 1 : 0;
            if (System.nanoTime() > until)
                fail("the logo worker did not finish");
            Thread.sleep(5);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private Movie movie(long provider)
    {
        Movie movie = mock(Movie.class);
        MovieTags tags = new MovieTags();
        tags.setOnlineId(provider);
        when(movie.getId()).thenReturn(provider + 1000);
        when(movie.getOnlineId()).thenReturn(provider);
        when(movie.getFullScraperTags(any())).thenReturn(tags);
        return movie;
    }

    private TextView title()
    {
        TextView view = new TextView(host.get());
        view.setText("A Made Up Title");
        page.addView(view, new FrameLayout.LayoutParams(240, 80));
        view.measure(View.MeasureSpec.makeMeasureSpec(240, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(80, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 240, 80);
        return view;
    }

    private static void inMemory(String key)
    {
        Bitmap logo = Bitmap.createBitmap(24, 8, Bitmap.Config.ARGB_8888);
        logo.eraseColor(Color.RED);
        LruCache<String, Bitmap> memory = ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "MEMORY");
        memory.put(key, logo);
    }

    @Test
    public void aLogoHeldInMemoryReachesTheScreenWhenThePageIsRebuiltMidRequest() throws Exception
    {
        inMemory("movie_7101_en");
        TextView first = title();
        OfficialTitleArtwork.bind(first, movie(7101), false);
        // The page is rebuilt while the request is in flight: the old view leaves, a new one asks again.
        page.removeView(first);
        TextView rebuilt = title();
        OfficialTitleArtwork.bind(rebuilt, movie(7101), false);
        settle();
        assertNotNull("the logo is on the rebuilt page", rebuilt.getForeground());
        assertEquals(Color.TRANSPARENT, rebuilt.getCurrentTextColor());
        assertEquals("logo", OfficialTitleArtwork.answer(rebuilt));
        assertNotNull("the old view's request was answered too, not lost", OfficialTitleArtwork.answer(first));
    }

    @Test
    public void aRequestFromAViewNeverShownIsStillAnswered() throws Exception
    {
        inMemory("movie_7102_en");
        TextView neighbour = new TextView(host.get());
        OfficialTitleArtwork.bind(neighbour, movie(7102), false);
        settle();
        assertEquals("logo", OfficialTitleArtwork.answer(neighbour));
        assertNotNull(neighbour.getForeground());
    }

    @Test
    public void twoRequestsForTheSameLogoBothGetIt() throws Exception
    {
        inMemory("movie_7103_en");
        TextView hero = title();
        TextView details = title();
        OfficialTitleArtwork.bind(hero, movie(7103), false);
        OfficialTitleArtwork.bind(details, movie(7103), false);
        settle();
        assertEquals("logo", OfficialTitleArtwork.answer(hero));
        assertEquals("logo", OfficialTitleArtwork.answer(details));
        assertNotNull(hero.getForeground());
        assertNotNull(details.getForeground());
    }

    @Test
    public void aTitleWithNoLogoRecordsNoneAndIsNotAskedAgain() throws Exception
    {
        AtomicInteger asked = new AtomicInteger();
        ReflectionHelpers.setField(client(), "interceptors", List.<okhttp3.Interceptor>of(chain -> {
            asked.incrementAndGet();
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200)
                .message("OK")
                .body(ResponseBody.create(MediaType.parse("application/json"), "{\"id\":7104,\"logos\":[]}"))
                .build();
        }));
        TextView first = title();
        OfficialTitleArtwork.bind(first, movie(7104), false);
        settle();
        assertEquals("none", OfficialTitleArtwork.answer(first));
        assertEquals("TMDB asked once", 1, asked.get());
        assertEquals("the text title shows", null, first.getForeground());
        TextView again = title();
        OfficialTitleArtwork.bind(again, movie(7104), false);
        settle();
        assertEquals("none", OfficialTitleArtwork.answer(again));
        assertEquals("not asked again", 1, asked.get());
    }
}
