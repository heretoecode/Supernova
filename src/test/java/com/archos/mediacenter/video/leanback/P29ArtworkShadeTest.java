package com.archos.mediacenter.video.leanback;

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
import static org.junit.Assert.*;

/**
 * P29 (owner, 27 Nov): the artwork edge's inner shade was a flat band with a sharp inner edge. It must fade from about
 * 35 % black at the white line to nothing about 24 px in (at 1080p), with no visible step.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w1920dp-h1080dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P29ArtworkShadeTest {
    @Test
    public void theShadeFadesWithoutAnEdge() {
        Bitmap bitmap = Bitmap.createBitmap(400, 225, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFFC8C8C8);
        ArtworkEdge edge = new ArtworkEdge(RuntimeEnvironment.getApplication(), 0, false);
        edge.setBounds(0, 0, 400, 225);
        edge.draw(canvas);
        int y = 112;
        int[] dark = new int[40];
        for (int x = 0; x < dark.length; x++)
            dark[x] = 0xC8 - Color.red(bitmap.getPixel(x, y));
        assertTrue("dark just inside the line (" + dark[2] + ")", dark[2] >= 40);
        assertTrue("nothing left about 24 px in (" + dark[30] + ")", dark[30] <= 3);
        for (int x = 3; x < 32; x++) {
            assertTrue("never darker further in, at " + x, dark[x] <= dark[x - 1] + 2);
            assertTrue("no hard step at " + x + " (" + dark[x - 1] + " -> " + dark[x] + ")",
                       dark[x - 1] - dark[x] <= 14);
        }
    }
}
