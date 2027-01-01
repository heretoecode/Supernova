package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.Button;
import com.archos.mediacenter.video.leanback.details.PreviewShowActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsActivity;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;

/** #408 (R479): OK pressed a few times quickly opened a title's Details as many times, one on top of another. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R479OnePressTest
{
    /** A page of the app, with nothing on it. */
    public static final class Page extends LeanbackActivity
    {
    }

    private static Intent details(Page page)
    {
        return new Intent(page, VideoDetailsActivity.class);
    }

    private static Intent next(Page page)
    {
        return shadowOf(page).getNextStartedActivity();
    }

    @Test
    public void fiveQuickPressesOpenItOnce()
    {
        Page page = Robolectric.buildActivity(Page.class).setup().get();
        for (int i = 0; i < 5; i++)
        {
            page.startActivity(details(page));
            ShadowSystemClock.advanceBy(Duration.ofMillis(200));
        }
        assertNotNull(next(page));
        assertNull("once is enough", next(page));
    }

    @Test
    public void backHereTheNextPressCountsAgain()
    {
        ActivityController<Page> life = Robolectric.buildActivity(Page.class).setup();
        Page page = life.get();
        page.startActivity(details(page));
        assertNotNull(next(page));
        life.pause().stop().restart().start().resume();
        page.startActivity(details(page));
        assertNotNull(next(page));
    }

    @Test
    public void anotherPageOrAnotherAppIsNoSecondPress()
    {
        Page page = Robolectric.buildActivity(Page.class).setup().get();
        page.startActivity(details(page));
        page.startActivity(new Intent(page, PreviewShowActivity.class));
        page.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/a")));
        page.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/a")));
        int opened = 0;
        while (next(page) != null)
        {
            opened++;
        }
        assertEquals(4, opened);
    }

    @Test
    public void aPageThatNeverCameCanBeAskedForAgain()
    {
        Page page = Robolectric.buildActivity(Page.class).setup().get();
        page.startActivity(details(page));
        assertNotNull(next(page));
        ShadowSystemClock.advanceBy(Duration.ofSeconds(9));
        page.startActivity(details(page));
        assertNotNull(next(page));
    }

    /** Five quick presses on a button that opens a panel, all of them before the panel has the remote. */
    @Test
    public void fiveQuickPressesOpenOnePanel()
    {
        Page page = Robolectric.buildActivity(Page.class).setup().visible().get();
        Button button = new Button(page);
        button.setFocusableInTouchMode(true);
        int[] opened = {0};
        button.setOnClickListener(pressed ->
        {
            opened[0]++;
            PreviewDialog.create(page).show();
        });
        page.setContentView(button);
        shadowOf(Looper.getMainLooper()).idle();
        button.requestFocus();
        for (int i = 0; i < 5; i++)
        {
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
            page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertEquals(1, opened[0]);
        PreviewDialog.top(page).dismiss();
        page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
        page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("closed again, it opens again", 2, opened[0]);
    }

    /** Filters › Watched, struck five times: its list stood there twice. */
    @Test
    public void norDoesAPanelOpenAnotherTwice()
    {
        Page page = Robolectric.buildActivity(Page.class).setup().visible().get();
        Dialog filters = PreviewDialog.create(page);
        Button watched = new Button(page);
        watched.setFocusableInTouchMode(true);
        int[] opened = {0};
        watched.setOnClickListener(pressed ->
        {
            opened[0]++;
            PreviewDialog.create(page).show();
        });
        filters.setContentView(watched);
        filters.show();
        shadowOf(Looper.getMainLooper()).idle();
        watched.requestFocus();
        for (int i = 0; i < 5; i++)
        {
            ok(filters);
        }
        assertEquals(1, opened[0]);
        PreviewDialog.top(page).dismiss();
        ok(filters);
        assertEquals("closed again, it opens again", 2, opened[0]);
    }

    private static void ok(Dialog panel)
    {
        panel.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
        panel.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        shadowOf(Looper.getMainLooper()).idle();
    }
}
