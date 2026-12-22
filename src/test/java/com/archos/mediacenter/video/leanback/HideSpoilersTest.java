package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Settings › Library › Hide spoilers (approved 27 Nov, `settings-v3/tv/07`; 0.160.2). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HideSpoilersTest
{
    private static final String STORY = "The two brothers finally meet at the lighthouse.";
    private Context context;

    @Before
    public void setUp()
    {
        context = RuntimeEnvironment.getApplication();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException first)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(context).build());
        }
        turn(true);
    }

    private void turn(boolean on)
    {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean(HideSpoilers.KEY, on).commit();
    }

    private static Episode episode(int resume, boolean watched)
    {
        return new Episode(1, 1, 1, 3, "The Lighthouse", 1642377600000L, 0, "", STORY, "Harbour Lane",
                           "/fixture/tv/S1E3.mkv", Uri.parse("file:///fixture/still.jpg"), null, 3_000_000, resume, 0,
                           0, watched, false, false, false, 1, 0, 1920, 1080, null, null, null, null, 0, 1, 2000);
    }

    @Test
    public void onlyAnEpisodeYouHaveNotStartedIsHidden()
    {
        assertTrue(HideSpoilers.hides(context, episode(0, false)));
        assertFalse("part-way through", HideSpoilers.hides(context, episode(600_000, false)));
        assertFalse("watched", HideSpoilers.hides(context, episode(0, true)));
        assertFalse("a film", HideSpoilers.hides(context, Mockito.mock(Movie.class)));
        assertFalse("a show", HideSpoilers.hides(context, Mockito.mock(Tvshow.class)));
        turn(false);
        assertFalse("off, as it is to begin with", HideSpoilers.hides(context, episode(0, false)));
    }

    @Test
    public void theDescriptionSaysItIsHidden()
    {
        assertEquals(HideSpoilers.HIDDEN, HideSpoilers.description(context, episode(0, false), STORY));
        assertEquals("nothing to hide", "", HideSpoilers.description(context, episode(0, false), ""));
        assertEquals(STORY, HideSpoilers.description(context, episode(600_000, false), STORY));
        turn(false);
        assertEquals(STORY, HideSpoilers.description(context, episode(0, false), STORY));
    }

    /** The episode's own page, off and then on. */
    @Test
    public void theEpisodesPageHidesItsStory() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup();
        try
        {
            for (boolean on : new boolean[] {false, true})
            {
                turn(on);
                PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> { }, () -> { },
                                                             uri -> { });
                TopNavigation shell = new TopNavigation(host.get(), page, i -> { }, () -> page.getScrollY() == 0);
                host.get().setContentView(shell);
                page.bind(episode(0, false));
                PreviewPagesTest.layout(shell);
                assertEquals(!on, PreviewPagesTest.findText(page, STORY) != null);
                assertEquals(on, PreviewPagesTest.findText(page, HideSpoilers.HIDDEN) != null);
                PreviewPagesTest.capture(shell, on ? "hide-spoilers-episode-page" : "hide-spoilers-off-episode-page");
            }
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void thePictureKeepsItsColoursButNoDetail() throws Exception
    {
        Bitmap still = Bitmap.createBitmap(400, 225, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(still);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, 225, 0xFF224466, 0xFFCC8844, Shader.TileMode.CLAMP));
        canvas.drawPaint(paint);
        paint.setShader(null);
        paint.setColor(Color.WHITE);
        paint.setTextSize(40);
        canvas.drawText("THE CULPRIT", 70, 120, paint);
        Bitmap blurred = HideSpoilers.blurred(still);
        assertEquals(400, blurred.getWidth());
        assertEquals(225, blurred.getHeight());
        assertTrue("letters are sharp to begin with", sharpest(still) > 100);
        assertTrue("none left: " + sharpest(blurred), sharpest(blurred) < 12);
        assertTrue("still blue at the top", Color.blue(blurred.getPixel(200, 5)) > Color.red(blurred.getPixel(200, 5)));
        assertTrue("still orange at the foot",
                   Color.red(blurred.getPixel(200, 220)) > Color.blue(blurred.getPixel(200, 220)));
        LinearLayout pair = new LinearLayout(context);
        for (Bitmap picture : new Bitmap[] {still, blurred})
        {
            ImageView view = new ImageView(context);
            view.setImageBitmap(picture);
            view.setPadding(20, 20, 20, 20);
            pair.addView(view, new LinearLayout.LayoutParams(440, 265));
        }
        pair.measure(android.view.View.MeasureSpec.makeMeasureSpec(880, android.view.View.MeasureSpec.EXACTLY),
                     android.view.View.MeasureSpec.makeMeasureSpec(265, android.view.View.MeasureSpec.EXACTLY));
        pair.layout(0, 0, 880, 265);
        PreviewPagesTest.capture(pair, "hide-spoilers-before-and-after");
    }

    /** The biggest step in brightness between two pixels side by side along the middle. */
    private static int sharpest(Bitmap picture)
    {
        int most = 0;
        for (int y = 90; y < 122; y += 4)
        {
            for (int x = 1; x < picture.getWidth(); x++)
            {
                int step = Color.green(picture.getPixel(x, y)) - Color.green(picture.getPixel(x - 1, y));
                most = Math.max(most, Math.abs(step));
            }
        }
        return most;
    }
}
