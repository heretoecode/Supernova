package com.archos.mediacenter.video.requests;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** #364: which of TMDB's films and shows this library holds, from the library as it was last read. */
public final class InLibrary
{
    private final Map<String, Entry> held = new HashMap<>();

    private InLibrary(Snapshot library)
    {
        if (library != null)
        {
            hold(SeerrTitle.FILM, library.movies);
            hold(SeerrTitle.SHOW, library.shows);
        }
    }

    public static InLibrary now()
    {
        return new InLibrary(PreviewLibraryLoader.memoryCache());
    }

    public static InLibrary of(Snapshot library)
    {
        return new InLibrary(library);
    }

    private void hold(String kind, List<Entry> entries)
    {
        for (Entry entry : entries)
        {
            if (entry.onlineId > 0)
            {
                held.putIfAbsent(kind + ":" + entry.onlineId, entry);
            }
        }
    }

    public Entry entry(String kind, long id)
    {
        return held.get(kind + ":" + id);
    }

    /** TMDB's number of a show in the library; 0 where it isn't known. */
    public long number(Tvshow show)
    {
        for (Entry entry : held.values())
        {
            if (entry.media instanceof Tvshow && ((Tvshow) entry.media).getTvshowId() == show.getTvshowId())
            {
                return entry.onlineId;
            }
        }
        return 0;
    }

    public boolean has(SeerrTitle title)
    {
        return held.containsKey(title.key());
    }

    public Base media(String kind, long id)
    {
        Entry entry = entry(kind, id);
        return entry == null ? null : entry.media;
    }

    /** What the pill says here: the library's own word comes before Seerr's, unless more of it is on its way. */
    public TitleState state(SeerrTitle title)
    {
        return has(title) && title.state.kind != TitleState.Kind.DOWNLOADING ? TitleState.HERE : title.state;
    }
}
