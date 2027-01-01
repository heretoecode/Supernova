package com.archos.mediacenter.video.diagnostics;

import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Every title the library's pages are made from, with what the app believes of it (the test expansion). */
final class HealthTitles
{
    private static final String FILE = "health-titles.json";

    private HealthTitles()
    {
    }

    /** The whole library, or only what is in the view of whoever is watching. */
    static JSONObject written(Context context, boolean viewers) throws JSONException, IOException
    {
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        if (viewers)
            library = UserViews.of(context, library);
        if (library == null)
            return new JSONObject().put("failed", "the library isn't read yet");
        JSONObject told = new JSONObject()
                              .put("films", all(library.movies))
                              .put("shows", all(library.shows))
                              .put("episodes", all(library.episodes))
                              .put("unmatched", all(library.unmatched));
        try (FileOutputStream out = context.openFileOutput(FILE, Context.MODE_PRIVATE))
        {
            out.write(told.toString().getBytes(StandardCharsets.UTF_8));
        }
        return new JSONObject().put("written", true);
    }

    private static JSONArray all(List<PreviewLibraryLoader.Entry> entries) throws JSONException
    {
        JSONArray told = new JSONArray();
        for (PreviewLibraryLoader.Entry entry : entries)
            told.put(one(entry));
        return told;
    }

    private static JSONObject one(PreviewLibraryLoader.Entry entry) throws JSONException
    {
        Base media = entry.media;
        JSONObject told = new JSONObject()
                              .put("name", media.getName())
                              .put("key", Titles.of(entry))
                              .put("show", entry.show)
                              .put("sort", entry.sortTitle)
                              .put("released", entry.releaseDate)
                              .put("added", entry.added)
                              .put("played", entry.playedAt)
                              .put("started", entry.started)
                              .put("genres", entry.genres)
                              .put("episodes", entry.episodes)
                              .put("seasons", entry.seasons)
                              .put("watched_episodes", entry.watchedEpisodes)
                              .put("files", entry.files)
                              .put("bytes", entry.bytes);
        if (media instanceof Video)
        {
            Video video = (Video) media;
            told.put("id", video.getId())
                .put("file", video.getFilePath())
                .put("of", video.getDurationMs())
                .put("resume", video.getResumeMs())
                .put("watched", video.isWatched())
                .put("hidden", video.isUserHidden());
        }
        if (media instanceof Episode)
        {
            Episode episode = (Episode) media;
            told.put("season", episode.getSeasonNumber()).put("episode", episode.getEpisodeNumber());
        }
        return told;
    }
}
