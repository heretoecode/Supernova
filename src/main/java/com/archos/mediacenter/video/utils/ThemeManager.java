// Copyright 2025 Nova Video Player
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

import android.content.Context;
import androidx.core.content.ContextCompat;
import com.archos.mediacenter.video.R;

/** The few colours the older Leanback parts still ask for. There is one look; NOVA's blue and black themes are gone. */
public final class ThemeManager
{
    private static ThemeManager sInstance;
    private final Context mContext;

    private ThemeManager(Context context)
    {
        mContext = context.getApplicationContext();
    }

    public static synchronized ThemeManager getInstance(Context context)
    {
        if (sInstance == null)
            sInstance = new ThemeManager(context);
        return sInstance;
    }

    public int getGridItemBackgroundColor()
    {
        return ContextCompat.getColor(mContext, R.color.theme_grid_item_slate);
    }

    public int getLeanbackHeaderColor()
    {
        return ContextCompat.getColor(mContext, R.color.theme_header_slate);
    }

    public int getDetailsPrimaryColor()
    {
        return ContextCompat.getColor(mContext, R.color.theme_details_primary_slate);
    }

    public int getSearchAffordanceColor()
    {
        return ContextCompat.getColor(mContext, R.color.theme_search_affordance_slate);
    }
}
