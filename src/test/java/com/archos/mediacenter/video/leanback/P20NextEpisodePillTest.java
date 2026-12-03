package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.view.View;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** P20 (owner, 27 Nov): "New episode every Sunday" sits on the pill's middle line, not off to one side. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P20NextEpisodePillTest {
    @Test
    public void theWordsAreCentredInThePill() {
        TextView label = NextEpisodeLabel.create(RuntimeEnvironment.getApplication());
        label.setText("New episode every Sunday");
        label.setVisibility(View.VISIBLE);
        int height = Math.round(NextEpisodeLabel.LABEL_DP
                                * RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density);
        label.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                      View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        label.layout(0, 0, label.getMeasuredWidth(), height);
        assertFalse("no font padding pushes the words off centre", label.getIncludeFontPadding());
        android.graphics.Bitmap bitmap =
            android.graphics.Bitmap.createBitmap(label.getWidth(), height, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        canvas.drawColor(android.graphics.Color.BLACK);
        label.setBackground(null);
        label.setShadowLayer(0, 0, 0, 0);
        label.draw(canvas);
        int top = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++)
            for (int x = 0; x < bitmap.getWidth(); x++)
                if (android.graphics.Color.red(bitmap.getPixel(x, y)) > 128) {
                    if (top < 0)
                        top = y;
                    bottom = y;
                    break;
                }
        assertTrue("the words are drawn", top >= 0);
        assertEquals("the drawn words sit on the pill's middle line", (height - 1) / 2f, (top + bottom) / 2f, 2.5f);
    }
}
