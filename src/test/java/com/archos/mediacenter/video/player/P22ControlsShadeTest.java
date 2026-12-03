package com.archos.mediacenter.video.player;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.R;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * P22 (owner, 27 Nov): the shade behind the player's controls ended in a hard line across the picture. One long eased
 * gradient now runs from the screen's foot to well above the controls: down the middle of the screen it only ever
 * darkens, in small steps, and the control bar paints no band of its own.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P22ControlsShadeTest
{
    @Test
    public void theShadeFadesWithoutALine()
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            Activity a = host.get();
            PreferenceManager.getDefaultSharedPreferences(a).edit().putBoolean("try_new_ui", true).commit();
            View root = LayoutInflater.from(a).inflate(R.layout.player_controller_experimental, null);
            a.setContentView(root);
            View bar = root.findViewById(R.id.control_bar);
            bar.setVisibility(View.VISIBLE);
            assertNull("the bar paints no band of its own", bar.getBackground());
            root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 960, 540);
            int top = ((PlayerControlsRelativeLayout) root).shadeTop(bar);
            assertTrue("the shade starts above the controls", top >= 0 && top < bar.getTop());
            Bitmap bitmap = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.drawColor(0xFFB4B4B4);
            root.draw(canvas);
            int previous = -1;
            int x = 2;
            for (int y = Math.max(0, top - 4); y < 540; y++)
            {
                int dark = 0xB4 - Color.red(bitmap.getPixel(x, y));
                if (previous >= 0)
                {
                    assertTrue("only darker towards the foot at y " + y, dark >= previous - 2);
                    assertTrue("no hard step at y " + y + " (" + previous + " -> " + dark + ")",
                               dark - previous <= 6);
                }
                previous = dark;
            }
            assertTrue("dark at the foot (" + previous + ")", previous >= 100);
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }
}
