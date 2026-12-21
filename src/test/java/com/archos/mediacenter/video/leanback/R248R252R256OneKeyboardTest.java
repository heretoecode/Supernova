package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R256 (owner, 19 Dec): the Customise keyboard was narrower, taller and darker than Search's, with no microphone.
 * One keyboard, scaled as one piece: Search's 60 × 64 px keys on a 68 px pitch keep their shape and colour at any
 * width, and every keyboard has the microphone. R252: Shift is an icon at the letters' size. R248: a name typed into
 * a row opens the keyboard alone, with no second text box.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R248R252R256OneKeyboardTest
{
    @Test
    public void searchAndCustomiseHaveTheSameKeysScaledAsOnePiece() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        // Search's keyboard: ten 68 px pitches (1080p half: 34 dp at xhdpi is 68 px).
        PreviewKeyboard search = keyboard(c, 680 + 32);
        // A Customise panel's keyboard: narrower.
        PreviewKeyboard customise = keyboard(c, 520 + 32);
        TextView a = search.findViewWithTag("semantic:keyboard:Q");
        TextView b = customise.findViewWithTag("semantic:keyboard:Q");
        assertEquals("Search's keys: 60 px wide", 60, a.getWidth(), 2);
        assertEquals("and 64 px tall", 64, a.getHeight(), 2);
        float searchShape = a.getHeight() / (float) a.getWidth();
        float customiseShape = b.getHeight() / (float) b.getWidth();
        assertEquals("the same key shape", searchShape, customiseShape, 0.05f);
        assertTrue("the Customise keys are smaller, not taller", b.getHeight() < a.getHeight());
        assertEquals("the same key colour", keyColour(a), keyColour(b));
        for (PreviewKeyboard keyboard : new PreviewKeyboard[] {search, customise})
        {
            keyboard.useMenuFoundation();
            View voice = keyboard.findViewWithTag("semantic:keyboard:Voice");
            assertEquals("the microphone on every keyboard", View.VISIBLE, voice.getVisibility());
        }
        assertEquals("the menu look changes nothing", keyColour(a), keyColour(customise.findViewWithTag(
            "semantic:keyboard:Q")));
        PreviewPagesTest.capture(customise, "r256-one-keyboard-scaled");
    }

    @Test
    public void shiftIsAnIconAtTheLettersSize() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        PreviewKeyboard keyboard = keyboard(c, 712);
        TextView shift = keyboard.findViewWithTag("semantic:keyboard:" + PreviewKeyboard.SHIFT);
        TextView letter = keyboard.findViewWithTag("semantic:keyboard:Z");
        assertTrue("an icon, not a small grey glyph", ((KeyboardKey) shift).hasCentreIcon());
        float density = c.getResources().getDisplayMetrics().density;
        assertTrue("as big as the letters", PreviewKeyboard.SHIFT_ICON_DP * density >= letter.getTextSize());
        assertEquals("white, as the letters", letter.getCurrentTextColor(), shift.getCurrentTextColor());
    }

    @Test
    public void aRowsNameOpensTheKeyboardAloneUnderTheRow() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            FrameLayout page = new FrameLayout(host.get());
            TextView row = new TextView(host.get());
            row.setText("My row");
            page.addView(row, new FrameLayout.LayoutParams(600, 80));
            host.get().setContentView(page);
            PreviewPagesTest.layout(page);
            String[] typed = {""};
            Dialog d = PreviewTextInput.showLiveOver(host.get(), "Row name", "My row", row, value -> typed[0] = value);
            ViewGroup panel = (ViewGroup) ((ViewGroup) d.getWindow().getDecorView()
                .findViewById(android.R.id.content)).getChildAt(0);
            EditText box = find(panel, EditText.class);
            assertEquals("no second text box", View.GONE, box.getVisibility());
            PreviewKeyboard keyboard = find(panel, PreviewKeyboard.class);
            keyboard.findViewWithTag("semantic:keyboard:Z").performClick();
            assertEquals("the keys still type", "My rowz", typed[0]);
            d.dismiss();
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static PreviewKeyboard keyboard(Context c, int width)
    {
        EditText box = new EditText(c);
        PreviewKeyboard keyboard = new PreviewKeyboard(c, box, null);
        LinearLayout page = new LinearLayout(c);
        page.setBackgroundColor(Color.BLACK);
        page.addView(keyboard, new LinearLayout.LayoutParams(width, -2));
        for (int pass = 0; pass < 3; pass++)
        {
            page.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.AT_MOST));
            page.layout(0, 0, width, page.getMeasuredHeight());
        }
        return keyboard;
    }

    private static int keyColour(View key)
    {
        Bitmap shot = Bitmap.createBitmap(Math.max(1, key.getWidth()), Math.max(1, key.getHeight()),
            Bitmap.Config.ARGB_8888);
        key.draw(new Canvas(shot));
        return shot.getPixel(4, key.getHeight() / 2);
    }

    @SuppressWarnings("unchecked")
    private static <T> T find(View view, Class<T> kind)
    {
        if (kind.isInstance(view))
            return (T) view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                T found = find(((ViewGroup) view).getChildAt(i), kind);
                if (found != null)
                    return found;
            }
        return null;
    }
}
