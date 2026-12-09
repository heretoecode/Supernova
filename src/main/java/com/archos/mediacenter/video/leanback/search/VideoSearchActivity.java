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

import android.content.ActivityNotFoundException;
import android.speech.RecognizerIntent;
import android.view.WindowManager;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import android.content.Intent;
import android.os.Bundle;
import androidx.leanback.app.SearchSupportFragment;
import androidx.fragment.app.FragmentActivity;

import android.view.KeyEvent;

import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.MainActivityLeanback;
import com.archos.mediacenter.video.leanback.TopNavigation;

import com.archos.mediacenter.video.leanback.settings.SettingsActivity;
import com.archos.mediacenter.video.leanback.settings.VideoSettingsActivity;
import java.util.ArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/** Hosts TV video search and preserves its navigation state. */
public class VideoSearchActivity extends FragmentActivity {

    private PreviewSearch previewSearch;
    private boolean newSearchIntent;
    private final ActivityResultLauncher<Intent> voice = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
        if(result.getResultCode()==RESULT_OK&&result.getData()!=null&&previewSearch!=null){ArrayList<String> words=result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(words!=null&&!words.isEmpty())previewSearch.acceptVoice(words.get(0));}
    });

    private static final Logger log = LoggerFactory.getLogger(VideoSearchActivity.class);

    public static final String EXTRA_SEARCH_MODE = "searchMode";
    public static final int SEARCH_MODE_ALL = 0;
    public static final int SEARCH_MODE_MOVIE = 1;
    public static final int SEARCH_MODE_EPISODE = 3;
    public static final int SEARCH_MODE_NON_SCRAPED = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (savedInstanceState != null && savedInstanceState.getBoolean("new_search_intent", false)) {
            savedInstanceState = null;
        }
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        String action = intent != null ? intent.getAction() : null;
        if (Intent.ACTION_VIEW.equals(action) && intent.getData() != null) {
            startActivity(SearchIntentContract.detailsIntent(this, intent));
            finish();
            return;
        }

        if(PreferenceManager.getDefaultSharedPreferences(this).getBoolean("try_new_ui",false)){
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
            previewSearch=new PreviewSearch(this,getIntent().getIntExtra(EXTRA_SEARCH_MODE,SEARCH_MODE_ALL),savedInstanceState);
            if (savedInstanceState == null) previewSearch.acceptVoice(SearchIntentContract.query(intent));
            TopNavigation nav = new TopNavigation(this, previewSearch, index -> {
                if (index == 5) {
                    previewSearch.focusQuery();
                    return;
                }
                if (index == 4) {
                    startActivity(new Intent(this, SettingsActivity.class));
                    return;
                }
                Intent home = new Intent(this, MainActivityLeanback.class)
                    .putExtra("preview_tab", index)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(home);
                finish();
            }, previewSearch::atTop);
            nav.selectTab(5);
            nav.setScrolled(true);
            setContentView(nav);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            return;
        }

        setContentView(R.layout.androidtv_search_activity);

        Bundle args = new Bundle();
        args.putInt(EXTRA_SEARCH_MODE, getIntent().getIntExtra(EXTRA_SEARCH_MODE, SEARCH_MODE_ALL));
        args.putString(android.app.SearchManager.QUERY, SearchIntentContract.query(intent));

        VideoSearchFragment frag = new VideoSearchFragment();
        frag.setArguments(args);
        if (getSupportFragmentManager().findFragmentById(R.id.video_search_fragment) == null) {
            getSupportFragmentManager().beginTransaction().add(R.id.video_search_fragment, frag).commit();
        }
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
        if (event.getKeyCode() == KeyEvent.KEYCODE_SEARCH) {
            Fragment f = getSupportFragmentManager().findFragmentById(R.id.video_search_fragment);
            if (f instanceof SearchSupportFragment) {
                ((SearchSupportFragment)f).startRecognition();
                return true;
            }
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
    protected void onPause() {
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
