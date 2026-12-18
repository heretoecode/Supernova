package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R204 (owner, 17 Dec): menus lost the lines between their groups; "Playback" read as one more item. Group headings
 * go back to the old style, in the one shared piece: the words centred in Title Case, the soft heading grey, a thin
 * line on each side (as before commit 04f0260).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R204HeadingLinesTest
{
    @Test
    public void aHeadingIsItsCentredWordsWithALineEitherSide()
    {
        Context c = RuntimeEnvironment.getApplication();
        LinearLayout heading = (LinearLayout) SupernovaStyle.groupHeading(c, "What to show", 12f);
        assertEquals("line, words, line", 3, heading.getChildCount());
        assertEquals("menu.heading.line", heading.getChildAt(0).getTag());
        assertEquals("menu.heading.line", heading.getChildAt(2).getTag());
        TextView words = (TextView) heading.getChildAt(1);
        assertEquals("Title Case", "What To Show", words.getText().toString());
        assertEquals("the soft heading grey", SupernovaStyle.HEADING, words.getCurrentTextColor());
        LinearLayout.LayoutParams left = (LinearLayout.LayoutParams) heading.getChildAt(0).getLayoutParams();
        LinearLayout.LayoutParams right = (LinearLayout.LayoutParams) heading.getChildAt(2).getLayoutParams();
        assertEquals("the lines share the width equally, so the words are centred", left.weight, right.weight, 0f);
        assertTrue(left.weight > 0);
        assertTrue("no icon", words.getCompoundDrawables()[0] == null
                   && words.getCompoundDrawablesRelative()[0] == null);
    }

    @Test
    public void aGroupedMenuShowsItsHeadingsBetweenLines() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        Dialog menu = PreviewDialog.choose(activity, "Example Film", new String[] {
            "— Playback", "Play", "Play from the start", "— This Title", "Details", "Mark as watched"},
            new String[] {null, "play", "restart", null, "info", "check"}, -1, n -> {
            });
        View decor = menu.getWindow().getDecorView();
        View heading = findHeading(decor, "This Title");
        assertNotNull("the second group's heading", heading);
        LinearLayout group = (LinearLayout) heading;
        assertEquals(3, group.getChildCount());
        assertEquals(Gravity.CENTER_VERTICAL, group.getGravity() & Gravity.VERTICAL_GRAVITY_MASK);
        PreviewPagesTest.captureMenu(menu, "r204-menu-heading-lines");
    }

    /** The row holding the heading's words (menus tag a heading with its index, so find it by its words). */
    private static View findHeading(View view, String words)
    {
        if (view instanceof TextView && words.equals(((TextView) view).getText().toString()))
            return (View) view.getParent();
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                View found = findHeading(((ViewGroup) view).getChildAt(i), words);
                if (found != null)
                    return found;
            }
        return null;
    }
}
