package com.archos.mediacenter.video.leanback.presenter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R175 (owner, 13 Dec; RULES §14): a poster's three caption lines spread evenly over the panel, a size up (title 24 px,
 * lines 20 px at 1080p), the box keeping its height. Before the fix the lines sat bunched at the centre in 22 and
 * 18 px type (setTextSize 11 and 9).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R175PosterCaptionTest
{
    @Test
    public void theThreeLinesAreEvenlySpacedOnARestingAndAFocusedCard() throws Exception
    {
        for (boolean focused : new boolean[] {false, true})
        {
            PreviewCardPresenter.Card card =
                new PreviewCardPresenter.Card(RuntimeEnvironment.getApplication(), PreviewCardPresenter.Style.POSTER);
            card.setPresentationFocus(focused);
            int width = 280;
            card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
            com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(card,
                focused ? "r175-poster-caption-focused" : "r175-poster-caption-rest");
            ViewGroup caption = card.caption;
            TextView title = (TextView) caption.getChildAt(0);
            TextView second = (TextView) caption.getChildAt(1);
            TextView third = (TextView) caption.getChildAt(2);
            float density = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density;
            assertEquals("title 24 px", 24f, title.getTextSize(), 0.5f);
            assertEquals("line two 20 px", 20f, second.getTextSize(), 0.5f);
            assertEquals("line three 20 px", 20f, third.getTextSize(), 0.5f);
            assertEquals("the box keeps its height", Math.round(PreviewCardPresenter.Card.POSTER_CAPTION_DP * density),
                         caption.getHeight());
            int top = title.getTop();
            int bottom = caption.getHeight() - third.getBottom();
            assertTrue("top " + top + " and bottom " + bottom + " margins equal", Math.abs(top - bottom) <= 2);
            int b1 = title.getTop() + title.getBaseline();
            int b2 = second.getTop() + second.getBaseline();
            int b3 = third.getTop() + third.getBaseline();
            assertTrue("line two halfway (" + b1 + ", " + b2 + ", " + b3 + ")", Math.abs((b2 - b1) - (b3 - b2)) <= 2);
        }
    }
}
