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

import android.app.Activity;
import android.content.Intent;
import android.os.SystemClock;

import androidx.leanback.widget.OnItemViewClickedListener;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowPresenter;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.details.VideoDetailsActivity;
import com.archos.mediacenter.video.leanback.details.PreviewShowActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsFragment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Created by vapillon on 13/04/15.
 */
public class VideoViewClickedListener implements OnItemViewClickedListener {

    private static final Logger log = LoggerFactory.getLogger(VideoViewClickedListener.class);

    final private Activity mActivity;

    private static void traceVideoDetailsLaunch(long launchUptimeMs, String event) {
        if (log.isDebugEnabled()) {
            log.debug("details timing: event={}, sinceTapMs={}", event,
                    SystemClock.elapsedRealtime() - launchUptimeMs);
        }
    }

    public VideoViewClickedListener(Activity activity) {
        mActivity = activity;
    }

    @Override
    public void onItemClicked(Presenter.ViewHolder itemViewHolder, Object item, RowPresenter.ViewHolder rowViewHolder, Row row) {
        if (item instanceof Video) {
            showVideoDetails(mActivity, (Video) item, itemViewHolder, true, -1);
        }
        else if (item instanceof Tvshow) {
            showTvshowDetails(mActivity, (Tvshow) item, itemViewHolder);
        }
    }

    public static void showVideoDetails(Activity activity, Video video, Presenter.ViewHolder itemViewHolder, boolean forceSelection, long listId) {
        Intent intent = new Intent(activity, VideoDetailsActivity.class);
        intent.putExtra(VideoDetailsFragment.EXTRA_VIDEO, video);
        intent.putExtra(VideoDetailsFragment.EXTRA_LIST_ID, listId);
        intent.putExtra(VideoDetailsFragment.EXTRA_FORCE_VIDEO_SELECTION, forceSelection);
        // Details has no poster to fly to, so nothing flies: an unmatched transition would also spoil the way back.
        activity.startActivity(intent);
    }

    /** A show opens Supernova's own show Details (0.159.1 item 5; DETAILS.md). */
    public static void showTvshowDetails(Activity activity, Tvshow tvshow, Presenter.ViewHolder itemViewHolder) {
        activity.startActivity(PreviewShowActivity.intent(activity, tvshow));
    }
}
