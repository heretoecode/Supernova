package com.archos.mediacenter.video.leanback.files;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * R13 (0.158.20): "looks mismatched" worked out once per title, off the main thread, and stored. The Library Care
 * badge and its list read the stored answer; the Files page never runs the word check itself. An answer is kept
 * against what it was worked out from (file, folder, matched name), so a new match or a moved file is checked anew.
 */
public final class MismatchStore
{
    private static final Map<Long, Answer> ANSWERS = new ConcurrentHashMap<>();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "MismatchCheck");
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.setDaemon(true);
        return thread;
    });

    private MismatchStore()
    {
    }

    private static final class Answer
    {
        final String from;
        final boolean wrong;

        Answer(String from, boolean wrong)
        {
            this.from = from;
            this.wrong = wrong;
        }
    }

    /** What the check reads for one title: file name, folder name, matched title. */
    static String[] written(Video video)
    {
        android.net.Uri uri = video.getFileUri();
        String file = uri == null ? null : uri.getLastPathSegment();
        String matched = video instanceof Episode ? ((Episode) video).getShowName() : video.getName();
        return new String[] {file, FilesPage.showFolder(uri), matched};
    }

    /**
     * What an answer was worked out from: the file's address and the matched name as they are. R271: the folder's
     * name was picked out with a pattern for every title each time Files opened, on the main thread.
     */
    private static String key(Video video)
    {
        String matched = video instanceof Episode ? ((Episode) video).getShowName() : video.getName();
        return video.getFileUri() + "\u0000" + matched;
    }

    /** The stored answer; false while it hasn't been worked out yet (it is, in the background). */
    public static boolean looksWrong(Video video)
    {
        Answer answer = ANSWERS.get(video.getId());
        if (answer == null)
            return false;
        return answer.wrong && answer.from.equals(key(video));
    }

    /** True when every matched title has a current answer. */
    static boolean upToDate(List<Base> media)
    {
        for (Base item : media)
            if (item instanceof Movie || item instanceof Episode)
            {
                Answer answer = ANSWERS.get(((Video) item).getId());
                if (answer == null || !answer.from.equals(key((Video) item)))
                    return false;
            }
        return true;
    }

    /** Works out the answers missing or out of date, on the worker; {@code done} runs there when it ends. */
    public static void workOut(List<Base> media, Runnable done)
    {
        List<Base> library = new ArrayList<>(media);
        WORKER.execute(() -> {
            workOutNow(library);
            if (done != null)
                done.run();
        });
    }

    /** The work itself, on the calling thread (the worker, or a test). */
    static int workOutNow(List<Base> library)
    {
        int checked = 0;
        for (Base item : library)
        {
            if (!(item instanceof Movie || item instanceof Episode))
                continue;
            Video video = (Video) item;
            String from = key(video);
            Answer known = ANSWERS.get(video.getId());
            if (known != null && known.from.equals(from))
                continue;
            String[] written = written(video);
            ANSWERS.put(video.getId(), new Answer(from, MatchSanity.looksWrong(written[0], written[1], written[2])));
            checked++;
        }
        return checked;
    }

    /** Tests start from nothing. */
    static void clear()
    {
        ANSWERS.clear();
    }
}
