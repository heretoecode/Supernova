package com.archos.mediacenter.video.leanback.onboarding;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;

import androidx.annotation.ChecksSdkIntAtLeast;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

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
    private static final String REFUSED = "supernova_files_access_refused";

    private FileAccess()
    {
    }

    public static boolean allowed(Context context)
    {
        if (wholeAccess() && Environment.isExternalStorageManager())
        {
            return true;
        }
        return (!wholeAccess() || !opens(context, screen(context)))
            && ContextCompat.checkSelfPermission(context, permission()) == PackageManager.PERMISSION_GRANTED;
    }

    /** Android lets Supernova see the videos here, all files or the videos alone. */
    public static boolean canSeeVideos(Context context)
    {
        return wholeAccess() && Environment.isExternalStorageManager()
            || ContextCompat.checkSelfPermission(context, permission()) == PackageManager.PERMISSION_GRANTED;
    }

    /** Access was asked for and not given, or taken away since; it isn't asked for again unasked (R464). */
    public static boolean refused(Context context)
    {
        return said(context).getBoolean(REFUSED, false) && !canSeeVideos(context);
    }

    /** Android's question was answered: a No is remembered, a Yes forgets it. */
    public static void answered(Context context)
    {
        said(context).edit().putBoolean(REFUSED, !canSeeVideos(context)).apply();
    }

    /** True once when an earlier No has become a Yes, in Android's settings say: there are videos to look at now. */
    public static boolean allowedSince(Context context)
    {
        boolean since = said(context).getBoolean(REFUSED, false) && canSeeVideos(context);
        if (since)
        {
            answered(context);
        }
        return since;
    }

    private static SharedPreferences said(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    /** Where it is allowed, in the words of this Android. */
    public static String how(Context context)
    {
        return wholeAccess() && opens(context, screen(context))
            ? "Android's own page for Supernova has one switch for it: Allow access to manage all files."
            : "Allow it on Supernova's page in Android's settings, under Permissions.";
    }

    /** Opens the place where it is allowed: the one switch, Android's question while it still asks, else settings. */
    public static void allow(Activity activity)
    {
        boolean oneSwitch = wholeAccess() && opens(activity, screen(activity));
        if (!oneSwitch && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission()))
        {
            ActivityCompat.requestPermissions(activity, new String[] {permission()}, REQUEST);
            return;
        }
        // Some televisions lack one or another of these pages.
        Intent[] pages = {oneSwitch ? screen(activity) : information(activity), information(activity),
                          new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
                          new Intent(Settings.ACTION_SETTINGS)};
        for (Intent page : pages)
        {
            try
            {
                activity.startActivity(page);
                return;
            }
            catch (ActivityNotFoundException | SecurityException missing)
            {
                Diagnostics.error("access_settings_page_missing", missing);
            }
        }
    }

    /** Opens Android's screen, or its question; false when neither could be shown. */
    static boolean ask(Activity activity)
    {
        PermissionChecker.askedElsewhere(activity);
        if (!wholeAccess())
        {
            ActivityCompat.requestPermissions(activity, new String[] {permission()}, REQUEST);
            return true;
        }
        // A device without the one-switch page has Supernova's own page in Android's settings, where the switch is too.
        for (Intent page : new Intent[] {screen(activity), information(activity)})
        {
            try
            {
                activity.startActivity(page);
                return true;
            }
            catch (ActivityNotFoundException | SecurityException refused)
            {
                Diagnostics.error("onboarding_access_screen_refused", refused);
            }
        }
        return false;
    }

    /** This Android keeps access to all files behind a switch of its own. */
    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.R)
    private static boolean wholeAccess()
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            && CustomApplication.isManageExternalStoragePermissionInManifest();
    }

    private static boolean opens(Context context, Intent page)
    {
        return page.resolveActivity(context.getPackageManager()) != null;
    }

    private static Intent information(Context context)
    {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                          Uri.parse("package:" + context.getPackageName()));
    }

    @RequiresApi(Build.VERSION_CODES.R)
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
