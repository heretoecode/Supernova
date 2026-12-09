package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import androidx.fragment.app.FragmentActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * P53 (owner, 30 Nov; RULES §16): a menu, panel or pop-up list that scrolls shows a fade band with an arrow at the
 * foot while there is more below, and at the top once there is something above; none when everything fits.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P53FadeBandsTest {
    @Test
    public void bandsShowOnlyWhereThereIsMore() throws Exception {
        var host = Robolectric.buildActivity(FragmentActivity.class).setup().visible();
        try {
            ScrollView scroll = new ScrollView(host.get());
            FadeBands.attach(scroll);
            View tall = new View(host.get());
            tall.setBackgroundColor(Color.BLACK);
            tall.setMinimumHeight(1200);
            scroll.addView(tall, new ViewGroup.LayoutParams(-1, 1200));
            android.widget.FrameLayout holder = new android.widget.FrameLayout(host.get());
            holder.addView(scroll, new android.widget.FrameLayout.LayoutParams(-1, -1));
            holder.measure(View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY),
                           View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY));
            holder.layout(0, 0, 300, 300);
            int band = Math.round(FadeBands.BAND_DP * host.get().getResources().getDisplayMetrics().density);
            assertTrue("the list scrolls", scroll.canScrollVertically(1));
            assertTrue("the bands are the foreground", scroll.getForeground() instanceof FadeBands);
            Bitmap atTop = draw(holder);
            assertTrue("arrow at the foot (band " + band + ", pixel " + Integer.toHexString(
                           atTop.getPixel(150, 300 - band / 2)) + ", bounds " + scroll.getForeground().getBounds()
                           + ", size " + scroll.getWidth() + "x" + scroll.getHeight() + ")",
                       arrowAt(atTop, 300 - band / 2));
            assertFalse("no band at the top yet", arrowAt(atTop, band / 2));
            PreviewPagesTest.capture(holder, "p53-fade-band-foot");
            scroll.scrollTo(0, 450);
            Bitmap middle = draw(holder);
            assertTrue("arrow at the top once scrolled", arrowAt(middle, band / 2));
            assertTrue("and still at the foot", arrowAt(middle, 300 - band / 2));
            PreviewPagesTest.capture(holder, "p53-fade-band-both");
            scroll.scrollTo(0, 900);
            Bitmap end = draw(holder);
            assertTrue(arrowAt(end, band / 2));
            assertFalse("no band at the foot at the end", arrowAt(end, 300 - band / 2));
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void popUpListsUseTheBands() throws Exception {
        var host = Robolectric.buildActivity(FragmentActivity.class).setup().visible();
        try {
            String[] options = new String[30];
            for (int i = 0; i < options.length; i++)
                options[i] = "Choice " + i;
            Dialog dialog = PreviewDialog.choose(host.get(), "Language", options, 0, n -> {
            });
            ScrollView scroll = find(dialog.getWindow().getDecorView());
            assertNotNull("the list scrolls", scroll);
            assertTrue("with the fade bands", scroll.getForeground() instanceof FadeBands);
            dialog.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static ScrollView find(View view) {
        if (view instanceof ScrollView)
            return (ScrollView) view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                ScrollView found = find(((ViewGroup) view).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }

    private static Bitmap draw(View holder) {
        Bitmap bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888);
        holder.draw(new Canvas(bitmap));
        return bitmap;
    }

    /** P80: the arrow is a small chevron (a V), so look for its white stroke a few rows either side of the centre. */
    private static boolean arrowAt(Bitmap bitmap, int y) {
        for (int row = Math.max(0, y - 12); row <= Math.min(bitmap.getHeight() - 1, y + 12); row++)
            if (Color.red(bitmap.getPixel(150, row)) > 200)
                return true;
        return false;
    }
}
