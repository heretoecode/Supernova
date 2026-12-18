package com.archos.mediacenter.video.leanback.presenter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Color;
import android.text.Layout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewPagesTest;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Cut-off titles (owner, 17 Dec 2026; 0.159.2 item 13): the diagnostics found four Movies titles ending in "…". A
 * poster's title too long for its caption now comes down from 24 px to 20 px at 1080p before it would be cut; the
 * caption keeps its height (every caption the same height, LIBRARY.md).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CutOffPosterTitlesTest
{
    @Test
    public void aLongTitleComesDownInSizeBeforeItIsCut()
    {
        TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        String words = "The Grand Budapest Hotel";
        paint.setTextSize(24);
        int room = Math.round(paint.measureText(words) * .9f);
        float size = PosterCaption.fitSize(paint, words, 24, 20, room);
        assertTrue("smaller than 24: " + size, size < 24);
        assertTrue("not below 20: " + size, size >= 20);
        paint.setTextSize(size);
        assertTrue("it fits", paint.measureText(words) <= room);
        assertEquals("a short title keeps 24", 24f, PosterCaption.fitSize(paint, "Heat", 24, 20, room), .01f);
    }

    @Test
    public void thePostersCaptionFitsATitleThatWasCut() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        PosterCaption caption = new PosterCaption(activity);
        caption.setBackgroundColor(PreviewCardPresenter.Card.POSTER_CAPTION_FILL);
        int side = Math.round(7 * activity.getResources().getDisplayMetrics().density);
        caption.setPadding(side, 0, side, 0);
        TextView title = new TextView(activity);
        title.setText("The Grand Budapest Hotel");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, PosterCaption.TITLE_SP);
        title.setLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        caption.addView(title);
        float before = title.getTextSize();
        caption.measure(View.MeasureSpec.makeMeasureSpec(276, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        caption.layout(0, 0, 276, 100);
        PreviewPagesTest.capture(caption, "cutoff-poster-title");
        Layout layout = title.getLayout();
        assertTrue("it came down in size", title.getTextSize() < before);
        assertTrue("not below the other lines' size",
                   title.getTextSize() >= TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, PosterCaption.LINE_SP,
                                                                    activity.getResources().getDisplayMetrics()) - .01f);
        assertEquals("the whole title shows", 0, layout.getEllipsisCount(0));
    }
}
