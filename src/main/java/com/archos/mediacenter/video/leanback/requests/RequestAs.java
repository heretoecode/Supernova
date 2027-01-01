package com.archos.mediacenter.video.leanback.requests;

import android.content.Context;
import android.view.View;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.SeerrUser;

import java.util.List;

/** Seerr's own users to request as, the chosen one ticked; "Me" is whoever the key belongs to. */
public final class RequestAs
{
    private RequestAs()
    {
    }

    /** Under {@code row}, the row that says who it is now. */
    public static void choose(Context context, View row, List<SeerrUser> found, Runnable chosen)
    {
        FloatingPanel list = new FloatingPanel(context, "Request as");
        list.under(row);
        int now = MediaServer.SEERR.requestAs(context);
        View focus = add(context, list, 0, "Me", "Whoever the API key belongs to", now, chosen);
        for (SeerrUser one : found)
        {
            View user = add(context, list, one.id, one.name, null, now, chosen);
            focus = now == one.id ? user : focus;
        }
        list.show(focus);
    }

    private static View add(Context context, FloatingPanel list, int user, String name, String second, int now,
                            Runnable chosen)
    {
        return list.choice("server.user." + user, "person", name, second, now == user, () -> {
            MediaServer.SEERR.requestAs(context, user, name);
            list.dismiss();
            chosen.run();
        });
    }
}
