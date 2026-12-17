package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R177 (owner, 14 Dec): a hero button at rest is a thin white outline at 70%, the white box when focused; before the
 * fix it rested as a dark filled box. R178: the one small-box shape is 66 px tall at 1080p (33 dp); before the fix
 * it was 52 px and hero buttons about 87 px.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R177R178HeroButtonTest
{
    @Test
    public void theSharedShapeIs66PxAt1080p()
    {
        Context c = RuntimeEnvironment.getApplication();
        assertEquals(66, SupernovaStyle.dp(c, SupernovaStyle.SMALL_BOX_HEIGHT_DP));
        assertEquals(SupernovaStyle.SMALL_BOX_HEIGHT_DP, PageTabs.BOX_DP, 0f);
    }

    @Test
    public void aHeroButtonMeasuresTheSameAsATopBarItem()
    {
        Context c = RuntimeEnvironment.getApplication();
        TextView more = TvButton.create(c, "More", () -> { }, false);
        SupernovaStyle.applyArtworkButton(more);
        more.measure(0, 0);
        assertEquals(66, more.getMeasuredHeight());
        int topBar = TvLayout.dimension(c, Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP));
        assertEquals(topBar, more.getMeasuredHeight());
    }

    @Test
    public void restingIsAnOutlineFocusedIsTheWhiteBox() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        TextView more = TvButton.create(c, "More", () -> { }, false);
        SupernovaStyle.applyArtworkButton(more);
        StateListDrawable states = (StateListDrawable) more.getBackground();
        states.setState(new int[] {android.R.attr.state_enabled});
        Drawable rest = states.getCurrent();
        assertTrue(rest instanceof SupernovaStyle.Box);
        assertEquals("no fill at rest", 0, ((SupernovaStyle.Box) rest).fill());
        assertEquals("70% white outline", SupernovaStyle.ON_ARTWORK_OUTLINE, ((SupernovaStyle.Box) rest).edge());
        states.setState(new int[] {android.R.attr.state_enabled, android.R.attr.state_focused,
            android.R.attr.state_window_focused});
        Drawable focused = states.getCurrent();
        assertTrue(focused instanceof SupernovaStyle.Box);
        assertEquals(SupernovaStyle.FOCUS_FILL, ((SupernovaStyle.Box) focused).fill());
        android.widget.LinearLayout row = new android.widget.LinearLayout(c);
        row.setBackgroundColor(0xFF3A4250);
        row.setPadding(24, 24, 24, 24);
        TextView resting = TvButton.create(c, "More", () -> { }, false);
        SupernovaStyle.applyArtworkButton(resting);
        TextView play = TvButton.create(c, "Play", () -> { }, false);
        SupernovaStyle.applyArtworkButton(play);
        play.getBackground().setState(new int[] {android.R.attr.state_enabled, android.R.attr.state_focused,
            android.R.attr.state_window_focused});
        row.addView(play, new android.widget.LinearLayout.LayoutParams(-2, -2));
        android.widget.LinearLayout.LayoutParams gap = new android.widget.LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = 24;
        row.addView(resting, gap);
        row.measure(android.view.View.MeasureSpec.makeMeasureSpec(480, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(140, android.view.View.MeasureSpec.EXACTLY));
        row.layout(0, 0, 480, 140);
        PreviewPagesTest.capture(row, "r177-hero-buttons");
    }
}
