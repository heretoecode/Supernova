// Copyright 2017 Archos SA
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.browser;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.files.AccessBox;
import com.archos.mediacenter.video.leanback.onboarding.FileAccess;
import com.archos.mediacenter.video.player.PlaybackSourceKind;
import com.archos.mediaprovider.ArchosMediaIntent;
import com.archos.mediaprovider.video.VideoStoreImportService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;


/**
 * Created by alexandre on 16/09/15.
 */
public class PermissionChecker {

    private static final Logger log = LoggerFactory.getLogger(PermissionChecker.class);

    private static boolean hasManageExternalStoragePermission = CustomApplication.isManageExternalStoragePermissionInManifest();

    private static final String ALL_FILES_ASKED = "supernova_all_files_access_asked";

    private static boolean allFilesAsked(Activity activity)
    {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity)
            .getBoolean(ALL_FILES_ASKED, false);
    }

    private static void markAllFilesAsked(Activity activity)
    {
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity)
            .edit()
            .putBoolean(ALL_FILES_ASKED, true)
            .apply();
    }

    /** Onboarding's Access to your files asked: the app doesn't ask again by itself. */
    public static void askedElsewhere(Activity activity)
    {
        markAllFilesAsked(activity);
    }

    private static final int PERM_REQ_RW = 1;
    private static final int PERM_REQ_MANAGE = 2;

    Activity mActivity;

    public boolean isDialogDisplayed = false;

    public PermissionChecker(boolean hasPermission) {
        hasManageExternalStoragePermission = hasPermission;
    }

    // Note: this activity exists on API>=31 for phones and API>=32 for TVs
    static boolean activityToRequestManageStorageExists = false;

    public interface PermissionListener{
        public void onPermissionGranted();
    }
    PermissionListener mListener;

    public void setListener(PermissionListener listener){
        mListener = listener;
    }

    /**
     * will create checker only when permission isn't granted ?
     * @param activity
     */

    public void checkAndRequestPermission(Activity activity) {
        mActivity= activity;
        if (FileAccess.allowedSince(activity)) {
            launchScan();
            return;
        }
        // A No stays a No until somebody asks: Files' This Device says what is missing (R464).
        if (FileAccess.refused(activity))
            return;

        if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: hasManageExternalStoragePermission={}, isDialogDisplayed={}", hasManageExternalStoragePermission, isDialogDisplayed);

        // MANAGE_EXTERNAL_STORAGE is supported for API>=30, needs to be granted by user on API>=31 via android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION that does not exist on Android TV until API>=34
        // WRITE_EXTERNAL_STORAGE is maxSdkVersion 29, auto-granted API<=22, requires explicit user permission 23<=API<=32, i.e. not required to be in manifest 30<=API<=32 but programmatically requested
        // READ_EXTERNAL_STORAGE is maxSdkVersion 32, auto-granted API<=22, requires explicit user permission 23<=API<=32
        // for API>=33 instead of using WRITE_EXTERNAL_STORAGE and READ_EXTERNAL_STORAGE, more granularity is required and READ_MEDIA_(VIDEO|AUDIO|IMAGE) need to be requested when MANAGE_EXTERNAL_STORAGE is not used
        // for API>=33, POST_NOTIFICATIONS permission is also required
        // Environment.isExternalStorageManager() used to check MANAGE_EXTERNAL_STORAGE is for API>=30
        // for API>=34 FOREGROUND_SERVICE_DATA_SYNC (not granted for nova by google (yay!) and FOREGROUND_SERVICE_MEDIA_PLAYBACK are required

        if (Build.VERSION.SDK_INT >= 30) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + mActivity.getPackageName()));
            activityToRequestManageStorageExists = intent.resolveActivity(mActivity.getPackageManager()) != null;
        } else {
            activityToRequestManageStorageExists = false;
        }
        if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: hasManageExternalStoragePermissionactivityToRequestManageStorageExists={}", activityToRequestManageStorageExists);

        // All files access is asked for once (owner, 12 Nov 2026): if it was refused, fall back to the media permissions
        // and do not ask again at every start.
        boolean allFilesRefused = Build.VERSION.SDK_INT >= 30 && allFilesAsked(activity)
            && !Environment.isExternalStorageManager();
        if(Build.VERSION.SDK_INT >= 30 && hasManageExternalStoragePermission && activityToRequestManageStorageExists
            && !allFilesRefused) { // MANAGE_EXTERNAL_STORAGE has it all and is introduced in API>=31 except for TV
            if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: is MANAGE_EXTERNAL_STORAGE granted? {}", Environment.isExternalStorageManager());
            if (!isDialogDisplayed && !Environment.isExternalStorageManager()) {
                if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: requesting MANAGE_EXTERNAL_STORAGE");
                if(Build.VERSION.SDK_INT >= 34) { // Need FOREGROUND_SERVICE_DATA_* too
                    ActivityCompat.requestPermissions(
                            activity,
                            new String[]{ // MANAGE_EXTERNAL_STORAGE provides READ thus no need to ask both except for legacy code?
                                    Manifest.permission.MANAGE_EXTERNAL_STORAGE,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                    Manifest.permission.RECORD_AUDIO,
                                    //Manifest.permission.FOREGROUND_SERVICE_DATA_SYNC,
                                    Manifest.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK
                            },
                            PERM_REQ_MANAGE
                    );
                    markAllFilesAsked(activity);
                    isDialogDisplayed = true;
                } else {
                    if (Build.VERSION.SDK_INT >= 33) { // Need POST_NOTIFICATIONS too
                        ActivityCompat.requestPermissions(
                                activity,
                                new String[]{ // MANAGE_EXTERNAL_STORAGE provides READ thus no need to ask both except for legacy code?
                                        Manifest.permission.MANAGE_EXTERNAL_STORAGE,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                        Manifest.permission.RECORD_AUDIO
                                },
                                PERM_REQ_MANAGE
                        );
                        markAllFilesAsked(activity);
                        isDialogDisplayed = true;
                    } else {
                        ActivityCompat.requestPermissions(
                                activity,
                                new String[]{ // MANAGE_EXTERNAL_STORAGE provides READ thus no need to ask both except for legacy code?
                                        Manifest.permission.MANAGE_EXTERNAL_STORAGE,
                                        Manifest.permission.RECORD_AUDIO
                                },
                                PERM_REQ_MANAGE
                        );
                        markAllFilesAsked(activity);
                        isDialogDisplayed = true;
                    }
                }
            }
        } else {

            if (Build.VERSION.SDK_INT >= 34) { // API>=33 no WRITE_EXTERNAL_STORAGE and READ_EXTERNAL_STORAGE needs extra media granularity
                if (!isDialogDisplayed && ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                    if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: API>=33 requesting READ_MEDIA_VIDEO");
                    ActivityCompat.requestPermissions(
                            activity,
                            new String[]{
                                    Manifest.permission.READ_MEDIA_VIDEO,
                                    Manifest.permission.READ_MEDIA_IMAGES,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                    Manifest.permission.RECORD_AUDIO,
                                    //Manifest.permission.FOREGROUND_SERVICE_DATA_SYNC,
                                    Manifest.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK
                            },
                            PERM_REQ_RW
                    );
                    isDialogDisplayed = true;
                }
            } else {
                if (Build.VERSION.SDK_INT >= 33) { // API>=33 no WRITE_EXTERNAL_STORAGE and READ_EXTERNAL_STORAGE needs extra media granularity
                    if (!isDialogDisplayed && ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                        if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: API>=33 requesting READ_MEDIA_VIDEO");
                        ActivityCompat.requestPermissions(
                                activity,
                                new String[]{
                                        Manifest.permission.READ_MEDIA_VIDEO,
                                        Manifest.permission.READ_MEDIA_IMAGES,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                        Manifest.permission.RECORD_AUDIO
                                },
                                PERM_REQ_RW
                        );
                        isDialogDisplayed = true;
                    }
                } else {
                    if (Build.VERSION.SDK_INT <= 29) { // 23<=API<=29 WRITE_EXTERNAL_STORAGE and READ_EXTERNAL_STORAGE auto-granted (READ should be auto-granted via WRITE)
                        if (!isDialogDisplayed && ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                            if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: 23<=API<30 requesting (READ|WRITE)_EXTERNAL_STORAGE");
                            ActivityCompat.requestPermissions(
                                    activity,
                                    new String[]{
                                            Manifest.permission.READ_EXTERNAL_STORAGE,
                                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                            Manifest.permission.RECORD_AUDIO
                                    },
                                    PERM_REQ_RW
                            );
                            isDialogDisplayed = true;
                        }
                    } else { // 30<=API<33 WRITE_EXTERNAL_STORAGE does nothing and is not in manifest thus only READ_EXTERNAL_STORAGE
                        if (!isDialogDisplayed && ContextCompat.checkSelfPermission(mActivity, android.Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                            if (log.isDebugEnabled()) log.debug("checkAndRequestPermission: 30<=API<33 requesting READ_EXTERNAL_STORAGE");
                            ActivityCompat.requestPermissions(
                                    activity,
                                    new String[]{
                                            Manifest.permission.READ_EXTERNAL_STORAGE,
                                            Manifest.permission.RECORD_AUDIO
                                    },
                                    PERM_REQ_RW
                            );
                            isDialogDisplayed = true;
                        }
                    }
                }
            }
        }
    }

    /** A film on this device needs Android's leave; one from a server or the web doesn't (#393). */
    public boolean mayPlay(Activity activity, Uri video)
    {
        return FileAccess.canSeeVideos(activity) || video != null && !PlaybackSourceKind.isLocal(activity, video);
    }

    /** The player asks only for a film it can't play without, and closes when the answer stays No. */
    public void checkToPlay(Activity activity, Uri video)
    {
        mActivity = activity;
        if (FileAccess.allowedSince(activity))
        {
            launchScan();
            return;
        }
        if (isDialogDisplayed || mayPlay(activity, video))
        {
            return;
        }
        if (FileAccess.refused(activity))
        {
            askInABox(activity);
        }
        else
        {
            checkAndRequestPermission(activity);
        }
    }

    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults, Activity activity)
    {
        if (log.isDebugEnabled())
            log.debug("onRequestPermissionsResult: requestCode {}, permissions {}, grantResults {}", requestCode,
                      Arrays.toString(permissions), Arrays.toString(grantResults));
        if (requestCode != PERM_REQ_RW && requestCode != PERM_REQ_MANAGE)
            return;
        mActivity = activity;
        // Only the videos matter here: a No to notifications or the microphone is no reason for a box.
        FileAccess.answered(activity);
        if (FileAccess.canSeeVideos(activity))
            launchScan();
        else
            askInABox(activity);
    }

    private void askInABox(Activity activity)
    {
        isDialogDisplayed = true;
        AccessBox.show(activity, allowing -> {
            isDialogDisplayed = false;
            // The player has nothing to show without it; anywhere else the page stays.
            if (!allowing && mListener != null)
                activity.finish();
        });
    }

    public void launchScan() {
        if (log.isDebugEnabled()) log.debug("launchScan: launching scan");
        // inform import service about the event
        Intent serviceIntent = new Intent(mActivity, VideoStoreImportService.class);
        ArchosUtils.addBreadcrumb("PermissionChecker.launchScan", "intent VideoStoreImportService action ACTION_VIDEO_SCANNER_STORAGE_PERMISSION_GRANTED");
        if (log.isDebugEnabled()) log.debug("launchScan: PermissionChecker.launchScan intent VideoStoreImportService action ACTION_VIDEO_SCANNER_STORAGE_PERMISSION_GRANTED");
        serviceIntent.setAction(ArchosMediaIntent.ACTION_VIDEO_SCANNER_STORAGE_PERMISSION_GRANTED);
        mActivity.startService(serviceIntent);
        if (mListener != null)
            mListener.onPermissionGranted();
        isDialogDisplayed = false;
    }
}
