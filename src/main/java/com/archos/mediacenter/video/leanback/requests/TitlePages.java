package com.archos.mediacenter.video.leanback.requests;

import android.app.Activity;

import androidx.leanback.widget.Presenter;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.leanback.VideoViewClickedListener;
import com.archos.mediacenter.video.leanback.details.OutsideActivity;
import com.archos.mediacenter.video.requests.InLibrary;

/** #364: the page of a film or show from TMDB's number: the library's own where it is there, else the one outside it. */
public final class TitlePages
{
    private TitlePages()
    {
    }

    public static void open(Activity activity, String kind, long id, String name, String backdrop)
    {
        Base here = InLibrary.now().media(kind, id);
        if (here != null)
        {
            open(activity, here);
            return;
        }
        if (id > 0)
        {
            activity.startActivity(OutsideActivity.intent(activity, kind, id, name, backdrop));
        }
    }

    public static void open(Activity activity, Base here)
    {
        new VideoViewClickedListener(activity)
            .onItemClicked(new Presenter.ViewHolder(activity.getWindow().getDecorView()), here, null, null);
    }
}
