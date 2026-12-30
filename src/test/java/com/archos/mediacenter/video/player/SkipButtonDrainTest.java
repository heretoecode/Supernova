package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.GraphicsMode;

/** #303 (owner, 25 Dec; replaces the draining fill): the box stands still, a thin line along its foot shortens. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SkipButtonDrainTest {
    @Test
    public void theTimeLeftIsAThinLineAlongItsFoot() {
        assertEquals(10_000, PreviewUpNext.SKIP_SHOWN_MS);
        PreviewUpNext.SkipCountdown box = new PreviewUpNext.SkipCountdown(20, 4);
        box.setBounds(0, 0, 200, 60);
        box.setState(new int[] {android.R.attr.state_focused});
        box.fraction = .5f;
        Bitmap image = Bitmap.createBitmap(200, 60, Bitmap.Config.ARGB_8888);
        box.draw(new Canvas(image));
        assertEquals("white from end to end", 0xFFF4F6FB, image.getPixel(40, 20));
        assertEquals("white from end to end", 0xFFF4F6FB, image.getPixel(160, 20));
        assertEquals("time left", com.archos.mediacenter.video.leanback.SupernovaStyle.FOCUS_TEXT,
                     image.getPixel(60, 54));
        assertEquals("time used", 0xFFF4F6FB, image.getPixel(140, 54));
        image.recycle();
    }
}
