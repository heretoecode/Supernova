package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R147 + R134 (Brief H item 8; RULES §15): one keyboard. Bottom row #+= · Voice (the microphone alone, centred) ·
 * Space (the word) · Delete (the word) · Clear, no other icons; a thin white outline round the keys only, about 30 px
 * below the text box; every text box uses PreviewKeyboard.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R147OneKeyboardTest
{
    @Test
    public void theBottomRowIsWordsAndOneCentredMicrophone() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        LinearLayout page = page(c);
        PreviewKeyboard keyboard = (PreviewKeyboard) page.getChildAt(1);
        TextView space = keyboard.findViewWithTag("semantic:keyboard:Space");
        TextView delete = keyboard.findViewWithTag("semantic:keyboard:Backspace");
        TextView clear = keyboard.findViewWithTag("semantic:keyboard:Clear");
        TextView voice = keyboard.findViewWithTag("semantic:keyboard:Voice");
        assertEquals("Space", space.getText().toString());
        assertEquals("Delete", delete.getText().toString());
        assertEquals("Clear", clear.getText().toString());
        for (TextView key : new TextView[] {space, delete, clear})
        {
            for (Drawable icon : key.getCompoundDrawables())
            {
                assertNull(key.getText() + " has no icon", icon);
            }
        }
        assertEquals("", voice.getText().toString());
        assertTrue("the microphone is drawn centred", ((KeyboardKey) voice).hasCentreIcon());
        for (Drawable icon : voice.getCompoundDrawables())
        {
            assertNull("no icon off to the left", icon);
        }
        Bitmap shot = draw(page);
        int centreX = voice.getLeft() + ((View) voice.getParent()).getLeft() + keyboard.getLeft() + voice.getWidth() / 2;
        int centreY = voice.getTop() + ((View) voice.getParent()).getTop() + keyboard.getTop() + voice.getHeight() / 2;
        int left = voice.getLeft() + ((View) voice.getParent()).getLeft() + keyboard.getLeft();
        int bright = 0;
        int leftBright = 0;
        for (int x = left; x < left + voice.getWidth(); x++)
        {
            for (int y = centreY - 16; y <= centreY + 16; y++)
            {
                if (Color.red(shot.getPixel(x, y)) > 200)
                {
                    bright++;
                    leftBright += x < centreX ? 1 : -1;
                }
            }
        }
        assertTrue("the microphone is drawn", bright > 20);
        assertTrue("and balanced about the key's centre: " + leftBright, Math.abs(leftBright) <= bright / 4);
        PreviewPagesTest.capture(page, "r147-one-keyboard");
    }

    @Test
    public void theOutlineGoesRoundTheKeysOnly30PxBelowTheBox() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        LinearLayout page = page(c);
        EditText box = (EditText) page.getChildAt(0);
        PreviewKeyboard keyboard = (PreviewKeyboard) page.getChildAt(1);
        assertEquals("a clear gap of about 30 px", 30, keyboard.getTop() - box.getBottom());
        Bitmap shot = draw(page);
        int midY = keyboard.getTop() + keyboard.outlineBottom() / 2;
        int edge = Color.red(shot.getPixel(keyboard.getLeft(), midY));
        assertTrue("a thin white line on the keys' left edge: " + edge, edge > 150);
        int belowOutline = keyboard.getTop() + keyboard.outlineBottom() + 30;
        assertTrue("the Done row is below the outline", belowOutline < keyboard.getBottom());
        int outside = Color.red(shot.getPixel(keyboard.getLeft(), belowOutline));
        assertTrue("no outline round the Done row: " + outside, outside < 60);
        int boxEdge = Color.red(shot.getPixel(keyboard.getLeft(), box.getTop() + box.getHeight() / 2));
        assertTrue("never round the text box: " + boxEdge, boxEdge < 150);
    }

    @Test
    public void everyTextBoxUsesTheOneKeyboard() throws Exception
    {
        String[] hosts = {
            "PreviewMatchSearch.java", "search/PreviewSearch.java", "files/ConnectionFormPage.java",
            "settings/InlineOpenSubtitles.java", "settings/AddNamePage.java", "PreviewTextInput.java"};
        for (String host : hosts)
        {
            String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/archos/mediacenter/video/leanback/" + host)), StandardCharsets.UTF_8);
            assertTrue(host + " uses PreviewKeyboard", source.contains("new PreviewKeyboard("));
        }
    }

    private static LinearLayout page(Context c)
    {
        LinearLayout page = new LinearLayout(c);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);
        page.setPadding(40, 40, 40, 40);
        EditText box = new EditText(c);
        box.setBackgroundColor(0xFF22262D);
        page.addView(box, new LinearLayout.LayoutParams(-1, 80));
        PreviewKeyboard keyboard = new PreviewKeyboard(c, box, null);
        keyboard.setVoice(() -> { });
        page.addView(keyboard, new LinearLayout.LayoutParams(-1, -2));
        for (int pass = 0; pass < 3; pass++)
        {
            page.measure(View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY));
            page.layout(0, 0, 900, 900);
        }
        return page;
    }

    private static Bitmap draw(View page)
    {
        Bitmap shot = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);
        page.draw(new Canvas(shot));
        return shot;
    }
}
