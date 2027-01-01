package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.TopNavigation;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** #403 (R474): the player's clock over a white picture had a contrast of 2.6 to 1; small letters need 4.5. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R474ClockShadeTest
{
    private ActivityController<Activity> host;
    private View root;
    private TextView clock;

    @Before
    public void setup()
    {
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        root = LayoutInflater.from(host.get()).inflate(R.layout.player_controller_experimental, null);
        host.get().setContentView(root);
        clock = TopNavigation.useBarClock(root.findViewById(R.id.clock));
        clock.setText("21:40");
        clock.setTextColor(Color.WHITE);
        TextView title = root.findViewById(R.id.preview_playback_title);
        title.setText("THE LONG TIDE");
        title.setVisibility(View.VISIBLE);
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    private Bitmap draw()
    {
        layout();
        // A clock sets itself when it comes on the screen; here it is twenty to ten.
        clock.setText("21:40");
        layout();
        // One line, kept to the right: it moves into view just before it is drawn.
        root.getViewTreeObserver().dispatchOnPreDraw();
        Bitmap image = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(Color.WHITE);
        root.draw(canvas);
        return image;
    }

    private void layout()
    {
        root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1920, 1080);
    }

    private static int whiteIn(Bitmap image, View view)
    {
        int count = 0;
        for (int x = view.getLeft(); x < view.getRight(); x++)
        {
            for (int y = view.getTop(); y < view.getBottom(); y++)
            {
                count += image.getPixel(x, y) == Color.WHITE ? 1 : 0;
            }
        }
        return count;
    }

    private static double contrastWithWhite(int background)
    {
        return 1.05 / (Color.luminance(background) + 0.05);
    }

    @Test
    public void theClockReadsOverAWhitePicture() throws Exception
    {
        Bitmap image = draw();
        root.setBackgroundColor(Color.rgb(150, 190, 230));
        PreviewPagesTest.capture(root, "r474-player-clock");
        int beside = clock.getLeft() - 4;
        int under = clock.getBottom() + 4;
        assertTrue("beside it " + contrastWithWhite(image.getPixel(beside, clock.getTop())),
                   contrastWithWhite(image.getPixel(beside, clock.getTop())) >= 4.5);
        assertTrue("under it " + contrastWithWhite(image.getPixel(clock.getRight() - 2, under)),
                   contrastWithWhite(image.getPixel(clock.getRight() - 2, under)) >= 4.5);
        assertTrue("and its letters are there", whiteIn(image, clock) > 100);
        assertEquals("the middle of the picture is as it was", Color.WHITE, image.getPixel(1200, 300));
        assertEquals("and under the clock's corner too", Color.WHITE, image.getPixel(1900, 300));
    }

    @Test
    public void itComesAndGoesWithTheClock()
    {
        clock.setVisibility(View.GONE);
        assertEquals(Color.WHITE, draw().getPixel(1900, 20));
        clock.setVisibility(View.VISIBLE);
        clock.setAlpha(0.5f);
        int half = Color.red(draw().getPixel(1900, 20));
        clock.setAlpha(1f);
        int whole = Color.red(draw().getPixel(1900, 20));
        assertTrue(half + " then " + whole, half < 250 && half > whole + 20);
    }
}
