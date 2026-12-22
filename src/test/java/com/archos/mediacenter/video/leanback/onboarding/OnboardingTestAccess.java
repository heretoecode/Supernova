package com.archos.mediacenter.video.leanback.onboarding;

import android.content.Context;

import java.io.File;

/** What the tests of Home need from onboarding's own package. */
public final class OnboardingTestAccess
{
    public static void appStarted()
    {
        Onboarding.restartForTest();
    }

    public static boolean addFolder(Context context, File folder)
    {
        return OnboardingPlaces.add(context, folder);
    }

    private OnboardingTestAccess()
    {
    }
}
