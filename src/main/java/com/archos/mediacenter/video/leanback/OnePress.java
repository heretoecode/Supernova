package com.archos.mediacenter.video.leanback;

import android.content.ComponentName;
import android.content.Intent;
import android.os.SystemClock;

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

    /** This page is in front again. */
    public void back()
    {
        opening = null;
    }
}
