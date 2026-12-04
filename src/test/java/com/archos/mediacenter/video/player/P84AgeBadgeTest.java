package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.graphics.Paint;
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
 * P84 (REVIEW_0158_18; BRIEF_0158_E §3). The age badge's foot was cut off in the player (its outline reached below
 * the line's own height), and the same line gave Stick (2025) the year 1748 (a date stored in milliseconds read as
 * text). Fail before; pass after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P84AgeBadgeTest
{
    @Test
    public void aDateInMillisecondsGivesItsRealYear()
    {
        assertEquals(2025, TitleBlockLine.yearOf("1748995200000"));
        assertEquals(2024, TitleBlockLine.yearOf("2024-05-01"));
        assertEquals(2019, TitleBlockLine.yearOf("2019"));
        assertEquals(0, TitleBlockLine.yearOf(""));
    }

    @Test
    public void theWholeBadgeFitsItsLine() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        TextView facts = new TextView(activity);
        facts.setTextSize(13);
        facts.setIncludeFontPadding(false);
        facts.setSingleLine(true);
        facts.setTextColor(0xFFFFFFFF);
        facts.setBackgroundColor(0xFF1A1C20);
        facts.setText(TitleBlockLine.line(activity, "15", "2025 · 50 min · Drama"));
        activity.setContentView(facts);
        facts.measure(View.MeasureSpec.makeMeasureSpec(1200, View.MeasureSpec.AT_MOST),
                      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        facts.layout(0, 0, facts.getMeasuredWidth(), facts.getMeasuredHeight());
        float density = activity.getResources().getDisplayMetrics().density;
        Paint.FontMetrics metrics = facts.getPaint().getFontMetrics();
        float boxBottom = facts.getLayout().getLineBaseline(0) + metrics.descent + density + density / 2f;
        float boxTop = facts.getLayout().getLineBaseline(0) + metrics.ascent - density - density / 2f;
        assertTrue("the badge's foot (" + boxBottom + ") within the line (" + facts.getHeight() + ")",
                   boxBottom <= facts.getHeight());
        assertTrue("its top within the line too", boxTop >= 0);
        PreviewPagesTest.capture(facts, "p84-age-badge-whole");
    }
}
