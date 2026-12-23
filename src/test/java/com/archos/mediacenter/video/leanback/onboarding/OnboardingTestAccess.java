package com.archos.mediacenter.video.leanback.onboarding;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.util.Collections;

/** What the tests of Home need from onboarding's own package. */
public final class OnboardingTestAccess
{
    public static void appStarted()
    {
        Onboarding.restartForTest();
    }

    /** Set-up had got this far when Home was closed. */
    public static void at(Context context, String path, String screen)
    {
        Onboarding.current().start(context, Onboarding.Path.valueOf(path), false);
        Onboarding.current().go(context, Onboarding.Screen.valueOf(screen));
    }

    public static boolean addFolder(Context context, File folder)
    {
        return OnboardingPlaces.use(context, Collections.emptyList(), Collections.singletonList(Uri.fromFile(folder)));
    }

    private OnboardingTestAccess()
    {
    }
}
