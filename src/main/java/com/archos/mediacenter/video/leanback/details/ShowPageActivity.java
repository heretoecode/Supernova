package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.view.KeyEvent;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryNews;
import com.archos.mediacenter.video.leanback.LeanbackActivity;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.utils.PlayUtils;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * What a show's page and a season's page have in common (DETAILS.md): the shared Details Card over the show's own
 * files, read each time the page comes to the front and again whenever the library changes while it is there.
 */
abstract class ShowPageActivity extends LeanbackActivity
{
    /** The show's own files, and what is done to them. */
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    /** The whole library, for More Like This: a long read, which nothing else has to wait for. */
    private final ExecutorService library = Executors.newSingleThreadExecutor();
    /** A reading is asked for that hasn't begun: it will see everything that changes until it does. */
    private final AtomicBoolean asked = new AtomicBoolean();
    private LibraryNews news;
    private long show;
    private int season;
    PreviewMoviePage page;
    /** What is on the page; null until something is. */
    ShowFiles shown;
    /** The file Play plays; null when there is nothing to play. */
    private Entry next;
    /** Nothing was left of it while something else, a notice that can undo it perhaps, stood in front of the page. */
    private boolean emptied;

    abstract PreviewMoviePage makePage();

    /** The title and what belongs to it, as it was read; its files follow by themselves. */
    abstract void bind(ShowFiles found);

    /** Where to go on, or to begin. */
    abstract PreviewSeriesJourney.Selection toPlay(List<Entry> files);

    /** Said when the page closes because nothing is left of it. */
    abstract String goneWords();

    /** From onCreate: every season, or (from 0 up) one. {@code given} is the show as the page behind knew it. */
    final void open(long id, int number, Tvshow given)
    {
        show = id;
        season = number;
        page = makePage();
        TopNavigation navigation = new TopNavigation(this, page, tab -> TopNavigation.leave(this, tab), page::atTop);
        navigation.selectOrigin();
        setContentView(navigation);
        DetailsBack.ask(this, page::back);
        ShowFiles known = ShowFiles.known(show, season, given);
        if (known != null)
        {
            show(known);
        }
        news = new LibraryNews(this, this::read);
        PreviewLibraryLoader.whole(this, library, whole -> {
            if (!isDestroyed())
            {
                page.setSnapshot(whole);
            }
        });
    }

    @Override
    public void onResume()
    {
        super.onResume();
        if (news != null)
        {
            news.start();
            read();
        }
    }

    @Override
    public void onPause()
    {
        super.onPause();
        if (news != null)
        {
            news.stop();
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

    /** Asks for the files as they are now; at most one reading waits its turn. */
    final void read()
    {
        if (isDestroyed() || !asked.compareAndSet(false, true))
        {
            return;
        }
        Context app = getApplicationContext();
        worker.execute(() -> {
            asked.set(false);
            ShowFiles found = ShowFiles.read(app, show, season);
            runOnUiThread(() -> found(found));
        });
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
            emptied = !hasWindowFocus();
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
