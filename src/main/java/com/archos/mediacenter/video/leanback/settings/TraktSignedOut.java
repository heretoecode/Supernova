package com.archos.mediacenter.video.leanback.settings;

import android.app.Activity;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.SystemClock;

import androidx.core.content.ContextCompat;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PlayQuestion;
import com.archos.mediacenter.video.people.Viewer;

/**
 * Trakt has ended the sign-in of whoever is watching: its password was changed, or Supernova's access was taken back.
 * Says so on whichever page is open, at most every few hours, and offers to sign in again (R333; it was NOVA's own
 * pop-up, leading to NOVA's sign-in page).
 */
public final class TraktSignedOut extends BroadcastReceiver
{
    private static final int WIDTH_DP = 380;
    /** When it was last asked, on the device's running clock; below nought: not since the app started. */
    private static long asked = -1;
    private final Activity page;
    private Dialog question;

    public TraktSignedOut(Activity page)
    {
        this.page = page;
    }

    /** While the page is in front. */
    public void listen()
    {
        ContextCompat.registerReceiver(page, this, new IntentFilter(Trakt.TRAKT_ISSUE_REFRESH_TOKEN),
                                       ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    public void rest()
    {
        page.unregisterReceiver(this);
    }

    @Override
    public void onReceive(Context context, Intent intent)
    {
        long now = SystemClock.elapsedRealtime();
        boolean justAsked = asked >= 0 && now - asked < Trakt.ASK_RELOG_FREQUENCY;
        if (justAsked || page.isFinishing() || question != null && question.isShowing())
        {
            return;
        }
        asked = now;
        Diagnostics.event("trakt_signed_out_asked");
        question = new PlayQuestion(page, "trakt.signedout", "Trakt has signed you out",
                                    "What you watch isn’t sent to Trakt until you sign in again.",
                                    "Your history in Supernova stays as it is.")
            .answer("trakt.signin.again", "Sign in", "people",
                    () -> TraktSignIn.show(page, Viewer.id(page), null))
            .answer("trakt.signin.later", "Not now", "history", () -> {
            })
            .show(WIDTH_DP);
    }

    static void forgetForTest()
    {
        asked = -1;
    }
}
