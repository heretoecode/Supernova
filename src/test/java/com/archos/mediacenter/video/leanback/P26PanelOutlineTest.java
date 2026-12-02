package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * P26 (owner, 27 Nov; RULES §11): every pop-up, menu and side panel has a white outline at 70 % (about 1.5 px at
 * 1080p). The shared surfaces are drawn and their edge read: it must be clearly bright, not the old 22 % hairline.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P26PanelOutlineTest {
    @Test
    public void menusAndPopUpsHaveTheBrightOutline() {
        assertBrightEdge("PreviewDialog.surface", PreviewDialog.surface(RuntimeEnvironment.getApplication(), false));
    }

    @Test
    public void sidePanelsHaveTheBrightOutline() {
        SidePanelKit kit = new SidePanelKit(RuntimeEnvironment.getApplication());
        assertBrightEdge("SidePanelKit.panelSurface", kit.panelSurface(0));
    }

    @Test
    public void theOutlineIsAboutOneAndAHalfPixelsAt1080p() {
        assertEquals(0xB3, Color.alpha(SupernovaStyle.PANEL_EDGE));
        assertTrue(SupernovaStyle.panelEdgeWidth(RuntimeEnvironment.getApplication()) >= 1);
    }

    private static void assertBrightEdge(String what, Drawable surface) {
        Bitmap bitmap = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);
        surface.setBounds(0, 0, 400, 200);
        surface.draw(canvas);
        int brightest = 0;
        for (int y = 0; y < 6; y++)
            brightest = Math.max(brightest, Color.red(bitmap.getPixel(200, y)));
        assertTrue(what + ": the outline is bright (brightest " + brightest + " of 255)", brightest >= 150);
    }
}
