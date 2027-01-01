package com.archos.mediacenter.video.leanback;

import android.content.Context;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediacenter.video.requests.StopLooking;
import com.uwetrottmann.trakt5.entities.MovieIds;
import com.uwetrottmann.trakt5.entities.ShowIds;
import com.uwetrottmann.trakt5.entities.SyncItems;
import com.uwetrottmann.trakt5.entities.SyncMovie;
import com.uwetrottmann.trakt5.entities.SyncShow;

import java.util.Collection;

/**
 * #365: where else a title that is deleted is known: Radarr or Sonarr, which would fetch it again, and the owner's Trakt
 * watchlist (ARR_SPACE_NIGHT.md, `ideas-v1/tv/05`). They hear of it only once its files have gone.
 */
final class TitleServices
{
    /** Null for a video without a match: nobody else knows it. */
    private final MediaServer server;
    /** TMDB's number; 0 where it isn't known. */
    private final long online;
    private final String name;
    private final int year;
    /** The film or the whole show, not a part of one. */
    private final boolean whole;

    private TitleServices(MediaServer server, long online, String name, int year, boolean whole)
    {
        this.server = server;
        this.online = online;
        this.name = name;
        this.year = year;
        this.whole = whole;
    }

    /** @param whole all of its show is asked about; a film is always whole */
    static TitleServices of(Video title, long show, boolean whole)
    {
        if (title instanceof Movie)
        {
            Movie film = (Movie) title;
            return new TitleServices(MediaServer.RADARR, film.getOnlineId(), film.getName(), film.getYear(), true);
        }
        if (!(title instanceof Episode) || show <= 0)
        {
            return new TitleServices(null, 0, "", 0, false);
        }
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        if (library != null)
        {
            library = library.whole == null ? library : library.whole;
            for (PreviewLibraryLoader.Entry entry : library.shows)
            {
                if (entry.show == show)
                {
                    return new TitleServices(MediaServer.SONARR, entry.onlineId, entry.media.getName(), entry.year(),
                                             whole);
                }
            }
        }
        return new TitleServices(MediaServer.SONARR, 0, ((Episode) title).getShowName(), 0, whole);
    }

    /** With either server connected, what is deleted can be undone for six seconds, whatever it is. */
    static boolean undo(Context context)
    {
        return MediaServer.RADARR.connected(context) || MediaServer.SONARR.connected(context);
    }

    DeleteWarning.Services offered(Context context, boolean onTrakt)
    {
        String tell = PreferenceManager.getDefaultSharedPreferences(context).getString(Requests.TELL,
                                                                                       Requests.TELL_STOP);
        boolean told = server != null && server.connected(context) && !Requests.TELL_NOTHING.equals(tell);
        return new DeleteWarning.Services(told ? server.label : null, told && Requests.TELL_STOP.equals(tell),
                                          onTrakt && whole && online > 0, undo(context));
    }

    /** "Radarr will be told to stop looking for it", under the Undo notice; null when nobody is told. */
    String notice(DeleteWarning.Answer answer)
    {
        return answer.stopLooking() ? server.label + " will be told to stop looking for "
                                          + (server == MediaServer.RADARR ? "it" : "them") : null;
    }

    /**
     * Off the main thread, once the files have gone.
     *
     * @param episodes those of the show that went
     * @param all whether nothing of the show is left here
     * @return what went wrong, in plain words; null when nothing did
     */
    String tell(Context context, DeleteWarning.Answer answer, Collection<StopLooking.Episode> episodes, boolean all)
    {
        String problem = null;
        if (answer.stopLooking())
        {
            problem = server == MediaServer.RADARR
                ? StopLooking.film(context, online, name, year)
                : StopLooking.show(context, online, name, year, episodes, whole && all);
            Diagnostics.event("removed_told", "server", server.service(), "ok", problem == null);
            problem = problem == null ? null : server.label + " wasn't told, so it may fetch it again: " + problem;
        }
        if (answer.offWatchlist() && !offWatchlist(context) && problem == null)
        {
            problem = "Trakt didn't answer, so it may still be on your watchlist. Try again later.";
        }
        return problem;
    }

    private boolean offWatchlist(Context context)
    {
        SyncItems items = server == MediaServer.RADARR
            ? new SyncItems().movies(new SyncMovie().id(MovieIds.tmdb((int) online)))
            : new SyncItems().shows(new SyncShow().id(ShowIds.tmdb((int) online)));
        return new Trakt(context).markAs(Trakt.ACTION_UNWATCHLIST, items, false).status == Trakt.Status.SUCCESS;
    }
}
