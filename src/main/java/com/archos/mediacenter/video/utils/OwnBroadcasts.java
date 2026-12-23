package com.archos.mediacenter.video.utils;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Build;

/**
 * Hears Supernova's own messages and nobody else's (R334). Below Android 13 a plain registerReceiver hears every
 * other app too, so there the sender must hold the permission only Supernova has.
 */
public final class OwnBroadcasts
{
    /** Declared for every app by androidx.core, for its own messages; another app can't hold it. */
    private static final String OWN_ONLY = ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION";

    private OwnBroadcasts()
    {
    }

    public static String permission(Context context)
    {
        return context.getPackageName() + OWN_ONLY;
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag") // below Android 13 there is no flag; the permission does it
    public static void listen(Context context, BroadcastReceiver receiver, IntentFilter filter)
    {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
            return;
        }
        context.registerReceiver(receiver, filter, permission(context), null);
    }
}
