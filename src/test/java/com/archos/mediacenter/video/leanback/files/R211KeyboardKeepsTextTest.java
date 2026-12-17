package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.app.Application;
import android.view.KeyEvent;
import android.view.View;
import com.archos.mediacenter.video.leanback.PreviewKeyboard;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/**
 * R211 (owner, 17 Dec; a seedbox login typed several times): a form's box kept what was typed only after Done; Back
 * threw it away. In the one keyboard (RULES §15): no Done, no Cancel; Back closes the keyboard and keeps the text.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R211KeyboardKeepsTextTest
{
    @Test
    public void typingIntoTheUserBoxThenBackKeepsTheText() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            ConnectionFormPage form = new ConnectionFormPage(host.get(), (uri, name) -> {
            });
            host.get().setContentView(form);
            PreviewPagesTest.layout(form);
            View user = form.findViewWithTag("files.form.field:Username");
            assertNotNull("the user box", user);
            user.requestFocus();
            user.performClick();
            PreviewKeyboard keyboard = PreviewPagesTest.keyboardIn(form);
            assertNotNull(keyboard);
            assertNull("no Done key", keyboard.findViewWithTag("semantic:keyboard:Done"));
            assertNull("no Cancel key", keyboard.findViewWithTag("semantic:keyboard:Cancel"));
            for (String key : new String[] {"V", "I", "E", "W", "E", "R"})
                keyboard.findViewWithTag("semantic:keyboard:" + key).performClick();
            keyboard.focusLastKey();
            // Back, as the remote sends it, on the keyboard's focused key.
            keyboard.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            keyboard.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
            PreviewPagesTest.layout(form);
            String[] values = ReflectionHelpers.getField(form, "values");
            assertEquals("the box still holds the text", "viewer", values[4]);
            assertEquals("editing has ended", -1, (int) ReflectionHelpers.getField(form, "editing"));
            assertEquals("Back on the form itself keeps it too", false, form.back());
            assertEquals("viewer", values[4]);
            PreviewPagesTest.capture(form, "r211-form-keeps-text");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }
}
