package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.KeyEvent;

/**
 * #408 (R479): OK pressed twice before the next page stands in front opened that page twice, one on top of the other.
 * From one page each kind of page opens once, until one is back here.
 */
public final class OnePress
{
    /** A page that hasn't come by then isn't coming: the next press counts again. */
    private static final long LATEST_MS = 8_000;

    private ComponentName opening;
    private long since;

    /** True when this page is on its way already. */
    public boolean again(Intent intent)
    {
        ComponentName page = intent == null ? null : intent.getComponent();
        long now = SystemClock.uptimeMillis();
        if (page == null)
        {
            return false;
        }
        if (page.equals(opening) && now - since < LATEST_MS)
        {
            return true;
        }
        opening = page;
        since = now;
        return false;
    }

    /**
     * True for OK that comes to a page while one of its panels is open: it was pressed before the panel had the remote,
     * and would open the panel once more.
     */
    public static boolean underAPanel(Activity page, KeyEvent event)
    {
        return underAPanel(page, null, event);
    }

    /** The same for a {@code panel} that has opened another on top of itself. */
    static boolean underAPanel(Context page, Dialog panel, KeyEvent event)
    {
        boolean ok = event.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER || event.getKeyCode() == KeyEvent.KEYCODE_ENTER
            || event.getKeyCode() == KeyEvent.KEYCODE_BUTTON_A;
        if (!ok || event.getAction() != KeyEvent.ACTION_DOWN)
        {
            return false;
        }
        Dialog top = PreviewDialog.top(page);
        return top != null && top != panel;
    }

    /** This page is in front again. */
    public void back()
    {
        opening = null;
    }
}
