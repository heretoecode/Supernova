package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** #322 and #325: a focused row is all dark ink, and a heading's letters stand just above its first row's box. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FocusedRowInkTest extends SettingsOnScreen
{
    /** Of 100: the strongest third of a line's letters. They were at 79 where the owner couldn't read them. */
    private static final int LEGIBLE = 92;

    @Test
    public void settingsRowUnderItsHeading() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            ViewGroup nav = open(host);
            View row = firstRow(nav);
            row.requestFocus();
            Review0158Fixture.settle(nav);
            assertTrue(row.isFocused());
            PreviewPagesTest.capture(nav, "focused-row-settings");
            Bitmap page = Bitmap.createBitmap(nav.getWidth(), nav.getHeight(), Bitmap.Config.ARGB_8888);
            nav.draw(new Canvas(page));
            TextView title = row.findViewWithTag("settings.row.name");
            assertEquals("the title is full ink", SupernovaStyle.FOCUS_TEXT, darkest(page, nav, title));
            assertEquals("so is the icon", SupernovaStyle.FOCUS_TEXT,
                         darkest(page, nav, row.findViewWithTag("settings.row.icon")));

            TextView heading = heading(row);
            Rect letters = bounds(nav, heading);
            int foot = letters.top + heading.getTotalPaddingTop() + heading.getLayout().getLineBaseline(0);
            int gap = bounds(nav, row).top - foot;
            assertTrue("19 px, was " + gap, gap >= 17 && gap <= 21);
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    /** Playback's first row with a second line, Subtitles' text size and System's Back up now. */
    @Test
    public void theSecondLineIsInkToo() throws Exception
    {
        secondLine("settings.tab.0", "settings.preference.hide_controls_on_pause", "playback");
        secondLine("settings.tab.2", "settings.subtitle.size", "subtitles");
        secondLine("settings.tab.5", "settings.preference.supernova_backup_now", "backup");
    }

    private void secondLine(String tab, String tag, String name) throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            ViewGroup nav = open(host);
            nav.findViewWithTag(tab).requestFocus();
            Review0158Fixture.settle(nav);
            View row = nav.findViewWithTag(tag);
            assertNotNull(tag, row);
            row.requestFocus();
            Review0158Fixture.settle(nav);
            assertTrue(row.isFocused());
            PreviewPagesTest.capture(nav, "focused-row-" + name);
            Bitmap page = Bitmap.createBitmap(nav.getWidth(), nav.getHeight(), Bitmap.Config.ARGB_8888);
            nav.draw(new Canvas(page));
            assertEquals("the title", SupernovaStyle.FOCUS_TEXT,
                         darkest(page, nav, row.findViewWithTag("settings.row.name")));
            assertEquals("the line under it", SupernovaStyle.FOCUS_TEXT,
                         darkest(page, nav, row.findViewWithTag("settings.row.about")));
            TextView about = row.findViewWithTag("settings.row.about");
            legible("focused, " + name, page, nav, about, Color.WHITE, SupernovaStyle.FOCUS_TEXT);
            atRest(nav, row);
            page.eraseColor(Color.BLACK);
            nav.draw(new Canvas(page));
            legible("the title, " + name, page, nav, row.findViewWithTag("settings.row.name"), Color.BLACK,
                    Color.WHITE);
            legible("at rest, " + name, page, nav, about, Color.BLACK, SupernovaStyle.TEXT_SECONDARY);
            everySecondLine(nav);
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    /** The remote goes to a row beside it. */
    private static void atRest(ViewGroup nav, View row)
    {
        ViewGroup column = (ViewGroup) row.getParent();
        int at = column.indexOfChild(row);
        boolean moved = at + 1 < column.getChildCount() && column.getChildAt(at + 1).requestFocus()
            || at > 0 && column.getChildAt(at - 1).requestFocus();
        assertTrue(moved);
        Review0158Fixture.settle(nav);
    }

    /**
     * #378: what the eye makes of a line is the middle of its strokes, not its one darkest pixel. The strongest third
     * of the letters' pixels are, between them, the colour the line is meant to have, or nearly.
     */
    private static void legible(String what, Bitmap page, ViewGroup root, View line, int paper, int ink)
    {
        Rect at = bounds(root, line);
        List<Integer> strengths = new ArrayList<>();
        int whole = Math.abs(Color.green(ink) - Color.green(paper));
        for (int y = Math.max(0, at.top); y < Math.min(page.getHeight(), at.bottom); y++)
        {
            for (int x = at.left; x < at.right; x++)
            {
                int strength = 100 * Math.abs(Color.green(page.getPixel(x, y)) - Color.green(paper)) / whole;
                if (strength > 20)
                {
                    strengths.add(strength);
                }
            }
        }
        strengths.sort(Collections.reverseOrder());
        int third = strengths.size() / 3;
        assertTrue(what + " is on the page", third > 20);
        int sum = 0;
        for (int i = 0; i < third; i++)
        {
            sum += strengths.get(i);
        }
        assertTrue(what + ": " + sum / third + " % of its colour", sum / third >= LEGIBLE);
    }

    /** The rest of that tab's rows, one after another. */
    private static void everySecondLine(ViewGroup nav)
    {
        ViewGroup column = (ViewGroup) nav.findFocus().getParent();
        int looked = 0;
        for (int i = 0; i < column.getChildCount(); i++)
        {
            View row = column.getChildAt(i);
            TextView second = row.findViewWithTag("settings.row.about");
            if (second != null && row.requestFocus())
            {
                assertEquals(String.valueOf(row.getTag()), SupernovaStyle.FOCUS_TEXT, second.getCurrentTextColor());
                looked++;
            }
        }
        assertTrue("only " + looked, looked >= 5);
    }

    private static View firstRow(View view)
    {
        Object tag = view.getTag();
        if (view.isShown() && tag instanceof String && ((String) tag).startsWith("settings.preference."))
        {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View found = firstRow(((ViewGroup) view).getChildAt(i));
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private static TextView heading(View row)
    {
        ViewGroup column = (ViewGroup) row.getParent();
        View above = column.getChildAt(column.indexOfChild(row) - 1);
        assertNotNull(above);
        assertTrue(((String) above.getTag()).startsWith("settings.heading."));
        return (TextView) above;
    }

    private static Rect bounds(ViewGroup root, View view)
    {
        Rect rect = new Rect(0, 0, view.getWidth(), view.getHeight());
        root.offsetDescendantRectToMyCoords(view, rect);
        return rect;
    }

    private static int darkest(Bitmap page, ViewGroup root, View view)
    {
        Rect at = bounds(root, view);
        int found = Color.WHITE;
        for (int y = at.top; y < at.bottom; y++)
        {
            for (int x = at.left; x < at.right; x++)
            {
                int pixel = page.getPixel(x, y);
                found = Color.red(pixel) < Color.red(found) ? pixel : found;
            }
        }
        return found;
    }
}
