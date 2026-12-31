package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import com.archos.mediacenter.video.leanback.PreviewKeyboard;
import com.archos.mediacenter.video.leanback.files.ConnectionFormPage;
import com.archos.mediacenter.video.leanback.settings.InlineOpenSubtitles;
import com.archos.mediacenter.video.utils.OpenSubtitlesCredentialsDialog;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** Check 14: a password typed on Supernova's own keyboard could be read back from the report, key by key. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class TypedKeysTest
{
    private Activity activity;
    private EditText box;
    private PreviewKeyboard keyboard;

    @Before
    public void open()
    {
        Diagnostics.setEnabled(RuntimeEnvironment.getApplication(), true);
        DiagnosticActions.clear();
        flight().clear();
        activity = Robolectric.buildActivity(Activity.class).setup().get();
        box = new EditText(activity);
        keyboard = new PreviewKeyboard(activity, box, null);
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(box);
        page.addView(keyboard);
        activity.setContentView(page);
        ReflectionHelpers.callStaticMethod(Diagnostics.class, "watchKeys",
                                           ClassParameter.from(Activity.class, activity));
        shadowOf(Looper.getMainLooper()).idle();
    }

    @After
    public void close()
    {
        DiagnosticActions.clear();
        Diagnostics.setEnabled(RuntimeEnvironment.getApplication(), false);
    }

    private static DiagnosticFlightRecorder flight()
    {
        return ReflectionHelpers.getStaticField(Diagnostics.class, "FLIGHT");
    }

    private void press(View view)
    {
        View before = activity.getCurrentFocus();
        assertTrue(view.requestFocus());
        shadowOf(activity).setCurrentFocus(view);
        Diagnostics.navigation(before, view, KeyEvent.KEYCODE_DPAD_RIGHT, true);
        long now = SystemClock.uptimeMillis();
        for (int action : new int[] {KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP})
        {
            activity.getWindow().getCallback().dispatchKeyEvent(
                new KeyEvent(now, now, action, KeyEvent.KEYCODE_DPAD_CENTER, 0));
        }
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void whatIsTypedIsNotInTheReport()
    {
        press(box);
        for (String key : new String[] {"Q", "7", "Z"})
        {
            press(keyboard.findViewWithTag("semantic:keyboard:" + key));
        }
        assertEquals("the keys do type", "q7z", box.getText().toString().toLowerCase(java.util.Locale.ROOT));
        press(box);
        String actions = DiagnosticActions.joined();
        String record = flight().snapshot(SystemClock.elapsedRealtime());
        assertTrue(record, record.contains("owner_action"));
        for (String text : new String[] {actions, record})
        {
            assertFalse(text, text.matches("(?is).*(on |keyboard:)[q7z]\\b.*"));
            assertFalse("the box's own text: " + text, text.toLowerCase(java.util.Locale.ROOT).contains("q7z"));
        }
        assertEquals("nor the way from key to key: only onto the keyboard and off it", 3,
                     record.split("\"focus_navigation\"", -1).length - 1);
        assertEquals("one line for a whole word", 1, actions.split("a key of the keyboard", -1).length - 1);
    }

    /** The sketch of a page that goes with a report copied the connection form as it stood, the password included. */
    @Test
    public void theSketchOfAPageLeavesOutWhatWasTyped()
    {
        box.setText("open sesame");
        ConnectionFormPage form = new ConnectionFormPage(activity, (saved, called) -> {});
        String[] values = ReflectionHelpers.getField(form, "values");
        java.util.Arrays.fill(values, "open sesame");
        ReflectionHelpers.setField(form, "showPassword", true);
        ReflectionHelpers.callInstanceMethod(form, "refreshValues");
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(detached(box));
        page.addView(form);
        activity.setContentView(page);
        shadowOf(Looper.getMainLooper()).idle();
        page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 1920, 1080);
        String sketch = DiagnosticLooks.outline(page);
        assertTrue(sketch, sketch.contains("Password"));
        assertFalse(sketch, sketch.contains("sesame"));
    }

    private static View detached(View view)
    {
        ((ViewGroup) view.getParent()).removeView(view);
        return view;
    }

    @Test
    public void theAccountsNameIsNotInTheSketchEither()
    {
        activity.getSharedPreferences(InlineOpenSubtitles.CREDENTIALS, 0).edit()
            .putString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_USERNAME, "filmfan22")
            .putString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_PASSWORD, "x").commit();
        android.widget.TextView row = new android.widget.TextView(activity);
        row.setText("filmfan22   ›");
        activity.setContentView(row);
        shadowOf(Looper.getMainLooper()).idle();
        row.layout(0, 0, 600, 40);
        shadowOf(activity).setCurrentFocus(row);
        String sketch = DiagnosticLooks.outline(row);
        assertTrue(sketch, sketch.contains("an account name"));
        assertFalse(sketch, sketch.contains("filmfan22"));
        assertEquals("an account name   ›", DiagnosticActions.item(row));
    }
}
