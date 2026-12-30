package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** 0.160.6 item 2: the time from a press on the remote to the screen changing. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class RemoteDelayTest
{
    private Activity activity;
    private View root;

    @Before
    public void open()
    {
        Diagnostics.setEnabled(RuntimeEnvironment.getApplication(), true);
        activity = Robolectric.buildActivity(Activity.class).setup().get();
        root = activity.getWindow().getDecorView();
        ReflectionHelpers.callStaticMethod(Diagnostics.class, "watchKeys",
                                           ClassParameter.from(Activity.class, activity));
        shadowOf(Looper.getMainLooper()).idle();
        RemoteDelay.take();
    }

    @After
    public void close()
    {
        RemoteDelay.take();
        Diagnostics.setEnabled(RuntimeEnvironment.getApplication(), false);
    }

    private static KeyEvent key(int action, int code)
    {
        long now = SystemClock.uptimeMillis();
        return new KeyEvent(now, now, action, code, 0);
    }

    /** A press that takes this long to be handled, then the next picture. */
    private void press(int action, int code, long takes)
    {
        KeyEvent press = key(action, code);
        activity.getWindow().getCallback().dispatchKeyEvent(press);
        ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(takes));
        draw();
    }

    private void draw()
    {
        root.getViewTreeObserver().dispatchOnPreDraw();
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void aPressIsTimedUntilTheScreenChanges()
    {
        press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, 40);
        press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, 160);
        List<Object[]> lines = RemoteDelay.take();
        assertEquals(1, lines.size());
        Object[] line = lines.get(0);
        assertEquals("page", line[0]);
        assertEquals("Activity", line[1]);
        assertEquals("two presses", 2, line[3]);
        assertEquals("one of them slow", 1, line[5]);
        assertEquals(200L, line[7]);
        assertEquals("limit_ms", line[8]);
        assertEquals(100L, line[9]);
        assertEquals(160L, line[11]);
        String slower = KeyEvent.keyCodeToString(KeyEvent.KEYCODE_DPAD_RIGHT).replace("KEYCODE_", "");
        assertEquals("the slower of the two", slower, line[13]);
        assertTrue("the next minute starts empty", RemoteDelay.take().isEmpty());
    }

    @Test
    public void okIsTimedFromItsReleaseAndAHeldKeyOnce()
    {
        assertFalse(RemoteDelay.counts(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
        assertTrue(RemoteDelay.counts(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        assertTrue(RemoteDelay.counts(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
        assertFalse(RemoteDelay.counts(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
        long now = SystemClock.uptimeMillis();
        RemoteDelay.handled(root, new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, 3), "home");
        draw();
        assertTrue("a repeat of a held key is not another press", RemoteDelay.take().isEmpty());
    }

    /** R326: Back out of the player kept the whole player in memory until the next press. */
    @Test
    public void aPageClosedByThePressIsNotKept() throws InterruptedException
    {
        View closing = new View(activity);
        RemoteDelay.handled(closing, key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK), "player");
        assertSame(closing, RemoteDelay.waitedFor());
        closing = null;
        for (int tries = 0; tries < 50 && RemoteDelay.waitedFor() != null; tries++)
        {
            System.gc();
            Thread.sleep(20);
        }
        assertNull(RemoteDelay.waitedFor());
    }

    @Test
    public void aPressThatChangesNothingIsNotCounted()
    {
        activity.getWindow().getCallback().dispatchKeyEvent(key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
        ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(5_000));
        draw();
        assertTrue(RemoteDelay.take().isEmpty());
        draw();
        assertTrue("and nobody is left listening", RemoteDelay.take().isEmpty());
    }
}
