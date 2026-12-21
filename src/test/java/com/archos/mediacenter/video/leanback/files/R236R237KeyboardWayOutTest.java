package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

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
 * R236 (owner, 18 Dec: Back while typing a user name left the form) and R237 (Up from the number row landed on the
 * Type row): Back on the keyboard closes the keyboard only, and Up from its top row does the same; both return to
 * the row being typed into, the name kept, the form still open.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R236R237KeyboardWayOutTest
{
    @Test
    public void backOnTheKeyboardClosesItOnlyAndTheFormStaysOpen() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            ConnectionFormPage form = form(host);
            PreviewKeyboard keyboard = typeUser(form);
            // As if the edit marker had been lost: the remote is still on a key.
            ReflectionHelpers.setField(form, "editing", -1);
            keyboard.focusLastKey();
            assertTrue("Back is the form's, not the page's", form.back());
            View user = form.findViewWithTag("files.form.field:Username");
            assertTrue("focus back on the User name row", user.hasFocus() || user.isFocused());
            String[] values = ReflectionHelpers.getField(form, "values");
            assertEquals("the name is kept", "ann", values[4]);
            assertEquals("a second Back leaves the form as usual", false, form.back());
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void upFromTheTopRowGoesToTheRowBeingTypedInto() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            ConnectionFormPage form = form(host);
            PreviewKeyboard keyboard = typeUser(form);
            View one = keyboard.findViewWithTag("semantic:keyboard:1");
            one.requestFocus();
            assertTrue(keyboard.atTop());
            one.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
            View user = form.findViewWithTag("files.form.field:Username");
            assertTrue("Up lands on the User name row, not Type: " + form.findFocus(), user.hasFocus() || user.isFocused());
            assertEquals("editing has ended", -1, (int) ReflectionHelpers.getField(form, "editing"));
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static ConnectionFormPage form(ActivityController<Activity> host)
    {
        ConnectionFormPage form = new ConnectionFormPage(host.get(), (uri, name) -> {
        });
        host.get().setContentView(form);
        PreviewPagesTest.layout(form);
        return form;
    }

    private static PreviewKeyboard typeUser(ConnectionFormPage form)
    {
        View user = form.findViewWithTag("files.form.field:Username");
        assertNotNull("the user box", user);
        user.requestFocus();
        user.performClick();
        PreviewKeyboard keyboard = PreviewPagesTest.keyboardIn(form);
        assertNotNull(keyboard);
        for (String key : new String[] {"A", "N", "N"})
            keyboard.findViewWithTag("semantic:keyboard:" + key).performClick();
        return keyboard;
    }
}
