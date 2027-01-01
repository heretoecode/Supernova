package com.archos.mediacenter.video.leanback.details;

import com.archos.mediacenter.video.requests.SeerrTitle;
import com.archos.mediacenter.video.requests.TitleState;

/** #364: what the first button says on the page of a title that isn't in the library (`tv/03` and `tv/05`). */
final class OutsideWords
{
    private OutsideWords()
    {
    }

    /** "Request", "Season 1 · 43% · about 20 min", "Requested", "Waiting for approval". Pure. */
    static String button(SeerrTitle title)
    {
        if (title == null || title.state.free())
        {
            return "Request";
        }
        TitleState state = title.state;
        if (state.kind != TitleState.Kind.DOWNLOADING)
        {
            return state.words();
        }
        boolean one = title.show() && title.arriving.size() == 1 && title.arriving.get(0) > 0;
        String left = state.left();
        return (one ? "Season " + title.arriving.get(0) : "Downloading") + " · " + state.percent + "%"
            + (left.isEmpty() ? "" : " · " + left);
    }
}
