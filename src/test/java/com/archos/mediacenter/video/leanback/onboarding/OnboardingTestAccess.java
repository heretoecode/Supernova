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

    public static boolean addFolder(Context context, File folder)
    {
        return OnboardingPlaces.use(context, Collections.emptyList(), Collections.singletonList(Uri.fromFile(folder)));
    }

    private OnboardingTestAccess()
    {
    }
}
