package com.archos.mediacenter.video.requests;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * #364: a page's question to the owner's servers, asked as the page comes to the front and every minute while it is
 * there. The answer comes on the main thread; null (nobody answered) leaves the page as it is.
 */
public final class EveryMinute<T>
{
    private static final long MINUTE_MS = 60_000;
    /** A server that doesn't answer never holds up another page's question. */
    private static final ExecutorService WORKERS = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "SupernovaRequests");
        thread.setDaemon(true);
        return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Supplier<T> question;
    private final Consumer<T> told;
    private final Runnable again = this::ask;
    private boolean running;
    private int asked;

    public EveryMinute(Supplier<T> question, Consumer<T> told)
    {
        this.question = question;
        this.told = told;
    }

    public void start()
    {
        if (!running)
        {
            running = true;
            ask();
        }
    }

    public void stop()
    {
        running = false;
        asked++;
        MAIN.removeCallbacks(again);
    }

    /** Now, and a minute from now: after something was requested or cancelled. */
    public void ask()
    {
        if (!running)
        {
            return;
        }
        MAIN.removeCallbacks(again);
        int mine = ++asked;
        once(question, answer -> {
            if (mine == asked && running)
            {
                MAIN.postDelayed(again, MINUTE_MS);
                if (answer != null)
                {
                    told.accept(answer);
                }
            }
        });
    }

    /** One question on a worker, its answer on the main thread. */
    public static <A> void once(Supplier<A> question, Consumer<A> told)
    {
        WORKERS.execute(() -> {
            A answer = question.get();
            MAIN.post(() -> told.accept(answer));
        });
    }
}
