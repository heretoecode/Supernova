package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** R384: the queue of look-ups at TMDB writes down what changed, not the whole library each time. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public final class LookUpQueueTest
{
    private static final int FILMS = 2_000;
    private Context app;
    private Snapshot library;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreviewAsyncFixtures.offlineTransport();
        library = new Snapshot();
        for (int number = 1; number <= FILMS; number++)
        {
            library.movies.add(film(number));
        }
        library.recent.addAll(library.movies.subList(0, 30));
        // Nothing is looked up here: only what the queue writes counts.
        PreviewAsyncFixtures.holdLookUps();
    }

    private static Entry film(int number)
    {
        return new Entry(BigLibrary.film(number, 0), number, 0, "Drama");
    }

    @After
    public void close() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    private static void settled(Runnable last) throws Exception
    {
        ScheduledExecutorService work = ReflectionHelpers.getStaticField(PreviewEnrichmentQueue.class, "WORK");
        work.submit(last).get(60, TimeUnit.SECONDS);
    }

    private SQLiteDatabase queue()
    {
        SQLiteOpenHelper store = ReflectionHelpers.callStaticMethod(
            PreviewEnrichmentQueue.class, "store", ClassParameter.from(Context.class, app));
        return store.getWritableDatabase();
    }

    private long number(String question)
    {
        try (Cursor answer = queue().rawQuery(question, null))
        {
            assertTrue(answer.moveToFirst());
            return answer.getLong(0);
        }
    }

    /** How many rows this wrote. */
    private long written(Runnable work) throws Exception
    {
        settled(() -> { });
        long before = number("SELECT total_changes()");
        work.run();
        settled(() -> { });
        return number("SELECT total_changes()") - before;
    }

    private void offer(int tab)
    {
        PreviewEnrichmentQueue.library(app, library, tab);
    }

    private long inFront(int priority)
    {
        return number("SELECT count(*) FROM jobs WHERE priority=" + priority);
    }

    @Test
    public void aLibraryReadAgainWritesNothingWhenNothingIsNew() throws Exception
    {
        offer(0);
        settled(() -> { });
        assertEquals(FILMS, number("SELECT count(*) FROM jobs"));
        assertEquals(30, inFront(PreviewEnrichmentQueue.HOME));
        assertEquals(0, written(() -> offer(0)));
        library.movies.add(film(FILMS + 1));
        assertTrue("one new film, one row", written(() -> offer(0)) <= 2);
        assertEquals(FILMS + 1, number("SELECT count(*) FROM jobs"));
    }

    @Test
    public void anotherPageOnlyChangesWhoComesFirst() throws Exception
    {
        offer(0);
        assertTrue(written(() -> offer(1)) <= FILMS);
        assertEquals(FILMS - 30, inFront(PreviewEnrichmentQueue.CURRENT_PAGE));
        assertEquals(30, inFront(PreviewEnrichmentQueue.HOME));
        offer(2);
        settled(() -> { });
        assertEquals("the page before has no priority left", 0, inFront(PreviewEnrichmentQueue.CURRENT_PAGE));
        assertEquals(FILMS - 30, inFront(PreviewEnrichmentQueue.BACKGROUND));
    }

    @Test
    public void aRestingRemoteBringsOneTitleForwardAndLeavesTheOthersAlone() throws Exception
    {
        offer(1);
        settled(() -> { });
        Entry first = library.movies.get(700);
        assertTrue(written(() -> PreviewEnrichmentQueue.focused(app, first)) <= 2);
        assertEquals(1, inFront(PreviewEnrichmentQueue.FOCUSED));
        Entry next = library.movies.get(701);
        assertTrue(written(() -> PreviewEnrichmentQueue.focused(app, next)) <= 4);
        assertEquals("only the card it rests on", 1, inFront(PreviewEnrichmentQueue.FOCUSED));
        PreviewEnrichmentQueue.focused(app, null);
        settled(() -> { });
        assertEquals("all back in its place", FILMS - 30, inFront(PreviewEnrichmentQueue.CURRENT_PAGE));
        assertEquals(30, inFront(PreviewEnrichmentQueue.HOME));
    }

    @Test
    public void theCardsInViewComeForwardAndGoBackAgain() throws Exception
    {
        offer(0);
        settled(() -> { });
        List<Entry> shown = library.movies.subList(1000, 1012);
        List<Entry> coming = library.movies.subList(1012, 1018);
        assertTrue(written(() -> PreviewEnrichmentQueue.visible(app, shown, coming)) <= 2 * 18);
        assertEquals(30 + 12, inFront(PreviewEnrichmentQueue.HOME));
        assertEquals(6, inFront(PreviewEnrichmentQueue.NEXT));
        List<Entry> further = library.movies.subList(1012, 1024);
        assertTrue(written(() -> PreviewEnrichmentQueue.visible(app, further, List.of())) <= 18 + 2 * 12);
        assertEquals(30 + 12, inFront(PreviewEnrichmentQueue.HOME));
        assertEquals(0, inFront(PreviewEnrichmentQueue.NEXT));
        assertEquals(FILMS - 30 - 12, inFront(PreviewEnrichmentQueue.BACKGROUND));
    }

    @Test
    public void aTitleWhoseFreshLookFailedWaitsItsHalfHour() throws Exception
    {
        offer(0);
        long now = System.currentTimeMillis();
        long lastMonth = now - TimeUnit.DAYS.toMillis(30);
        settled(() -> queue().execSQL("UPDATE jobs SET stage=10,completed_at=" + lastMonth + " WHERE media="
                                          + library.movies.get(100).onlineId));
        offer(0);
        settled(() -> { });
        String of = " FROM jobs WHERE media=" + library.movies.get(100).onlineId;
        assertEquals("finished a month ago: from the start", 0, number("SELECT stage" + of));
        // The queue's own words for a look that failed.
        settled(() -> queue().execSQL("UPDATE jobs SET next_at=" + (now + 1_800_000) + " WHERE media="
                                          + library.movies.get(100).onlineId));
        offer(0);
        PreviewEnrichmentQueue.focused(app, library.movies.get(100));
        settled(() -> { });
        assertEquals(now + 1_800_000, number("SELECT next_at" + of));
    }
}
