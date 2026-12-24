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

package com.archos.mediacenter.video.player;

import android.content.Context;

import androidx.preference.PreferenceManager;



/** Manages private playback mode and its confirmation dialog. */
public class PrivateMode {

    private static String DONT_SHOW_PRIVATE_MODE_DIALOG = "dont_show_private_mode_dialog";
    private static boolean DONT_SHOW_PRIVATE_MODE_DIALOG_DEFAULT = false;

    private static final String PREF_PRIVATE_MODE = "PREF_PRIVATE_MODE";

    private static boolean mActivated = false;

    public static void init(Context context) {
        mActivated = PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(PREF_PRIVATE_MODE, false);
    }

    public static void setActive(Context context, boolean activate) {
        mActivated = activate;
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putBoolean(PREF_PRIVATE_MODE, mActivated).apply();
    }

    public static boolean isActive() {
        return mActivated;
    }
}
