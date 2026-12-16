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
    public void restingIsAnOutlineFocusedIsTheWhiteBox()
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
        states.setState(new int[] {android.R.attr.state_enabled, android.R.attr.state_focused});
        Drawable focused = states.getCurrent();
        assertTrue(focused instanceof SupernovaStyle.Box);
        assertEquals(SupernovaStyle.FOCUS_FILL, ((SupernovaStyle.Box) focused).fill());
    }
}
