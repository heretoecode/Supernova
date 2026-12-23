package com.archos.mediacenter.video.foundation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * R334 (deep audit, check 6): every way into Supernova from another app is one somebody needs, and is written here
 * with its reason. A new one without a reason fails the build.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class OpenDoorsTest
{
    private static final Map<String, String> DOORS = new TreeMap<>(Map.ofEntries(
        Map.entry("EntryActivity", "the launcher's way in"),
        Map.entry("MainActivityLeanback", "the TV launcher's way in"),
        Map.entry("PlayerActivity", "another app opens a video with Supernova"),
        Map.entry("QueryBrowserActivityVideo", "Android's \u201csearch for \u2026 in Supernova\u201d"),
        Map.entry("VideoSearchActivity", "Android's search hands a query over"),
        Map.entry("HomeScreenOpen", "the Shield's home screen opens a title; it checks the key each one carries"),
        Map.entry("HomeScreenPictures", "the Shield's home screen reads the pictures of its rows, and only those"),
        Map.entry("SupernovaDream", "Android starts the screensaver; only Android may")));

    @Test
    public void everyWayInHasAReason() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        PackageInfo all = app.getPackageManager().getPackageInfo(
            app.getPackageName(),
            PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES | PackageManager.GET_RECEIVERS
                | PackageManager.GET_PROVIDERS);
        Map<String, String> open = new TreeMap<>();
        for (ComponentInfo[] kind : new ComponentInfo[][] {
                 all.activities, all.services, all.receivers, all.providers})
        {
            for (ComponentInfo one : kind == null ? new ComponentInfo[0] : kind)
            {
                boolean ours = one.name.startsWith("com.archos.");
                if (one.exported && ours)
                {
                    String name = one.name.substring(one.name.lastIndexOf('.') + 1);
                    open.put(name, DOORS.getOrDefault(name, "no reason written"));
                }
            }
        }
        assertEquals(DOORS, open);
    }

    @Test
    public void theScreensaverIsAndroidsAlone() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        for (ServiceInfo service : app.getPackageManager()
                 .getPackageInfo(app.getPackageName(), PackageManager.GET_SERVICES).services)
        {
            if (service.name.endsWith(".SupernovaDream"))
            {
                assertEquals("android.permission.BIND_DREAM_SERVICE", service.permission);
            }
        }
    }

    /** NOVA's own video list, which another app's "choose a video" opened, is gone. */
    @Test
    public void nobodyIsOfferedNovasVideoList()
    {
        Application app = RuntimeEnvironment.getApplication();
        Intent choose = new Intent(Intent.ACTION_GET_CONTENT).setType("video/*").addCategory(Intent.CATEGORY_OPENABLE)
            .setPackage(app.getPackageName());
        assertEquals(List.of(), app.getPackageManager().queryIntentActivities(choose, 0));
    }

    /** Settings, history and the library are read by Supernova alone. */
    @Test
    public void nothingButTheRowsPicturesCanBeRead() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        for (ProviderInfo provider : app.getPackageManager()
                 .getPackageInfo(app.getPackageName(), PackageManager.GET_PROVIDERS).providers)
        {
            assertTrue(provider.name, !provider.exported || provider.name.endsWith(".HomeScreenPictures"));
        }
    }
}
