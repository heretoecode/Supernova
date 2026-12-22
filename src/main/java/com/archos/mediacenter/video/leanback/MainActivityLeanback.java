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

package com.archos.mediacenter.video.leanback;

import static com.archos.filecorelibrary.FileUtils.hasManageExternalStoragePermission;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;

import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.activity.BackEventCompat;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.preference.PreferenceManager;
import androidx.annotation.NonNull;

import android.view.KeyEvent;
import android.view.ViewConfiguration;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.DensityTweak;
import com.archos.mediacenter.video.EntryActivity;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.UiModePolicy;
import com.archos.mediacenter.video.browser.BootupRecommandationService;
import com.archos.mediacenter.video.browser.PermissionChecker;
import com.archos.mediacenter.video.leanback.onboarding.FileAccess;
import com.archos.mediacenter.video.leanback.onboarding.Onboarding;
import com.archos.mediacenter.video.leanback.settings.SettingsActivity;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenOpen;
import com.archos.mediaprovider.video.LoaderUtils;

import com.archos.mediascraper.AutoScrapeService;
import com.archos.environment.ArchosUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Hosts the TV home screen and handles navigation to settings. */
public class MainActivityLeanback extends LeanbackActivity {

    private static final Logger log = LoggerFactory.getLogger(MainActivityLeanback.class);

    public static final int ACTIVITY_REQUEST_CODE_PREFERENCES = 101;

    private String mCurrentUiModeLeanback;
    private PermissionChecker mPermissionChecker;

    private final ActivityResultLauncher<Intent> preferencesLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == VideoPreferencesCommon.ACTIVITY_RESULT_UI_MODE_CHANGED) {
                    String newUiModeLeanback = PreferenceManager.getDefaultSharedPreferences(this)
                            .getString(UiModePolicy.UI_CHOICE_LEANBACK_KEY, "-");
                    if (!newUiModeLeanback.equals(mCurrentUiModeLeanback)) {
                        finish();
                        startActivity(new Intent(this, EntryActivity.class));
                    }
                    mCurrentUiModeLeanback = null;
                } else if (result.getResultCode() == VideoPreferencesCommon.ACTIVITY_RESULT_UI_ZOOM_CHANGED) {
                    new DensityTweak(this).forceDensityDialogAtNextStart();
                    finish();
                    startActivity(new Intent(this, EntryActivity.class));
                }
            });

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // Onboarding asks in its own words and carries on whatever the answer: never the old Exit question.
        if (requestCode == FileAccess.REQUEST)
            return;
        mPermissionChecker.onRequestPermissionsResult(requestCode, permissions, grantResults, this);
    }
    @Override
    public void onResumeFragments(){
        if (log.isDebugEnabled()) log.debug("onResumeFragments");
        super.onResumeFragments();
        CustomApplication.loadLocale(getResources());

        new DensityTweak(this)
                .applyUserDensity();
        // Until Supernova is set up, access to the files is onboarding's Step 1 (ONBOARDING.md `02`).
        if (!Onboarding.neededOnHome(this))
            mPermissionChecker.checkAndRequestPermission(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // singleTask reuses this activity when a secondary screen selects a section.
        setIntent(intent);
        MainFragment browse = (MainFragment) getSupportFragmentManager()
                .findFragmentById(R.id.main_browse_fragment);
        if (browse != null) browse.consumePreviewNavigation();
        HomeScreenOpen.sayGone(this);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        log.warn("onCreate: MainActivityLeanback instance created: {}", this.hashCode());
        
        ((CustomApplication) getApplication()).loadLocale();

        super.onCreate(savedInstanceState);
        getWindow().setBackgroundDrawable(new PreviewStartupSurface(this));
        // P46: back on Home after something went wrong; say so once.
        getWindow().getDecorView().post(() -> CrashSafetyNet.consumeNotice(this));
        HomeScreenOpen.sayGone(this);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            private long mBackStartedAt;

            @Override
            public void handleOnBackStarted(@NonNull BackEventCompat backEvent) {
                mBackStartedAt = SystemClock.elapsedRealtime();
            }

            @Override
            public void handleOnBackPressed() {
                long pressDuration = mBackStartedAt == 0
                        ? 0 : SystemClock.elapsedRealtime() - mBackStartedAt;
                mBackStartedAt = 0;
                if (pressDuration >= ViewConfiguration.getLongPressTimeout()) {
                    startPreferencesActivity();
                    return;
                }

                MainFragment browse = (MainFragment) getSupportFragmentManager().findFragmentById(R.id.main_browse_fragment);
                if(browse!=null&&browse.browserBack(MainActivityLeanback.this::finish))return;
                if (browse != null && browse.focusTopNavigation()) return;
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }

            @Override
            public void handleOnBackCancelled() {
                mBackStartedAt = 0;
            }
        });

        // Batch all SharedPreferences operations into single apply
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        SharedPreferences.Editor editor = prefs.edit();

        // Update uimode/uimode_leanback to reflect we're in leanback mode
        UiModePolicy.updateUiModePreferencesInEditor(this, editor);

        // If we are starting the Browser again, we aren't unpausing a Video
        editor.putBoolean("user_paused_video", false);

        // Apply all changes at once
        editor.apply();

        // Setup preferences before we start activities - read after batch write
        LoaderUtils.mMustHideWatchedVideo = prefs.getBoolean("hide_watched", false);
        LoaderUtils.mSmartRecentlyRows = prefs.getBoolean("smart_recently_rows", false);

        UnavailablePosterBroadcastReceiver.registerReceiver(this);
        mPermissionChecker = new PermissionChecker(hasManageExternalStoragePermission(getApplicationContext()));
        new DensityTweak(this)
                .applyUserDensity()
                .showDensityChoiceIfNeeded();

        setContentView(R.layout.androidtv_root_activity);
        AutoScrapeService.registerObserver(this);

        // Defer heavy database operations until after window is visible
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(() -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                HomeScreen.started(MainActivityLeanback.this);
            else {
                Intent intent = new Intent(BootupRecommandationService.UPDATE_ACTION);
                intent.setPackage(ArchosUtils.getGlobalContext().getPackageName());
                sendBroadcast(intent);
            }
        });

    }


    @Override
    protected void onDestroy(){
        log.warn("onDestroy: MainActivityLeanback instance destroyed: {}", this.hashCode());
        UnavailablePosterBroadcastReceiver.unregisterReceiver(this);
        super.onDestroy();
    }

    /**
     * This method is called from VideoViewClickedListener.
     * This is ugly I know. It's because VideoViewClickedListener has lost a lot of context...
     */
    public void startPreferencesActivity() {
        // Save the uimode_leanback to check if it changed when back from preferences
        mCurrentUiModeLeanback = PreferenceManager.getDefaultSharedPreferences(this).getString(UiModePolicy.UI_CHOICE_LEANBACK_KEY, "-");
        preferencesLauncher.launch(new Intent(this, SettingsActivity.class));
    }

    // onKeyLongPress handles a BACK long-press (open settings shortcut), which has no
    // equivalent in OnBackPressedCallback/predictive-back (that API only covers single back
    // gestures/presses).
    @SuppressLint("GestureBackNavigation")
    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            startPreferencesActivity();
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }
}
