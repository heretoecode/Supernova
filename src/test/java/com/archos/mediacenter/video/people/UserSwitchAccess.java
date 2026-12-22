package com.archos.mediacenter.video.people;

import android.content.Context;

/** Another user watching at once, for tests in other packages. */
public final class UserSwitchAccess
{
    private UserSwitchAccess()
    {
    }

    public static void now(Context context, long user)
    {
        UserSwitch.now(context.getApplicationContext(), user);
    }
}
