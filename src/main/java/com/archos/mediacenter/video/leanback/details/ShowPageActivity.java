package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.os.Bundle;
import android.view.KeyEvent;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.Deletion;
import com.archos.mediacenter.video.leanback.LeanbackActivity;
import com.archos.mediacenter.video.leanback.PageBack;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.utils.PlayUtils;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * What a show's page and a season's page have in common (DETAILS.md): the shared Details Card over the show's own
 * files, read each time the page comes to the front and again whenever the library changes while it is there.
 */
abstract class ShowPageActivity extends LeanbackActivity implements Deletion.TitlePage
{
    /** The show's own files, and what is done to them. */
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    /** The whole library, for More Like This: a long read, which nothing else has to wait for. */
    private final ExecutorService library = Executors.newSingleThreadExecutor();
    private static final String SHOW = "supernova_show";

    private ShowReading reading;
    /** The show's number: a new match gives it another. */
    private volatile long id;
    PreviewMoviePage page;
    /** What is on the page; null until something is. */
    volatile ShowFiles shown;
    /** The file Play plays; null when there is nothing to play. */
    private Entry next;
    /** Nothing was left of it while it couldn't close yet: behind a notice that can undo it, or as files are deleted. */
    private boolean emptied;

    abstract PreviewMoviePage makePage();

    /** The title and what belongs to it, as it was read; its files follow by themselves. */
    abstract void bind(ShowFiles found);

    /** Where to go on, or to begin. */
    abstract PreviewSeriesJourney.Selection toPlay(List<Entry> files);

    /** Said when the page closes because nothing is left of it. */
    abstract String goneWords();

    @Override
    protected void onCreate(Bundle saved)
    {
        super.onCreate(saved);
        id = saved == null ? 0 : saved.getLong(SHOW);
    }

    @Override
    protected void onSaveInstanceState(Bundle state)
    {
        super.onSaveInstanceState(state);
        state.putLong(SHOW, id);
    }

    /** From onCreate: every season, or (from 0 up) one. {@code given} is the show as the page behind knew it. */
    final void open(long opened, int number, Tvshow given)
    {
        id = id > 0 ? id : opened;
        page = makePage();
        TopNavigation navigation = new TopNavigation(this, page, tab -> TopNavigation.leave(this, tab), page::atTop);
        navigation.selectOrigin();
        setContentView(navigation);
        PageBack.ask(this, page::back);
        ShowFiles known = ShowFiles.known(id, number, given);
        if (known != null)
        {
            show(known);
        }
        Context app = getApplicationContext();
        reading = new ShowReading(app, worker, () -> library(app, number), this::found);
        PreviewLibraryLoader.whole(this, library, whole -> {
            if (!isDestroyed())
            {
                page.setSnapshot(whole);
            }
        });
    }

    /** As the library has it now. A show matched anew from here is another show there: its files lead to it (R411). */
    private ShowFiles library(Context app, int season)
    {
        ShowFiles found = ShowFiles.read(app, id, season);
        ShowFiles before = shown;
        if (found == null || !found.files.isEmpty() || before == null)
        {
            return found;
        }
        for (Entry file : before.files)
        {
            long show = ShowFiles.showOf(app, ((Video) file.media).getId());
            ShowFiles there = show <= 0 || show == id ? null : ShowFiles.read(app, show, season);
            if (there != null && !there.files.isEmpty())
            {
                id = show;
                return there;
            }
        }
        return found;
    }

    @Override
    public void onResume()
    {
        super.onResume();
        if (reading != null)
        {
            reading.start();
        }
    }

    @Override
    public void onPause()
    {
        super.onPause();
        if (reading != null)
        {
            reading.stop();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus)
    {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && emptied)
        {
            emptied = false;
            read();
        }
    }

    @Override
    protected void onDestroy()
    {
        worker.shutdownNow();
        library.shutdownNow();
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

    final void play()
    {
        if (next != null)
        {
            PlayUtils.startVideo(this, (Video) next.media, PlayerActivity.RESUME_FROM_LAST_POS, false, -1, null, -1);
        }
    }

    /** Asks for the files as they are now. */
    final void read()
    {
        reading.read();
    }

    private void found(ShowFiles found)
    {
        if (isFinishing() || isDestroyed())
        {
            return;
        }
        if (found == null)
        {
            // What is on the page stays: the library can't be read just now, which says nothing about the show.
            if (shown == null)
            {
                close("The library could not be read");
            }
            return;
        }
        if (found.files.isEmpty())
        {
            emptied = !hasWindowFocus() || Deletion.underWay(this);
            if (!emptied)
            {
                close(goneWords());
            }
            return;
        }
        if (!found.same(shown))
        {
            show(found);
        }
    }

    /** The last reading that found something stays on the page until all is done. */
    @Override
    public boolean goesWith(Set<Long> files)
    {
        boolean goes = shown != null
            && shown.files.stream().allMatch(file -> files.contains(((Video) file.media).getId()));
        if (!goes && emptied)
        {
            emptied = false;
            read();
        }
        return goes;
    }

    private void show(ShowFiles found)
    {
        shown = found;
        PreviewSeriesJourney.Selection toPlay = toPlay(found.files);
        next = toPlay.episode != null || found.files.isEmpty() ? toPlay.episode : found.files.get(0);
        bind(found);
        page.setFiles(found.files, toPlay);
        if (!page.hasFocus())
        {
            page.focusInFirstFrame();
        }
    }

    /** Closes the page, saying why. */
    final void close(String words)
    {
        PreviewNotice.show(getApplicationContext(), words, false);
        finish();
    }
}
