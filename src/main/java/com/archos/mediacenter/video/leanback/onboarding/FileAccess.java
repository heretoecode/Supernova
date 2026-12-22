package com.archos.mediacenter.video.leanback.onboarding;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.PermissionChecker;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

/**
 * Access to the device's files, asked for once on onboarding's Step 1 (`onboarding-v5/tv/02`): Android's own All files
 * access screen where this Android has one, its one question where it hasn't. Never {@link PermissionChecker}'s screens.
 */
public final class FileAccess
{
    /** Our own question, so {@link PermissionChecker} (whose answer to a No is Exit) never hears about it. */
    public static final int REQUEST = 1610;

    private FileAccess()
    {
    }

    public static boolean allowed(Context context)
    {
        if (hasScreen(context))
        {
            return Environment.isExternalStorageManager();
        }
        return ContextCompat.checkSelfPermission(context, permission()) == PackageManager.PERMISSION_GRANTED;
    }

    /** Opens Android's screen, or its question; false when neither could be shown. */
    static boolean ask(Activity activity)
    {
        PermissionChecker.askedElsewhere(activity);
        if (hasScreen(activity))
        {
            try
            {
                activity.startActivity(screen(activity));
                return true;
            }
            catch (ActivityNotFoundException | SecurityException refused)
            {
                Diagnostics.error("onboarding_access_screen_refused", refused);
                return false;
            }
        }
        ActivityCompat.requestPermissions(activity, new String[] {permission()}, REQUEST);
        return true;
    }

    private static boolean hasScreen(Context context)
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            && CustomApplication.isManageExternalStoragePermissionInManifest()
            && screen(context).resolveActivity(context.getPackageManager()) != null;
    }

    private static Intent screen(Context context)
    {
        return new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                          Uri.parse("package:" + context.getPackageName()));
    }

    private static String permission()
    {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        {
            return Manifest.permission.READ_MEDIA_VIDEO;
        }
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? Manifest.permission.READ_EXTERNAL_STORAGE
                                                               : Manifest.permission.WRITE_EXTERNAL_STORAGE;
    }
}
