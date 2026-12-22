package com.archos.mediacenter.video.leanback.screensaver;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Order;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Title;
import com.squareup.picasso.Callback;
import com.squareup.picasso.Picasso;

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
import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The screensaver on screen (`screensaver-v2/tv/02`): the pictures, their fades, the words and the clock. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreensaverViewTest
{
    private static final long EVERY = 20000;
    private static Bitmap painted;
    private final List<Title> asked = new ArrayList<>();
    private final List<Callback> open = new ArrayList<>();
    private ScreensaverView.Pictures real;
    private Activity activity;
    private ScreensaverView view;
    /** "yes": pictures come at once. "no": none can be read. "wait": the test answers. */
    private String answer = "yes";

    @Before
    public void setup()
    {
        Application app = RuntimeEnvironment.getApplication();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException absent)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
        // The drift never ends, so frames follow the test's clock instead of moving it on: ten a second will do.
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(100));
        real = ScreensaverView.pictures;
        ScreensaverView.pictures = (into, title, width, height, done) -> {
            asked.add(title);
            if (answer.equals("wait"))
            {
                open.add(done);
                return;
            }
            if (answer.equals("no"))
            {
                done.onError(new java.io.FileNotFoundException("made up"));
                return;
            }
            into.setImageBitmap(picture(width, height));
            done.onSuccess();
        };
        activity = Robolectric.buildActivity(Activity.class).setup().get();
    }

    @After
    public void close()
    {
        ScreensaverView.pictures = real;
        if (view != null)
        {
            view.stop();
        }
    }

    /** A warm light on a dark wall, like the approved frame's; painted once, for it takes longer than the rest. */
    private static Bitmap picture(int width, int height)
    {
        if (painted == null || painted.getWidth() != width || painted.getHeight() != height)
        {
            painted = paint(width, height);
        }
        return painted;
    }

    private static Bitmap paint(int width, int height)
    {
        Bitmap made = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Paint paint = new Paint();
        paint.setShader(new RadialGradient(width * .62f, height * .38f, width * .7f,
                                           new int[] {0xFF9C8560, 0xFF5E4C36, 0xFF17120D}, null,
                                           Shader.TileMode.CLAMP));
        new Canvas(made).drawRect(0, 0, width, height, paint);
        return made;
    }

    private void show(boolean words, Title... titles)
    {
        view = new ScreensaverView(activity, words, EVERY);
        activity.setContentView(view);
        layout();
        view.start(new Order(Arrays.asList(titles), new Random(4)));
        idle(ScreensaverView.FADE_MS + 200);
    }

    private void layout()
    {
        view.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 1920, 1080);
    }

    private void idle(long ms)
    {
        // In steps of a frame: what one step posts is due in the next.
        for (long left = ms; left > 0; left -= 100)
        {
            ShadowLooper.idleMainLooper(Math.min(left, 100), java.util.concurrent.TimeUnit.MILLISECONDS);
        }
        layout();
    }

    static View words(View from, String words)
    {
        if (from instanceof TextView && words.contentEquals(((TextView) from).getText()))
        {
            return from;
        }
        if (from instanceof ViewGroup)
        {
            for (int i = 0; i < ((ViewGroup) from).getChildCount(); i++)
            {
                View found = words(((ViewGroup) from).getChildAt(i), words);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }

    private static Title made(String name, String facts)
    {
        return ScreensaverTest.title(name, facts);
    }

    private ImageView pictureOf(Title title)
    {
        ViewGroup pictures = (ViewGroup) view.getChildAt(0);
        for (int i = 0; i < pictures.getChildCount(); i++)
        {
            if (pictures.getChildAt(i).getTag() == title)
            {
                return (ImageView) pictures.getChildAt(i);
            }
        }
        return null;
    }

    private static float shownAlpha(View words)
    {
        return ((View) words.getParent()).getAlpha();
    }

    @Test
    public void oneBackdropWithItsNameFactsAndTheClock() throws Exception
    {
        show(true, made("Slow Harbour", "TV show · 2022"));
        assertEquals(1, view.shown);
        TextView name = (TextView) words(view, "Slow Harbour");
        TextView facts = (TextView) words(view, "TV show · 2022");
        View clock = view.findViewById(com.archos.mediacenter.video.R.id.clock);
        assertEquals(View.VISIBLE, clock.getVisibility());
        assertTrue("The name is above its facts", name.getBottom() <= facts.getTop());
        assertEquals("One left edge", name.getLeft(), facts.getLeft());
        assertTrue("The clock is at the bottom right", clock.getLeft() > 1600 && clock.getTop() > 900);
        assertTrue("The clock is off the TV's edge", clock.getRight() <= 1920 - 48 && clock.getBottom() <= 1080 - 40);
        save("screensaver-02");
    }

    @Test
    public void theNextPictureFadesInOverTheLastWhileItDrifts()
    {
        Title one = made("Slow Harbour", "TV show · 2022");
        Title two = made("The Quiet Coast", "Movie · 2019");
        show(true, one, two);
        Title first = view.current();
        Title second = first == one ? two : one;
        assertEquals("The next one is made ready behind it", Arrays.asList(first, second), asked);
        float before = pictureOf(first).getTranslationX();
        idle(EVERY / 2);
        assertNotSame("It drifts", before, pictureOf(first).getTranslationX());
        assertTrue("No edge of the TV shows through", covers(pictureOf(first)));
        assertEquals(0f, pictureOf(second).getAlpha(), 0f);
        idle(EVERY / 2 - ScreensaverView.FADE_MS - 200);
        idle(ScreensaverView.FADE_MS / 2);
        assertSame(second, view.current());
        ViewGroup pictures = (ViewGroup) view.getChildAt(0);
        assertSame("It comes in over the last one", pictureOf(second), pictures.getChildAt(1));
        assertEquals("The last one stays whole behind it", 1f, pictureOf(first).getAlpha(), 0f);
        assertTrue("Part way", pictureOf(second).getAlpha() > 0f && pictureOf(second).getAlpha() < 1f);
        idle(ScreensaverView.FADE_MS);
        assertEquals(1f, pictureOf(second).getAlpha(), 0f);
        assertEquals("Its words are the ones shown", 1f, shownAlpha(words(view, second.name)), 0f);
        assertEquals(2, view.shown);
    }

    private static boolean covers(View picture)
    {
        float hidden = (picture.getScaleX() - 1) * 1920 / 2;
        return hidden >= Math.abs(picture.getTranslationX());
    }

    @Test
    public void picturesThatCannotBeReadAreNotWaitedFor()
    {
        answer = "no";
        show(true, made("A", ""), made("B", ""), made("C", ""));
        assertNull("Nothing half-drawn", view.current());
        assertEquals("A few tries, then a rest", ScreensaverView.TRIES, asked.size());
        assertEquals(ScreensaverView.TRIES, view.missed);
        answer = "yes";
        idle(EVERY);
        assertNotNull("The drive is back: a picture at the next turn", view.current());
    }

    @Test
    public void aSlowPictureComesWhenItIsReadyNotBefore()
    {
        show(true, made("A", ""), made("B", ""));
        Title first = view.current();
        answer = "wait";
        idle(EVERY + ScreensaverView.FADE_MS + 200);
        Title second = view.current();
        assertNotSame(first, second);
        idle(EVERY * 3);
        assertSame("The one on screen stays", second, view.current());
        open.get(open.size() - 1).onSuccess();
        assertNotSame("It changes at once", second, view.current());
    }

    @Test
    public void emptyLibraryIsBlackWithTheClock()
    {
        show(true);
        assertNull(view.current());
        assertEquals(0, asked.size());
        assertEquals(View.VISIBLE, view.findViewById(com.archos.mediacenter.video.R.id.clock).getVisibility());
        idle(EVERY * 2);
        assertEquals(0, view.shown);
    }

    @Test
    public void withoutTheTitleAndClockOnlyThePictureShows()
    {
        show(false, made("Slow Harbour", "TV show · 2022"));
        assertEquals(1, view.shown);
        assertEquals(View.GONE, view.findViewById(com.archos.mediacenter.video.R.id.clock).getVisibility());
        assertEquals(View.GONE, view.findViewWithTag("semantic:screensaver.shade").getVisibility());
        assertNull(words(view, "Slow Harbour"));
    }

    @Test
    public void theWordsAndTheClockNeverStayInOnePlace()
    {
        show(true, made("A", ""), made("B", ""), made("C", ""));
        View clock = view.findViewById(com.archos.mediacenter.video.R.id.clock);
        List<String> places = new ArrayList<>();
        for (int i = 0; i < 9; i++)
        {
            places.add(clock.getTranslationX() + "," + clock.getTranslationY());
            idle(EVERY);
        }
        assertEquals("Nine places in nine pictures", 9, new java.util.HashSet<>(places).size());
    }

    @Test
    public void nothingGoesOnAfterItEnds()
    {
        show(true, made("A", ""), made("B", ""));
        view.stop();
        int before = asked.size();
        int shown = view.shown;
        idle(EVERY * 3);
        assertEquals(before, asked.size());
        assertEquals(shown, view.shown);
        for (ImageView picture : List.of(pictureOf(asked.get(0)), pictureOf(asked.get(1))))
        {
            assertNull("The pictures are let go", picture.getDrawable());
        }
    }

    @Test
    public void androidsServiceShowsItAndAnyKeyEndsIt() throws Exception
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication());
        prefs.edit().putBoolean(Screensaver.WORDS, true).commit();
        PreviewLibraryLoader.Snapshot nothing = PreviewLibraryLoader.memoryCache();
        assertNull("No library in this test", nothing);
        SupernovaDream dream = Robolectric.buildService(SupernovaDream.class).create().get();
        ReflectionHelpers.setField(android.service.dreams.DreamService.class, dream, "mWindow", activity.getWindow());
        dream.onAttachedToWindow();
        assertFalse("Any key ends it: Android does that for one that takes no keys", dream.isInteractive());
        assertTrue(dream.isFullscreen());
        dream.onDreamingStarted();
        ScreensaverView shown = ReflectionHelpers.getField(dream, "view");
        assertNotNull(shown);
        dream.onDreamingStopped();
        dream.onDetachedFromWindow();
        assertNull(ReflectionHelpers.getField(dream, "view"));
    }

    @Test
    public void onlyAndroidMayStartTheService()
    {
        String manifest = read("AndroidManifest.xml");
        int at = manifest.indexOf(".leanback.screensaver.SupernovaDream");
        String service = manifest.substring(at, manifest.indexOf("</service>", at));
        assertTrue(service, service.contains("android.permission.BIND_DREAM_SERVICE"));
        assertTrue(service, service.contains("android.service.dreams.DreamService"));
        assertTrue(service, service.contains("android:exported=\"true\""));
    }

    private static String read(String file)
    {
        try
        {
            return new String(java.nio.file.Files.readAllBytes(new File(file).toPath()),
                              java.nio.charset.StandardCharsets.UTF_8);
        }
        catch (java.io.IOException missing)
        {
            throw new java.io.UncheckedIOException(missing);
        }
    }

    private void save(String name) throws Exception
    {
        Bitmap bitmap = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        File file = new File("build/reports/preview-ui/" + name + ".png");
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file))
        {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
