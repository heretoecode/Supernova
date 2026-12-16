package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R82 (owner, 11 Dec, app-wide): a panel behind another (Customise Home under Add a row, Add a row under the keyboard)
 * showed dark square corners outside its white outline: its darkening was a rectangle over its whole window. Now the
 * one shared shade is drawn on the panel, inside its rounded shape; the corners outside stay clear.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R82RoundCornersBehindTest
{
    @Test
    public void thePanelBehindIsDarkenedInsideItsRoundedShape() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        FrameLayout root = new FrameLayout(c);
        FrameLayout content = new FrameLayout(c);
        content.setId(android.R.id.content);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        View panel = new View(c);
        panel.setBackground(SupernovaStyle.solidPanel(c));
        content.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        PreviewDialog.shadeBehind(root, true);
        assertNull("nothing square over the window", root.getForeground());
        assertTrue("the shared rounded shade", panel.getForeground() instanceof SupernovaStyle.RoundShade);
        float radius = ((SupernovaStyle.Box) panel.getBackground()).radius();
        assertEquals("the panel's own corners", radius, ((SupernovaStyle.RoundShade) panel.getForeground()).radius(),
                     0.01f);
        root.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 600, 400);
        Bitmap bitmap = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        assertEquals("the corner outside the outline stays clear", 0, Color.alpha(bitmap.getPixel(1, 1)));
        assertEquals(0, Color.alpha(bitmap.getPixel(598, 398)));
        assertTrue("the panel itself is darkened", Color.red(bitmap.getPixel(300, 200)) < 0x16);
        PreviewDialog.shadeBehind(root, false);
        assertNull("on top again, no shade", panel.getForeground());
        PreviewPagesTest.capture(root, "r82-panel-behind-round-corners");
    }
}
