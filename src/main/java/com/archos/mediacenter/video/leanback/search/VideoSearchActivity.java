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

package com.archos.mediacenter.video.leanback.search;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.speech.RecognizerIntent;
import android.view.WindowManager;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;

import android.view.KeyEvent;

import com.archos.mediacenter.video.leanback.OnePress;
import com.archos.mediacenter.video.leanback.PageInFront;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.ReopenMemory;

import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Hosts TV video search and preserves its navigation state. */
public class VideoSearchActivity extends FragmentActivity {
    private final OnePress onePress = new OnePress();
    private PreviewSearch previewSearch;
    private boolean newSearchIntent;
    private final ActivityResultLauncher<Intent> voice =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null && previewSearch != null) {
                ArrayList<String> words = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (words != null && !words.isEmpty())
                    previewSearch.acceptVoice(words.get(0));
            }
        });

    private static final Logger log = LoggerFactory.getLogger(VideoSearchActivity.class);

    public static final String EXTRA_SEARCH_MODE = "searchMode";
    public static final int SEARCH_MODE_ALL = 0;
    public static final int SEARCH_MODE_MOVIE = 1;
    public static final int SEARCH_MODE_EPISODE = 3;
    public static final int SEARCH_MODE_NON_SCRAPED = 2;

    /** 0.160.3: the app's one copy of each settings file, as every other page (LeanbackActivity). */
    @Override
    public SharedPreferences getSharedPreferences(String name, int mode) {
        return getApplicationContext().getSharedPreferences(name, mode);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (savedInstanceState != null && savedInstanceState.getBoolean("new_search_intent", false)) {
            savedInstanceState = null;
        }
        super.onCreate(savedInstanceState);
        ReopenMemory.homeInstead(this, savedInstanceState);

        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        int mode = getIntent().getIntExtra(EXTRA_SEARCH_MODE, SEARCH_MODE_ALL);
        previewSearch = new PreviewSearch(this, mode, savedInstanceState);
        if (savedInstanceState == null)
            previewSearch.acceptVoice(SearchIntentContract.query(getIntent()));
        TopNavigation nav = new TopNavigation(this, previewSearch, index -> {
            if (index == 5)
                previewSearch.focusQuery();
            else
                TopNavigation.leave(this, index);
        }, previewSearch::atTop);
        nav.selectTab(5);
        nav.setScrolled(true);
        setContentView(nav);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }

    @SuppressWarnings("deprecation") // every page that is opened still passes here
    @Override
    public void startActivityForResult(Intent intent, int request, @Nullable Bundle options) {
        if (!onePress.again(intent))
            super.startActivityForResult(intent, request, options);
    }

    /** Voice search with the Shield remote's microphone (the keyboard's Voice key and the Search button). */
    public void startVoice() {
        if (previewSearch != null && previewSearch.listen())
            return;
        voiceScreen();
    }

    /** No speech service for "Listening…" in the field: Android's own voice screen. */
    private void voiceScreen() {
        Intent speak = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speak.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        try {
            voice.launch(speak);
        } catch (ActivityNotFoundException unavailable) {
            if (previewSearch != null)
                previewSearch.focusQuery();
        }
    }

    /**
     * Catch the SEARCH key so that the general Android TV search is not launched.
     * Try to relaunch the AVP search instead
     * @param keyCode
     * @param event
     * @return
     */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_SEARCH && previewSearch != null) {
            startVoice();
            return true;
        }
        return super.onKeyDown(keyCode, event); // default
    }
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        newSearchIntent = true;
        recreate();
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != PreviewSearch.VOICE_PERMISSION || previewSearch == null)
            return;
        boolean granted = results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (granted)
            previewSearch.listen();
        else
            voiceScreen();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (previewSearch != null) {
            previewSearch.save(state);
        }
        state.putBoolean("new_search_intent", newSearchIntent);
    }
    @Override
    protected void onResume() {
        super.onResume();
        onePress.back();
        PageInFront.arrived(this);
        if (previewSearch != null)
            previewSearch.resumed();
    }

    @SuppressLint("RestrictedApi") // Activity's own; only androidx's step between is not
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return OnePress.underAPanel(this, event) || super.dispatchKeyEvent(event);
    }

    @Override
    protected void onPause() {
        if (previewSearch != null)
            previewSearch.paused();
        // to avoid ACRA report on AFM (amazon)
        // RuntimeException: Unable to pause activity {VideoSearchActivity}:
        // IllegalArgumentException: Service not registered: android.speech.SpeechRecognizer
        try {
            super.onPause();
        } catch (IllegalArgumentException e) {
            log.error("onPause caught IllegalArgumentException", e);
        }
    }
}
