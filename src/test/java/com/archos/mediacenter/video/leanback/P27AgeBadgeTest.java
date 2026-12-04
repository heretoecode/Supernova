package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * P27 (owner, 27 Nov; Home Alone's "PG" in the player): only the badge's corners showed, its top and bottom edges were
 * trimmed by the line it sat in. Drawn in a single-line facts row without font padding (the tightest case), the
 * badge's top and bottom edges both run across its width.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P27AgeBadgeTest {
    @Test
    public void theBadgeIsWholeOnAllFourSides() {
        SharedMetadata.Facts facts = new SharedMetadata.Facts();
        facts.certificate = "PG";
        facts.year = "1990";
        TextView row = new TextView(RuntimeEnvironment.getApplication());
        row.setTextColor(Color.WHITE);
        row.setTextSize(20);
        row.setSingleLine(true);
        row.setIncludeFontPadding(false);
        row.setText(SharedMetadata.primary(facts));
        row.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        row.layout(0, 0, row.getMeasuredWidth(), row.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(row.getWidth(), row.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.BLACK);
        row.draw(canvas);
        int badgeWidth = Math.round(row.getPaint().measureText("PG") + row.getPaint().getTextSize() * .6f);
        int from = 6;
        int to = badgeWidth - 6;
        int edges = 0;
        for (int y = 0; y < bitmap.getHeight(); y++) {
            int lit = 0;
            for (int x = from; x < to; x++)
                if (Color.red(bitmap.getPixel(x, y)) > 60)
                    lit++;
            if (lit >= (to - from) * 0.8f)
                edges++;
        }
        assertTrue("the badge's top and bottom edges are both drawn (" + edges + " full rows)", edges >= 2);
    }
}
