package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.io.IOException;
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
 * R128 (owner, 12 Dec): on a focused (white) row the Settings switch looked hollow, a white pill with a black outline
 * and knob; panels drew a dark knob on the grey track. One switch: on a focused row, on = black track with a white
 * knob, off = light grey track with a white knob. Unfocused switches unchanged.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R128OneSwitchTest
{
    @Test
    public void onAFocusedRowTheKnobIsWhiteOnABlackOrGreyTrack() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        for (boolean on : new boolean[] {true, false})
        {
            StandardSwitchDrawable face = StandardSwitchDrawable.snapshot(c, on, true);
            Bitmap bitmap = Bitmap.createBitmap(88, 52, Bitmap.Config.ARGB_8888);
            face.setBounds(0, 0, 88, 52);
            face.draw(new Canvas(bitmap));
            int knobX = on ? 88 - 26 : 26;
            int trackX = on ? 14 : 74;
            assertEquals("white knob", Color.WHITE, bitmap.getPixel(knobX, 26));
            int wantTrack = on ? StandardSwitchDrawable.FOCUSED_ON_TRACK : StandardSwitchDrawable.FOCUSED_OFF_TRACK;
            assertEquals(on ? "black track" : "light grey track", wantTrack, bitmap.getPixel(trackX, 26));
        }
        assertEquals(Color.WHITE, StandardSwitchDrawable.knob(false, true));
        assertEquals(StandardSwitchDrawable.KNOB_OFF, StandardSwitchDrawable.knob(false, false));
        LinearLayout row = new LinearLayout(c);
        row.setBackgroundColor(SupernovaStyle.FOCUS_FILL);
        for (boolean on : new boolean[] {true, false})
        {
            ImageView knob = new ImageView(c);
            knob.setImageDrawable(StandardSwitchDrawable.snapshot(c, on, true));
            row.addView(knob, new LinearLayout.LayoutParams(88, 52));
        }
        row.measure(View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(60, View.MeasureSpec.EXACTLY));
        row.layout(0, 0, 200, 60);
        PreviewPagesTest.capture(row, "r128-switch-on-focused-row");
    }

    @Test
    public void everySwitchTakesTheOneColours() throws IOException
    {
        String panel = read("src/main/java/com/archos/mediacenter/video/leanback/FloatingPanel.java");
        assertTrue(panel.contains("StandardSwitchDrawable.track(on, focused)"));
        assertTrue(panel.contains("StandardSwitchDrawable.knob(on, focused)"));
        String settings = read("src/main/java/com/archos/mediacenter/video/leanback/settings/SettingsWorkspace.java");
        assertTrue("Settings tells the switch its row is focused",
                   settings.contains("PreviewSettings.focusSwitch(toggle, hasFocus())"));
    }

    private static String read(String path) throws IOException
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
