package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.archos.mediacenter.video.utils.OnlineSubtitles;
import com.archos.mediacenter.video.utils.OpenSubtitlesSearchResult;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * The one Download subtitles list, from start to finish (R213 player, R214 Details; 0.159.4).
 *
 * <p>Opens at its full size and place from the first frame: Language ‹ English › on top, under it the loading ring
 * and "Searching OpenSubtitles…", then the results in the same list. With none, one quiet line ("No English
 * subtitles found online") and focus stays on Language so another language can be tried. OK on a result downloads
 * it; the saved file goes to {@code saved} and the list closes. No dialog at any step, and no NOVA screen: this
 * replaces NOVA's old downloader screen.</p>
 */
public final class OnlineSubtitlesList {
    static final String SEARCHING = "Searching OpenSubtitles…";

    static final String DOWNLOADING = "Downloading the subtitle…";

    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "online-subtitles");
        thread.setDaemon(true);
        return thread;
    });

    /** Where the search and download run; tests replace it to run them in place. */
    static java.util.concurrent.Executor work = WORK;

    /** The engine; tests replace it. */
    interface Engine {
        OnlineSubtitles.Found search(String language);

        OnlineSubtitles.Saved download(OpenSubtitlesSearchResult result, java.util.function.BooleanSupplier stop);
    }

    private final Activity host;
    private final Engine engine;
    private final Consumer<String> saved;
    private final List<String> codes;
    private final Handler main = new Handler(Looper.getMainLooper());
    private SubtitleResultsPanel.Live live;
    private int generation;
    private volatile boolean closed;

    private OnlineSubtitlesList(Activity host, Engine engine, List<String> codes, Consumer<String> saved) {
        this.host = host;
        this.engine = engine;
        this.codes = codes;
        this.saved = saved;
    }

    /**
     * Opens the list for {@code fileUrl} at {@code anchor} (screen pixels; null for the player's old place) and
     * searches the first reading language at once.
     */
    public static SubtitleResultsPanel.Live open(Activity host, String fileUrl, String name, Rect anchor,
                                                 Consumer<String> saved) {
        Engine engine = new Engine() {
            @Override
            public OnlineSubtitles.Found search(String language) {
                return OnlineSubtitles.search(host, fileUrl, name, language);
            }

            @Override
            public OnlineSubtitles.Saved download(OpenSubtitlesSearchResult result,
                                                  java.util.function.BooleanSupplier stop) {
                return OnlineSubtitles.download(host, fileUrl, result, stop);
            }
        };
        return open(host, engine, OnlineSubtitles.languages(host), anchor, saved);
    }

    static SubtitleResultsPanel.Live open(Activity host, Engine engine, List<String> codes, Rect anchor,
                                          Consumer<String> saved) {
        OnlineSubtitlesList list = new OnlineSubtitlesList(host, engine, codes, saved);
        list.live = SubtitleResultsPanel.open(host, SEARCHING, list::close, anchor);
        list.live.dialog.setOnDismissListener(d -> list.closed = true);
        list.live.searchLanguages(codes, 0, list::search);
        list.search(0);
        return list.live;
    }

    /** The screen rectangle of {@code view}, for {@link #open}'s anchor. */
    public static Rect placeOf(View view) {
        if (view == null)
            return null;
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        return new Rect(at[0], at[1], at[0] + view.getWidth(), at[1] + view.getHeight());
    }

    /** The anchor for a list that sits just below {@code row}, its right edge on the panel's (R215). */
    public static Rect below(View row, View panel) {
        Rect rowPlace = placeOf(row);
        Rect panelPlace = placeOf(panel);
        if (rowPlace == null || panelPlace == null)
            return null;
        return new Rect(panelPlace.left, rowPlace.bottom, panelPlace.right, panelPlace.bottom);
    }

    private void close() {
        closed = true;
    }

    private void search(int index) {
        int mine = ++generation;
        String code = codes.get(index);
        live.working(SEARCHING);
        work.execute(() -> {
            OnlineSubtitles.Found found = engine.search(code);
            main.post(() -> {
                if (closed || mine != generation)
                    return;
                if (found.problem != null)
                    live.none(found.problem);
                else if (found.results == null || found.results.isEmpty())
                    live.none(OnlineSubtitles.noneFound(OnlineSubtitles.languageName(code)));
                else
                    live.results(found.results, found.title, this::download);
            });
        });
    }

    private void download(OpenSubtitlesSearchResult result) {
        int mine = ++generation;
        live.working(DOWNLOADING);
        work.execute(() -> {
            OnlineSubtitles.Saved done = engine.download(result, () -> closed);
            main.post(() -> {
                if (closed || mine != generation)
                    return;
                if (done.path != null) {
                    live.dismiss();
                    saved.accept(done.path);
                } else {
                    live.none(done.problem == null ? OnlineSubtitles.noneFound("") : done.problem);
                }
            });
        });
    }
}
