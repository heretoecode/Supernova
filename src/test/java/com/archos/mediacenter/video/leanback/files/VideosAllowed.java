package com.archos.mediacenter.video.leanback.files;

import android.Manifest;
import android.app.Application;

import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;

/** A made-up device whose owner let Supernova see its videos: without that, opening its storage asks for it (#393). */
public final class VideosAllowed
{
    private VideosAllowed()
    {
    }

    public static void give()
    {
        Shadows.shadowOf((Application) RuntimeEnvironment.getApplication())
            .grantPermissions(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE);
    }
}
