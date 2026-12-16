package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R174 (owner, 13 Dec; RULES §14): a library poster's inner shade lay over its caption panel too, and the shade
 * everywhere was drawn in 1 px rings that showed as steps. Before the fix the caption's pixels by the line were
 * darker than its middle (no way to keep the shade off it) and the rings stepped by up to 14 levels a pixel.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w1920dp-h1080dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R174ArtworkShadeTest
{
    private static final int GREY = 0xFF808080;

    @Test
    public void theCaptionPanelStaysFlatToTheLine() throws Exception
    {
        int caption = 100;
        Bitmap bitmap = Bitmap.createBitmap(280, 520, Bitmap.Config.ARGB_8888);
        new Canvas(bitmap).drawColor(GREY);
        ArtworkEdge edge = new ArtworkEdge(RuntimeEnvironment.getApplication(), 0, false).shadeAbove(caption);
        edge.setBounds(0, 0, 280, 520);
        edge.draw(new Canvas(bitmap));
        int middle = Color.red(bitmap.getPixel(140, 470));
        for (int x : new int[] {2, 4, 8})
        {
            int beside = Color.red(bitmap.getPixel(x, 470));
            assertTrue("caption " + x + " px from the line (" + beside + ") matches its middle (" + middle + ")",
                       Math.abs(beside - middle) <= 1);
        }
        assertTrue("the artwork above still has its shade",
                   Color.red(bitmap.getPixel(2, 200)) < Color.red(bitmap.getPixel(140, 200)) - 20);
        android.widget.ImageView shown = new android.widget.ImageView(RuntimeEnvironment.getApplication());
        shown.setImageBitmap(bitmap);
        shown.measure(android.view.View.MeasureSpec.makeMeasureSpec(280, android.view.View.MeasureSpec.EXACTLY),
                      android.view.View.MeasureSpec.makeMeasureSpec(520, android.view.View.MeasureSpec.EXACTLY));
        shown.layout(0, 0, 280, 520);
        PreviewPagesTest.capture(shown, "r174-caption-flat");
    }

    @Test
    public void theShadeFadesSmoothlyWithNoSteps()
    {
        Bitmap bitmap = Bitmap.createBitmap(400, 225, Bitmap.Config.ARGB_8888);
        new Canvas(bitmap).drawColor(0xFFC8C8C8);
        ArtworkEdge edge = new ArtworkEdge(RuntimeEnvironment.getApplication(), 0, false);
        edge.setBounds(0, 0, 400, 225);
        edge.draw(new Canvas(bitmap));
        int previous = 0xC8 - Color.red(bitmap.getPixel(2, 112));
        for (int x = 3; x < 36; x++)
        {
            int dark = 0xC8 - Color.red(bitmap.getPixel(x, 112));
            assertTrue("never darker further in, at " + x, dark <= previous + 1);
            assertTrue("no step at " + x + " (" + previous + " -> " + dark + ")", previous - dark <= 9);
            previous = dark;
        }
    }
}
