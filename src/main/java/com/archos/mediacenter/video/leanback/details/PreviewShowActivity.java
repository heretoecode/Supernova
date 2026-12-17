package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;

import androidx.leanback.widget.Action;
import androidx.loader.content.CursorLoader;

import com.archos.mediacenter.video.browser.adapters.mappers.SeasonCursorMapper;
import com.archos.mediacenter.video.browser.adapters.mappers.TvshowCursorMapper;
import com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Season;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.browser.loader.EpisodesLoader;
import com.archos.mediacenter.video.browser.loader.PlainQuery;
import com.archos.mediacenter.video.browser.loader.SeasonsLoader;
import com.archos.mediacenter.video.browser.loader.TvshowLoader;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.CustomLibraryActivity;
import com.archos.mediacenter.video.leanback.LeanbackActivity;
import com.archos.mediacenter.video.leanback.LibraryActions;
import com.archos.mediacenter.video.leanback.MainActivityLeanback;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.PreviewWatchedScopeDialog;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.search.VideoSearchActivity;
import com.archos.mediacenter.video.leanback.settings.SettingsActivity;
import com.archos.mediacenter.video.leanback.tvshow.TvshowActionAdapter;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.streaming.StreamingActions;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediacenter.video.utils.PlayUtils;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.ScraperImage;
import com.archos.mediascraper.ScraperTrailer;
import com.archos.mediascraper.ShowTags;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A show's Details (page sheet DETAILS.md), Supernova's own home for it (0.159.1 item 5). It replaces NOVA's old show
 * page, which used to host this same Details Card on top of a hidden NOVA screen with its own loaders, and NOVA's
 * season and "more details" screens behind it. Every read is a plain database read on a worker thread.
 */
public final class PreviewShowActivity extends LeanbackActivity
{
    /** The show to open (a {@link Tvshow}); the extra names are NOVA's, so published links still open. */
    public static final String EXTRA_TVSHOW = "TVSHOW";

    /** Or only its id, as the Shield home-screen rows and older links give it. */
    public static final String EXTRA_TV_SHOW_ID = "tv_show_id";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private PreviewMoviePage page;
    private TopNavigation navigation;
    private TvshowActionAdapter actions;
    private Tvshow show;
    private List<Episode> episodes = new ArrayList<>();
    private boolean closed;
    private boolean busy;
    private boolean started;

    /** The intent that opens a show's Details. */
    public static Intent intent(Context context, Tvshow show)
    {
        return new Intent(context, PreviewShowActivity.class).putExtra(EXTRA_TVSHOW, show);
    }

    /** The intent that opens a show's Details from its id alone. */
    public static Intent intent(Context context, long showId)
    {
        return new Intent(context, PreviewShowActivity.class).putExtra(EXTRA_TV_SHOW_ID, showId);
    }

    @Override
    @SuppressWarnings("deprecation") // getSerializableExtra: API 33+ uses the typed form
    protected void onCreate(Bundle saved)
    {
        super.onCreate(saved);
        Intent intent = getIntent();
        show = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
               ? intent.getSerializableExtra(EXTRA_TVSHOW, Tvshow.class)
               : (Tvshow) intent.getSerializableExtra(EXTRA_TVSHOW);
        long id = show != null ? show.getTvshowId() : intent.getLongExtra(EXTRA_TV_SHOW_ID, -1);
        if (id < 0)
        {
            gone();
            return;
        }
        page = new PreviewMoviePage(this, () -> actions, this::onAction, this::artworkPanel, uri -> {
            if (navigation != null)
            {
                navigation.setArtwork(uri);
            }
        });
        page.setArtworkPanel(this::artworkPanel);
        navigation = new TopNavigation(this, page, this::navigate, page::atTop);
        navigation.selectOrigin();
        setContentView(navigation);
        if (show != null)
        {
            bindShow(show);
        }
        reload(id);
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        if (actions != null)
        {
            StreamingActions.refresh(actions);
        }
        // Back from the player, Fix match or a watched change: read the show again (watched state, episodes).
        if (started && show != null)
        {
            reload(show.getTvshowId());
        }
        started = true;
    }

    @Override
    protected void onDestroy()
    {
        closed = true;
        worker.shutdownNow();
        if (actions != null)
        {
            StreamingActions.cancel(actions);
        }
        super.onDestroy();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event)
    {
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY || keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        {
            play();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void bindShow(Tvshow value)
    {
        show = value;
        if (actions == null)
        {
            actions = new TvshowActionAdapter(this, value);
        }
        else
        {
            actions.update(value);
        }
        page.bindShow(value, this::play);
        if (!page.hasFocus())
        {
            page.post(page::focusPrimary);
        }
    }

    /** Reads the show, its episodes and its tags off the main thread, then shows them. */
    private void reload(long id)
    {
        PlainQuery showQuery = query(new TvshowLoader(this, id));
        PlainQuery episodeQuery = query(new EpisodesLoader(this, id, -1, true));
        Context app = getApplicationContext();
        worker.execute(() -> {
            Tvshow found = readShow(app, showQuery);
            List<Episode> read = readEpisodes(app, episodeQuery);
            ShowTags tags = null;
            List<ScraperTrailer> trailers = Collections.emptyList();
            List<ScraperImage> backdrops = Collections.emptyList();
            if (found != null)
            {
                try
                {
                    tags = (ShowTags) found.getFullScraperTags(app);
                    if (tags != null)
                    {
                        trailers = tags.getAllTrailersInDb(app);
                        backdrops = tags.getAllBackdropsInDb(app);
                        if (trailers.isEmpty())
                        {
                            trailers = PreviewTvTrailers.load(app, tags);
                        }
                    }
                }
                catch (RuntimeException failed)
                {
                    Diagnostics.error("show_details_tags", failed);
                }
            }
            ShowTags foundTags = tags;
            List<ScraperTrailer> foundTrailers = trailers;
            List<ScraperImage> foundBackdrops = backdrops;
            runOnUiThread(() -> {
                if (closed)
                {
                    return;
                }
                if (found == null || read.isEmpty())
                {
                    gone();
                    return;
                }
                found.setShowTags(foundTags);
                bindShow(found);
                if (foundTags != null)
                {
                    page.setTags(foundTags, foundTrailers, foundBackdrops);
                }
                bindEpisodes(read);
            });
        });
    }

    /** A NOVA loader's own query, built here on the main thread and read on the worker. */
    private static PlainQuery query(CursorLoader loader)
    {
        return new PlainQuery(loader.getUri(), loader.getProjection(), loader.getSelection(),
                              loader.getSelectionArgs(), loader.getSortOrder());
    }

    private static Tvshow readShow(Context app, PlainQuery query)
    {
        try (Cursor cursor = query.read(app))
        {
            if (cursor == null || !cursor.moveToFirst())
            {
                return null;
            }
            TvshowCursorMapper mapper = new TvshowCursorMapper();
            mapper.bindColumns(cursor);
            return (Tvshow) mapper.bind(cursor);
        }
        catch (RuntimeException failed)
        {
            Diagnostics.error("show_details_read", failed);
            return null;
        }
    }

    private static List<Episode> readEpisodes(Context app, PlainQuery query)
    {
        List<Episode> read = new ArrayList<>();
        try (Cursor cursor = query.read(app))
        {
            if (cursor == null)
            {
                return read;
            }
            VideoCursorMapper mapper = new VideoCursorMapper();
            mapper.bindColumns(cursor);
            while (cursor.moveToNext())
            {
                Object video = mapper.bind(cursor);
                if (video instanceof Episode)
                {
                    read.add((Episode) video);
                }
            }
        }
        catch (RuntimeException failed)
        {
            Diagnostics.error("show_details_episodes", failed);
            read.clear();
        }
        return read;
    }

    private void bindEpisodes(List<Episode> read)
    {
        episodes = read;
        TreeMap<Integer, List<Episode>> seasons = new TreeMap<>();
        for (Episode episode : read)
        {
            seasons.computeIfAbsent(episode.getSeasonNumber(), number -> new ArrayList<>()).add(episode);
        }
        for (Integer number : seasons.keySet())
        {
            page.setSeason(number, seasons.get(number));
        }
        page.setSeriesPlaybackTarget(PreviewSeriesJourney.select(this, entries()));
    }

    private List<PreviewLibraryLoader.Entry> entries()
    {
        List<PreviewLibraryLoader.Entry> entries = new ArrayList<>();
        for (Episode episode : episodes)
        {
            PreviewLibraryLoader.Entry entry = new PreviewLibraryLoader.Entry(episode, 0, show.getTvshowId(), "");
            if (show.getShowTags() != null)
            {
                entry.onlineId = show.getShowTags().getOnlineId();
            }
            entries.add(entry);
        }
        return entries;
    }

    /** Play: the series journey's next episode, else the first one. */
    private void play()
    {
        if (show == null || episodes.isEmpty())
        {
            return;
        }
        List<PreviewLibraryLoader.Entry> entries = entries();
        PreviewLibraryLoader.Entry next = PreviewSeriesJourney.select(this, entries).episode;
        if (next == null)
        {
            next = entries.get(0);
        }
        Video video = (Video) next.media;
        ShowTags tags = show.getShowTags();
        if (tags != null && tags.getDefaultBackdrop() != null)
        {
            File backdrop = tags.getDefaultBackdrop().getLargeFileF();
            if (backdrop != null && backdrop.exists())
            {
                video.setPreviewBackdrop(Uri.fromFile(backdrop).toString());
            }
        }
        PlayUtils.startVideo(this, video, PlayerActivity.RESUME_FROM_LAST_POS, false, -1, null, -1);
    }

    /** The Details Card's actions, each to Supernova's own flow (no NOVA season or "more details" screen). */
    private void onAction(Action action)
    {
        if (show == null || StreamingActions.onClick(action))
        {
            return;
        }
        long id = action.getId();
        if (id == TvshowActionAdapter.ACTION_PLAY)
        {
            play();
        }
        else if (id == TvshowActionAdapter.ACTION_MARK_SHOW_AS_WATCHED
                 || id == TvshowActionAdapter.ACTION_MARK_SHOW_AS_NOT_WATCHED)
        {
            watchedScope();
        }
        else if (id == TvshowActionAdapter.ACTION_CHANGE_INFO)
        {
            LibraryActions.openShowMatch(this, show);
        }
        else if (id == TvshowActionAdapter.ACTION_UNINDEX)
        {
            removeFromLibrary();
        }
    }

    /** Remove from library, as on the library pages: the show leaves (its files stay), then Details closes. */
    private void removeFromLibrary()
    {
        Tvshow target = show;
        Context app = getApplicationContext();
        worker.execute(() -> {
            LibraryActions.removeFromLibrary(app, target, true);
            runOnUiThread(() -> {
                PreviewNotice.show(app, target.getName() + " left the library", false);
                if (!closed)
                {
                    finish();
                }
            });
        });
    }

    /** Mark as watched: the season choice (which seasons), then a plain update. */
    private void watchedScope()
    {
        if (busy)
        {
            return;
        }
        busy = true;
        Tvshow target = show;
        Context app = getApplicationContext();
        worker.execute(() -> {
            List<Season> seasons = new ArrayList<>();
            try (Cursor cursor = SeasonsLoader.plain(target.getTvshowId()).read(app))
            {
                if (cursor != null)
                {
                    SeasonCursorMapper mapper = new SeasonCursorMapper();
                    mapper.bindColumns(cursor);
                    while (cursor.moveToNext())
                    {
                        seasons.add((Season) mapper.bind(cursor));
                    }
                }
            }
            catch (RuntimeException failed)
            {
                seasons.clear();
                Diagnostics.error("watched_scope_unavailable", failed);
            }
            runOnUiThread(() -> {
                busy = false;
                if (closed)
                {
                    return;
                }
                if (seasons.isEmpty())
                {
                    PreviewDialog.read(this, "Watched state", "No indexed seasons are available.");
                    return;
                }
                PreviewWatchedScopeDialog.show(this, seasons, (selected, watched) -> markWatched(selected, watched));
            });
        });
    }

    private void markWatched(List<Season> selected, boolean watched)
    {
        busy = true;
        Context app = getApplicationContext();
        long id = show.getTvshowId();
        worker.execute(() -> {
            boolean applied = true;
            try
            {
                for (Season season : selected)
                {
                    if (watched)
                    {
                        DbUtils.markAsRead(app, season);
                    }
                    else
                    {
                        DbUtils.markAsNotRead(app, season);
                    }
                }
            }
            catch (RuntimeException failed)
            {
                applied = false;
                Diagnostics.error("watched_scope_update_failed", failed);
            }
            boolean success = applied;
            runOnUiThread(() -> {
                busy = false;
                if (closed)
                {
                    return;
                }
                reload(id);
                if (!success)
                {
                    PreviewDialog.read(this, "Watched state",
                                       "Some episodes could not be updated. Current library state has been refreshed.");
                }
            });
        });
    }

    /** More › Artwork: the shared side panel, backdrops (Hero and rows) and posters (Library page) of the show. */
    private void artworkPanel()
    {
        if (busy || show == null)
        {
            return;
        }
        busy = true;
        Tvshow target = show;
        Context app = getApplicationContext();
        worker.execute(() -> {
            List<ScraperImage> backdrops = Collections.emptyList();
            List<ScraperImage> posters = Collections.emptyList();
            ScraperImage backdrop = null;
            ScraperImage poster = null;
            try
            {
                BaseTags tags = target.getFullScraperTags(app);
                if (tags != null)
                {
                    backdrops = tags.getAllBackdropsInDb(app);
                    posters = tags.getAllPostersInDb(app);
                    backdrop = tags.getDefaultBackdrop();
                    poster = tags.getDefaultPoster();
                }
            }
            catch (RuntimeException failed)
            {
                Diagnostics.error("artwork_choices_unavailable", failed);
            }
            List<ScraperImage> foundBackdrops = backdrops == null ? Collections.emptyList() : backdrops;
            List<ScraperImage> foundPosters = posters == null ? Collections.emptyList() : posters;
            ScraperImage chosenBackdrop = backdrop;
            ScraperImage chosenPoster = poster;
            runOnUiThread(() -> {
                busy = false;
                if (closed)
                {
                    return;
                }
                if (foundBackdrops.isEmpty() && foundPosters.isEmpty())
                {
                    PreviewDialog.read(this, "Artwork", "No artwork available");
                    return;
                }
                PreviewArtworkPanel.show(this, foundBackdrops, chosenBackdrop, foundPosters, chosenPoster,
                                         uri -> page.previewArtwork(uri),
                                         (image, isPoster, done) -> saveArtwork(image, isPoster, done));
            });
        });
    }

    private void saveArtwork(ScraperImage image, boolean isPoster, java.util.function.Consumer<Boolean> done)
    {
        Context app = getApplicationContext();
        long id = show.getTvshowId();
        worker.execute(() -> {
            boolean saved = false;
            try
            {
                if (image.download(app))
                {
                    saved = isPoster ? image.setAsDefault(app, -1) : image.setAsDefault(app);
                }
            }
            catch (RuntimeException failed)
            {
                Diagnostics.error("artwork_save_failed", failed);
            }
            boolean success = saved;
            runOnUiThread(() -> {
                if (closed)
                {
                    return;
                }
                if (success)
                {
                    File large = image.getLargeFileF();
                    if (!isPoster && large != null && large.isFile())
                    {
                        navigation.setArtwork(Uri.fromFile(large));
                    }
                    reload(id);
                }
                done.accept(success);
            });
        });
    }

    private void gone()
    {
        PreviewNotice.show(getApplicationContext(), "This show is no longer in the library", false);
        finish();
    }

    private void navigate(int tab)
    {
        if (tab == 4)
        {
            startActivity(new Intent(this, SettingsActivity.class));
        }
        else if (tab == 5)
        {
            startActivity(new Intent(this, VideoSearchActivity.class));
        }
        else if (tab == 6)
        {
            startActivity(new Intent(this, CustomLibraryActivity.class));
        }
        else
        {
            startActivity(new Intent(this, MainActivityLeanback.class)
                              .putExtra("preview_tab", tab)
                              .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
        }
    }
}
