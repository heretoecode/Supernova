package com.archos.mediacenter.video.people;

import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.ViewingHistory;

import java.util.List;
import java.util.Locale;

/** What a title is called where users and tags are kept: tags belong to the film or the whole show. */
public final class Titles
{
    static final String FILM = "tmdb:movie:";
    static final String SHOW = "tmdb:tv:";

    private Titles()
    {
    }

    /** Null when nothing about it can be told apart (never seen on a scanned file). */
    public static String of(PreviewLibraryLoader.Entry entry)
    {
        if (entry == null)
        {
            return null;
        }
        if (entry.media instanceof Tvshow)
        {
            return show(entry.onlineId, ((Tvshow) entry.media).getName());
        }
        if (entry.media instanceof Episode)
        {
            return show(entry.onlineId, ((Episode) entry.media).getShowName());
        }
        if (entry.media instanceof Movie)
        {
            return movie(entry.onlineId, ((Video) entry.media).getFilePath());
        }
        return entry.media instanceof Video ? movie(0, ((Video) entry.media).getFilePath()) : null;
    }

    /** What a page has in its hand: a film, a show or one of its episodes; the library knows a show's number. */
    public static String of(Base media)
    {
        if (media instanceof Movie)
        {
            return movie(((Movie) media).getOnlineId(), ((Movie) media).getFilePath());
        }
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        long show = media instanceof Tvshow ? ((Tvshow) media).getTvshowId() : 0;
        PreviewLibraryLoader.Entry known = null;
        if (library != null)
        {
            // Among the shows first: there are far fewer of them than episodes.
            known = show > 0 ? find(library.shows, show, null) : null;
            known = known == null ? find(library.episodes, show, media) : known;
        }
        return of(known != null ? known : new PreviewLibraryLoader.Entry(media, 0, show, ""));
    }

    private static PreviewLibraryLoader.Entry find(List<PreviewLibraryLoader.Entry> among, long show, Base media)
    {
        long file = media instanceof Episode ? ((Episode) media).getId() : 0;
        for (PreviewLibraryLoader.Entry entry : among)
        {
            if (show > 0 ? entry.show == show
                         : media instanceof Episode && ((Episode) entry.media).getId() == file)
            {
                return entry;
            }
        }
        return null;
    }

    public static String of(VideoDbInfo info)
    {
        if (info.isShow)
        {
            return show(number(info.scraperShowId), info.scraperTitle);
        }
        return movie(number(info.scraperMovieId), info.uri == null ? null : info.uri.toString());
    }

    public static String show(long online, String name)
    {
        if (online > 0)
        {
            return SHOW + online;
        }
        return name == null || name.trim().isEmpty() ? null : "show:" + name.trim().toLowerCase(Locale.ROOT);
    }

    public static String movie(long online, String path)
    {
        return online > 0 ? FILM + online : ViewingHistory.identity(false, null, -1, -1, path);
    }

    /** True for a whole show. */
    public static boolean show(String title)
    {
        return title != null && (title.startsWith(SHOW) || title.startsWith("show:"));
    }

    private static long number(String text)
    {
        try
        {
            return text == null ? 0 : Long.parseLong(text);
        }
        catch (NumberFormatException unreadable)
        {
            return 0;
        }
    }
}
