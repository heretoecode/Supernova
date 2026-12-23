package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediaprovider.video.VideoStore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Remove from library, the same from every menu (LIBRARY.md, DETAILS.md; RULES §7b): the title goes at once with
 * every copy of it, its files stay where they are, and the notice's Undo brings back exactly what went.
 */
public final class Removal
{
    private static final ExecutorService WRITER =
        Executors.newSingleThreadExecutor(run -> new Thread(run, "library-removal"));
    private static final String HIDDEN = VideoStore.Video.VideoColumns.ARCHOS_HIDDEN_BY_USER;
    /** A show's files. */
    private static final String OF_SHOW = "_id IN (SELECT video_id FROM episode WHERE show_episode=?)";
    /** A film's or an episode's file with every other copy of the same title. */
    private static final String COPIES = "(_id=? OR _id IN (SELECT other.video_id FROM movie one JOIN movie other"
        + " ON other.m_online_id=one.m_online_id WHERE one.video_id=? AND one.m_online_id>0)"
        + " OR _id IN (SELECT other.video_id FROM episode one JOIN episode other"
        + " ON other.show_episode=one.show_episode AND other.season_episode=one.season_episode"
        + " AND other.number_episode=one.number_episode WHERE one.video_id=?))";

    private final Context app;
    private final Base title;
    /** The files that went; one that had been removed before stays removed. Writer only. */
    private String files = "";

    private Removal(Context context, Base title)
    {
        app = context.getApplicationContext();
        this.title = title;
    }

    /** From a menu on a page that stays. */
    public static void from(Context page, Base title)
    {
        Removal removal = new Removal(page, title);
        removal.take();
        removal.tell(page);
    }

    /** From the title's own page, which closes; the page it was opened from tells (`details-v3/tv/07`). */
    public static void andClose(Activity page, Base title)
    {
        Removal removal = new Removal(page, title);
        if (page.isTaskRoot() || HomeScreen.opened(page))
        {
            // No page of Supernova's to go back to: told here, and done as the notice goes.
            UndoNotice.started(page, removal.icon(), removal.words(), null, () -> { }, () -> {
                removal.take();
                page.finishAfterTransition();
            });
            return;
        }
        removal.take();
        UndoNotice.onThePageBehind(removal::tell);
        page.finish();
    }

    /** For a page about to read what Undo may just have put back. Worker only. */
    public static void awaitWrites()
    {
        try
        {
            WRITER.submit(() -> { }).get(5, TimeUnit.SECONDS);
        }
        catch (InterruptedException stopped)
        {
            Thread.currentThread().interrupt();
        }
        catch (Exception busy)
        {
            // It is read as it is now, and again when the library says it has changed.
        }
    }

    private void tell(Context page)
    {
        UndoNotice.show(page, icon(), words(), this::putBack);
    }

    private void take()
    {
        Departures.leaving(title);
        WRITER.execute(() -> {
            files = inLibrary();
            if (written(true))
            {
                Departures.left(title);
            }
            else
            {
                new Handler(Looper.getMainLooper()).post(() -> Departures.stays(title));
            }
        });
    }

    private void putBack()
    {
        Departures.stays(title);
        WRITER.execute(() -> written(false));
    }

    /** Its files that are in the library now. */
    private String inLibrary()
    {
        boolean show = title instanceof Tvshow;
        String id = Long.toString(show ? ((Tvshow) title).getTvshowId() : ((Video) title).getId());
        List<String> found = new ArrayList<>();
        try (Cursor rows = app.getContentResolver().query(
                 VideoStore.Video.Media.EXTERNAL_CONTENT_URI, new String[] {"_id"},
                 HIDDEN + "=0 AND " + (show ? OF_SHOW : COPIES), show ? new String[] {id} : new String[] {id, id, id},
                 null))
        {
            while (rows != null && rows.moveToNext())
            {
                found.add(rows.getString(0));
            }
        }
        catch (RuntimeException failed)
        {
            Diagnostics.error("library_removal", failed);
        }
        return TextUtils.join(",", found);
    }

    private boolean written(boolean removed)
    {
        ContentValues values = new ContentValues(1);
        values.put(HIDDEN, removed ? 1 : 0);
        try
        {
            app.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values,
                                            "_id IN (" + files + ")", null);
            return true;
        }
        catch (RuntimeException failed)
        {
            Diagnostics.error("library_removal", failed);
            return false;
        }
        finally
        {
            LibraryChanges.changed();
        }
    }

    private String icon()
    {
        return title instanceof Tvshow || title instanceof Episode ? "tv" : "film";
    }

    private String words()
    {
        return name(title) + " removed from your library";
    }

    /** "Greenwood", or "Greenwood S1 E3" for one episode of it. */
    public static String name(Base title)
    {
        if (!(title instanceof Episode))
        {
            return title.getName();
        }
        Episode episode = (Episode) title;
        return episode.getShowName() + " S" + episode.getSeasonNumber() + " E" + episode.getEpisodeNumber();
    }
}
