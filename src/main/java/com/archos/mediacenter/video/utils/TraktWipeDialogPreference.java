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

package com.archos.mediacenter.video.utils;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.leanback.LossWarning;
import java.util.List;

import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.PreferenceManager;
import android.util.AttributeSet;

/** Provides a preference action for clearing Trakt data. */
public class TraktWipeDialogPreference extends Preference {
    public TraktWipeDialogPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }
    public TraktWipeDialogPreference(Context context, AttributeSet attrs,
            int defStyle) {
        super(context, attrs, defStyle);
    }
    /**
     * R284: the row says it asks first, and now does. It forgets the sign-in and what Trakt told Supernova; what is on
     * Trakt is only ever removed from Clear viewing history.
     */
    protected void onClick() {
        LossWarning.show(getContext(), "Remove Supernova's data from Trakt?",
                         "Supernova signs out and forgets what Trakt told it. Your watched history on Trakt stays: "
                             + "Clear viewing history can remove that.",
                         List.of(), "Remove", none -> {
                             Trakt.wipePreferences(PreferenceManager.getDefaultSharedPreferences(getContext()), false);
                             new TraktService.Client(getContext(), null, false).wipe();
                             notifyChanged();
                         });
    }

}
