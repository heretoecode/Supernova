package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.text.SpannableStringBuilder;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R61 (owner, 11 Dec): seek preview showed no pictures (12 of 12 lookups missed; one picture made per play). Now a
 * rough set across the whole file first, then the gaps filled outwards from the playhead, the nearest within about
 * 30 s shown. R69: the time box cut its chapter name off along its bottom.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R61R69SeekPreviewTest
{
    @Test
    public void aRoughSetAcrossTheFileComesFirstThenTheGapsNearThePlayhead()
    {
        long duration = 600000;
        Set<Long> made = new HashSet<>();
        List<Long> order = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            long next = SeekThumbnails.plan(duration, 10000, 250000, made::contains);
            order.add(next);
            made.add(next);
        }
        assertEquals("every three minutes from the start, then outwards from 4:10",
                     List.of(0L, 180000L, 360000L, 540000L, 250000L, 260000L, 240000L, 270000L), order);
    }

    @Test
    public void whenEveryPictureExistsThereIsNothingToBuild()
    {
        assertEquals(-1, SeekThumbnails.plan(30000, 10000, 0, at -> true));
        assertEquals(-1, SeekThumbnails.plan(0, 10000, 0, at -> false));
    }

    @Test
    public void theNearestPictureWithinThirtySecondsIsShown()
    {
        assertEquals(30000, SeekThumbnailPolicy.REACH_MS);
    }

    @Test
    public void theTimeBoxKeepsBothLinesInsideTheFortyDpRow() throws Exception
    {
        Context context = RuntimeEnvironment.getApplication();
        float density = context.getResources().getDisplayMetrics().density;
        FrameLayout row = new FrameLayout(context);
        TextView box = new TextView(context);
        box.setMaxLines(2);
        box.setTextSize(13);
        row.addView(box, new FrameLayout.LayoutParams(-2, -2));
        SpannableStringBuilder words = new SpannableStringBuilder("1:01:12\nCredits");
        box.setText(words);
        PlayerController.shapeTimeBox(box, false, density);
        PlayerController.measureTimeBox(box, 1600);
        int needed = box.getMeasuredHeight();
        // The row's own layout pass, 40 dp tall (it used to squeeze the box back to 40 dp).
        row.measure(View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(Math.round(40 * density), View.MeasureSpec.EXACTLY));
        row.layout(0, 0, 1600, Math.round(40 * density));
        assertEquals("two lines", 2, box.getLineCount());
        assertEquals("the box keeps the height both lines need", needed, box.getHeight());
        int text = box.getLayout().getHeight() + box.getPaddingTop() + box.getPaddingBottom();
        assertTrue("nothing clipped (" + box.getHeight() + " vs " + text + ")", box.getHeight() >= text);
        com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(row, "r69-time-box-two-lines");
    }
}
