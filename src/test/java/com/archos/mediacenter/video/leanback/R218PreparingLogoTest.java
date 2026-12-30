package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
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
 * R218 (owner, 18 Dec: Preparing playback never showed a title logo; all 14 showings logged logo false): its
 * cache-only read queued behind Home's logo downloads and missed its 300 ms. Made-up catalogue numbers.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R218PreparingLogoTest
{
    private ActivityController<Activity> host;
    private FrameLayout page;
    private List<okhttp3.Interceptor> realInterceptors;
    private Locale previous;
    private final CountDownLatch release = new CountDownLatch(1);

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
        release.countDown();
        drain("IO");
        drain("CACHE");
        ReflectionHelpers.setField(client(), "interceptors", realInterceptors);
        host.pause().stop().destroy();
        Locale.setDefault(previous);
    }

    @Test
    public void aLogoOnDiskIsShownWithinTheWaitWhileHomesDownloadsAreBusy() throws Exception
    {
        onDisk("tv_7201_en");
        busyDownloads();
        TextView title = title();
        AtomicInteger settled = new AtomicInteger();
        OfficialTitleArtwork.bindCatalogue(title, "tv/7201", settled::incrementAndGet);
        long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(300);
        while (title.getForeground() == null && System.nanoTime() < until) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(5);
        }
        assertNotNull("the logo is drawn inside Preparing playback's 300 ms", title.getForeground());
        assertEquals(Color.TRANSPARENT, title.getCurrentTextColor());
        assertEquals(1, settled.get());
    }

    @Test
    public void aLogoNotKeptYetIsFetchedForNextTime() throws Exception
    {
        AtomicInteger asked = new AtomicInteger();
        ReflectionHelpers.setField(client(), "interceptors", List.<okhttp3.Interceptor>of(chain -> {
            if (chain.request().url().encodedPath().endsWith("/tv/7202/images"))
                asked.incrementAndGet();
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200)
                .message("OK")
                .body(ResponseBody.create("{\"id\":7202,\"logos\":[]}", MediaType.get("application/json")))
                .build();
        }));
        TextView title = title();
        OfficialTitleArtwork.bindCatalogue(title, "tv/7202", null);
        drain("CACHE");
        drain("IO");
        assertEquals("Preparing playback's miss asks TMDB once, for the player and the next play", 1, asked.get());
        assertTrue(title.getForeground() == null);
    }

    /** #294: a logo not kept yet showed the plain name for the whole wait; now its place waits, empty. */
    @Test
    public void theNameNeverStandsInForALogoStillOnItsWay() throws Exception
    {
        Bitmap logo = Bitmap.createBitmap(48, 16, Bitmap.Config.ARGB_8888);
        logo.eraseColor(Color.BLUE);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        logo.compress(Bitmap.CompressFormat.PNG, 100, bytes);
        ReflectionHelpers.setField(client(), "interceptors", List.<okhttp3.Interceptor>of(chain -> {
            boolean list = chain.request().url().encodedPath().endsWith("/images");
            try {
                release.await(60, TimeUnit.SECONDS);
            } catch (InterruptedException stopped) {
                throw new java.io.IOException(stopped);
            }
            ResponseBody body = list
                ? ResponseBody.create("{\"id\":7203,\"logos\":[{\"file_path\":\"/made-up.png\","
                                          + "\"iso_639_1\":\"en\"}]}", MediaType.get("application/json"))
                : ResponseBody.create(bytes.toByteArray(), MediaType.get("image/png"));
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200)
                .message("OK").body(body).build();
        }));
        TextView title = title();
        AtomicInteger settled = new AtomicInteger();
        OfficialTitleArtwork.quietWhileLoading(title);
        OfficialTitleArtwork.bindCatalogue(title, "tv/7203", settled::incrementAndGet);
        for (int i = 0; i < 20; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals("no plain name while the logo is on its way", Color.TRANSPARENT,
                         title.getCurrentTextColor());
            Thread.sleep(10);
        }
        assertEquals("still waited for", 0, settled.get());
        release.countDown();
        drain("CACHE");
        drain("IO");
        assertNotNull("the logo, as soon as it comes", title.getForeground());
        assertEquals(1, settled.get());
    }

    private void busyDownloads()
    {
        ExecutorService io = ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, "IO");
        for (int i = 0; i < 2; i++)
            io.execute(() -> {
                try {
                    release.await(60, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                }
            });
    }

    private void onDisk(String name) throws Exception
    {
        File directory = new File(host.get().getCacheDir(), "official-title-artwork");
        directory.mkdirs();
        Bitmap logo = Bitmap.createBitmap(48, 16, Bitmap.Config.ARGB_8888);
        logo.eraseColor(Color.RED);
        try (FileOutputStream out = new FileOutputStream(new File(directory, name + ".png"))) {
            logo.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private TextView title()
    {
        TextView view = new TextView(host.get());
        view.setText("A Made Up Show");
        page.addView(view, new FrameLayout.LayoutParams(240, 80));
        view.measure(View.MeasureSpec.makeMeasureSpec(240, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(80, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 240, 80);
        return view;
    }

    private static OkHttpClient client()
    {
        return OfficialTitleArtwork.Web.HTTP;
    }

    private static void drain(String name) throws Exception
    {
        ThreadPoolExecutor pool = ReflectionHelpers.getStaticField(OfficialTitleArtwork.class, name);
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
        int quiet = 0;
        while (quiet < 3) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            quiet = pool.getActiveCount() == 0 && pool.getQueue().isEmpty() ? quiet + 1 : 0;
            if (System.nanoTime() > until)
                fail("the logo worker " + name + " did not finish");
            Thread.sleep(5);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
}
