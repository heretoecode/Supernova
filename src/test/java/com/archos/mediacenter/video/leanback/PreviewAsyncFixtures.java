package com.archos.mediacenter.video.leanback;

import android.database.sqlite.SQLiteOpenHelper;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.robolectric.util.ReflectionHelpers;
import java.util.concurrent.*;

/** Finish/cancel fixture work before Robolectric deletes its native runtime and database directory. */
public final class PreviewAsyncFixtures {
    private static okhttp3.OkHttpClient fixtureTransport;
    private static List<okhttp3.Interceptor> previousInterceptors;
    public static void offlineTransport() {
        fixtureTransport = ReflectionHelpers.getStaticField(StreamingRepository.class, "HTTP");
        previousInterceptors = fixtureTransport.interceptors();
        ReflectionHelpers.setField(fixtureTransport, "interceptors",
            List.<okhttp3.Interceptor>of(chain -> { throw new IOException("Offline UI fixture"); }));
    }
    public static void drain() throws Exception {
        for (Thread thread : Thread.getAllStackTraces().keySet())
            if (thread.getName().equals("SupernovaSourceSummary")) {
                thread.join(60_000);
                if (thread.isAlive())
                    throw new AssertionError("Source fixture did not finish before sandbox teardown");
            }
        forgetFiles();
        ExecutorService extraction = ReflectionHelpers.getStaticField(PreviewMetadata.class, "worker");
        extraction.submit(() -> {}).get(60, TimeUnit.SECONDS);
        forgetFiles();
        forgetCopy();
        ScheduledExecutorService enrichment = ReflectionHelpers.getStaticField(PreviewEnrichmentQueue.class, "WORK");
        if (held)
            enrichment.submit(() -> lookingUp(held = false)).get(60, TimeUnit.SECONDS);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (enrichment
                .submit(() -> {
                    ScheduledFuture<?> retry = ReflectionHelpers.getStaticField(PreviewEnrichmentQueue.class, "retry");
                    if (retry != null)
                        retry.cancel(false);
                    return (Boolean) ReflectionHelpers.getStaticField(PreviewEnrichmentQueue.class, "draining");
                })
                .get(60, TimeUnit.SECONDS)) {
            if (System.nanoTime() > deadline)
                throw new AssertionError("Enrichment fixture did not finish before sandbox teardown");
            Thread.sleep(10);
        }
        enrichment
            .submit(() -> {
                SQLiteOpenHelper store = ReflectionHelpers.getStaticField(PreviewEnrichmentQueue.class, "store");
                if (store != null)
                    store.close();
                ReflectionHelpers.setStaticField(PreviewEnrichmentQueue.class, "store", null);
            })
            .get(60, TimeUnit.SECONDS);
        ExecutorService details = ReflectionHelpers.getStaticField(
            Class.forName("com.archos.mediacenter.video.leanback.details.PreviewDetailsData"), "IO");
        CountDownLatch idle = new CountDownLatch(2);
        Future<?> one = details.submit(() -> {
            idle.countDown();
            try {
                if (!idle.await(60, TimeUnit.SECONDS))
                    throw new AssertionError("Details fixture did not finish");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        Future<?> two = details.submit(() -> {
            idle.countDown();
            try {
                if (!idle.await(60, TimeUnit.SECONDS))
                    throw new AssertionError("Details fixture did not finish");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        one.get(60, TimeUnit.SECONDS);
        two.get(60, TimeUnit.SECONDS);
        ViewingHistory.awaitWrites();
        if (fixtureTransport != null)
            ReflectionHelpers.setField(fixtureTransport, "interceptors", previousInterceptors);
    }
    private PreviewAsyncFixtures() {
    }

    private static volatile boolean held;

    private static void lookingUp(boolean now) {
        ReflectionHelpers.setStaticField(PreviewEnrichmentQueue.class, "draining", now);
    }

    /** Nothing is looked up at TMDB until {@link #drain}: a library of thousands would take the rest of the tests. */
    public static void holdLookUps() throws Exception {
        ScheduledExecutorService enrichment = ReflectionHelpers.getStaticField(PreviewEnrichmentQueue.class, "WORK");
        held = true;
        enrichment.submit(() -> lookingUp(true)).get(60, TimeUnit.SECONDS);
    }

    /** The files still to be looked into, and the turn that is booked for them. */
    static void forgetFiles() throws Exception {
        ScheduledExecutorService technical = ReflectionHelpers.getStaticField(PreviewMetadata.class, "queue");
        technical
            .submit(() -> {
                ScheduledFuture<?> next = ReflectionHelpers.getStaticField(PreviewMetadata.class, "next");
                if (next != null)
                    next.cancel(false);
                Map<?, ?> jobs = ReflectionHelpers.getStaticField(PreviewMetadata.class, "jobs");
                jobs.clear();
                Map<?, ?> found = ReflectionHelpers.getStaticField(PreviewMetadata.class, "found");
                found.clear();
                ReflectionHelpers.setStaticField(PreviewMetadata.class, "looking", false);
                ReflectionHelpers.setStaticField(PreviewMetadata.class, "tidied", false);
            })
            .get(60, TimeUnit.SECONDS);
    }

    /** The library's copy for the next start, booked to be written later. */
    public static void forgetCopy() throws Exception {
        LibraryCopy.WORK
            .submit(() -> {
                ScheduledFuture<?> booked = ReflectionHelpers.getStaticField(LibraryCopy.class, "booked");
                if (booked != null)
                    booked.cancel(false);
                ReflectionHelpers.setStaticField(LibraryCopy.class, "booked", null);
                ReflectionHelpers.setStaticField(LibraryCopy.class, "writtenAt", 0L);
            })
            .get(60, TimeUnit.SECONDS);
    }
}
