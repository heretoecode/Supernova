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

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.KeyEvent;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;

import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.search.VideoSearchActivity;
import com.archos.mediacenter.video.leanback.settings.TraktSignedOut;

/** Provides shared lifecycle and key handling for TV activities. */
public abstract class LeanbackActivity extends FragmentActivity {

    private final OnePress onePress = new OnePress();
    private final TraktSignedOut traktSignedOut = new TraktSignedOut(this);

    /**
     * 0.160.3: every settings file is held once for the whole app. Asked for through the app, a page that opens
     * takes that copy; asked for through the page, Android looked for the file on the disk again, on the screen's
     * own thread.
     */
    @Override
    public SharedPreferences getSharedPreferences(String name, int mode) {
        return getApplicationContext().getSharedPreferences(name, mode);
    }

    /** Back. A page opened from the Shield's home screen leads back there ({@link HomeScreen#closing}). */
    @Override
    public void finishAfterTransition() {
        HomeScreen.closing(this);
        super.finishAfterTransition();
    }

    @Override
    protected void onCreate(Bundle saved){
        super.onCreate(saved);
        ReopenMemory.homeInstead(this, saved);
    }

    @SuppressWarnings("deprecation") // every page that is opened still passes here
    @Override
    public void startActivityForResult(Intent intent, int request, @Nullable Bundle options) {
        if (!onePress.again(intent))
            super.startActivityForResult(intent, request, options);
    }

    /** #408 (R479): OK pressed a few times quickly opened the same panel as many times, one on top of another. */
    @SuppressLint("RestrictedApi") // Activity's own; only androidx's step between is not
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return OnePress.underAPanel(this, event) || super.dispatchKeyEvent(event);
    }

    @Override
    public void onResume(){
        super.onResume();
        onePress.back();
        traktSignedOut.listen();
        PageInFront.arrived(this);
    }

    @Override
    public void onPause(){
        super.onPause();
        traktSignedOut.rest();
    }

    /**
     * Catch the SEARCH key to launch our search instead of the Android TV general search
     * @param keyCode
     * @param event
     * @return
     */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_SEARCH) {
            Intent intent = new Intent(this, VideoSearchActivity.class);
            intent.putExtra(VideoSearchActivity.EXTRA_SEARCH_MODE, VideoSearchActivity.SEARCH_MODE_ALL);
            startActivity(intent);
            return true;
        }
        return super.onKeyDown(keyCode, event); // default
    }
}
