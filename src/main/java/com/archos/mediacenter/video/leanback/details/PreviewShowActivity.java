package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;

import androidx.leanback.widget.Action;

import com.archos.mediacenter.video.browser.adapters.mappers.SeasonCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Season;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.LibraryActions;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.PreviewWatchedScopeDialog;
import com.archos.mediacenter.video.leanback.tvshow.TvshowActionAdapter;
import com.archos.mediacenter.video.streaming.StreamingActions;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.ScraperImage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A show's Details (page sheet DETAILS.md), Supernova's own home for it (0.159.1 item 5). It replaces NOVA's old show
 * page, which used to host this same Details Card on top of a hidden NOVA screen with its own loaders, and NOVA's
 * season and "more details" screens behind it. Every read is a plain database read on a worker thread.
 */
public final class PreviewShowActivity extends ShowPageActivity
{
    /** The show to open (a {@link Tvshow}); the extra names are NOVA's, so published links still open. */
    public static final String EXTRA_TVSHOW = "TVSHOW";

    /** Or only its id, as the Shield home-screen rows and older links give it. */
    public static final String EXTRA_TV_SHOW_ID = "tv_show_id";

    private TvshowActionAdapter actions;
    private boolean busy;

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
        Tvshow given = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                       ? intent.getSerializableExtra(EXTRA_TVSHOW, Tvshow.class)
                       : (Tvshow) intent.getSerializableExtra(EXTRA_TVSHOW);
        long id = given != null ? given.getTvshowId() : intent.getLongExtra(EXTRA_TV_SHOW_ID, -1);
        if (id <= 0)
        {
            close(goneWords());
            return;
        }
        open(id, -1, given);
    }

    @Override
    PreviewMoviePage makePage()
    {
        PreviewMoviePage made = new PreviewMoviePage(this, () -> actions, this::onAction, null, uri -> {
        });
        made.setArtworkPanel(this::artworkPanel);
        return made;
    }

    @Override
    void bind(ShowFiles found)
    {
        if (actions == null)
        {
            actions = new TvshowActionAdapter(this, found.show);
        }
        else
        {
            actions.update(found.show);
        }
        page.bindShow(found.show, this::play);
        if (found.show.getShowTags() != null)
        {
            page.setTags(found.show.getShowTags(), null, found.backdrop);
        }
    }

    @Override
    PreviewSeriesJourney.Selection toPlay(List<Entry> files)
    {
        return PreviewSeriesJourney.select(this, files);
    }

    @Override
    String goneWords()
    {
        return "This show is no longer in the library";
    }

    @Override
    public void onResume()
    {
        super.onResume();
        if (actions != null)
        {
            StreamingActions.refresh(actions);
        }
    }

    @Override
    protected void onDestroy()
    {
        if (actions != null)
        {
            StreamingActions.cancel(actions);
        }
        super.onDestroy();
    }

    /** The Details Card's actions, each to Supernova's own flow (no NOVA season or "more details" screen). */
    private void onAction(Action action)
    {
        if (shown == null || StreamingActions.onClick(action))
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
            LibraryActions.openShowMatch(this, shown.show);
        }
        else if (id == TvshowActionAdapter.ACTION_UNINDEX)
        {
            removeFromLibrary();
        }
    }

    /** Remove from library, as on the library pages: the show leaves (its files stay), then Details closes. */
    private void removeFromLibrary()
    {
        Tvshow target = shown.show;
        Context app = getApplicationContext();
        worker.execute(() -> {
            LibraryActions.removeFromLibrary(app, target, true);
            runOnUiThread(() -> {
                PreviewNotice.show(app, target.getName() + " left the library", false);
                if (!isDestroyed())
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
        Tvshow target = shown.show;
        Context app = getApplicationContext();
        worker.execute(() -> {
            List<Season> seasons = new ArrayList<>();
            try (Cursor cursor = LibraryRows.seasons(target.getTvshowId()).read(app))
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
                if (isDestroyed())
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
                if (isDestroyed())
                {
                    return;
                }
                read();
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
        if (busy || shown == null)
        {
            return;
        }
        busy = true;
        Tvshow target = shown.show;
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
                if (isDestroyed())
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
                if (isDestroyed())
                {
                    return;
                }
                if (success)
                {
                    read();
                }
                done.accept(success);
            });
        });
    }
}
