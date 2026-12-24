package com.archos.mediacenter.video.leanback.trakt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.os.Looper;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.streaming.StreamingRepository;

import org.json.JSONArray;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;

/** What a Trakt list row holds, and when it is checked (TRAKT_ROW.md). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class TraktRowsTest
{
    private static final String ROW = "trakt:made-up";
    private Context context;

    @Before
    public void trakt()
    {
        context = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
        TraktRows.store(context).edit().clear().commit();
        PreviewAsyncFixtures.offlineTransport();
        TraktFixture.yourServices(context);
        TraktFixture.answering();
    }

    @After
    public void real() throws Exception
    {
        TraktFixture.forget();
        PreviewAsyncFixtures.drain();
    }

    private TraktRows.Found look(Set<String> owned, List<TraktRows.Stream> before) throws Exception
    {
        return TraktRows.look(context, TraktLists.contents(context, 7, false, 0), owned, before, (at, of) -> {
        }, () -> false);
    }

    private void aListOfFive() throws Exception
    {
        TraktFixture.answer("lists/7/items/movie,show?page=1&limit=100",
                            new JSONArray()
                                .put(TraktFixture.film(1, "On Prime and Netflix", 2001))
                                .put(TraktFixture.show(2, "In the library", 2002))
                                .put(TraktFixture.film(3, "On nothing of yours", 2003))
                                .put(TraktFixture.show(4, "On Disney", 2004))
                                .put(TraktFixture.film(5, "On Prime", 2005))
                                .toString());
        TraktFixture.on(context, "movie", 1, TraktFixture.PRIME, TraktFixture.NETFLIX);
        TraktFixture.on(context, "tv", 2, TraktFixture.NETFLIX);
        TraktFixture.on(context, "movie", 3, 350);
        TraktFixture.on(context, "tv", 4, TraktFixture.DISNEY);
        TraktFixture.on(context, "movie", 5, TraktFixture.PRIME);
    }

    @Test
    public void onlyWhatYouCanStreamAndDontHaveInTheListsOrder() throws Exception
    {
        aListOfFive();
        TraktRows.Found found = look(Set.of("tv:2"), List.of());
        assertEquals(List.of(1L, 4L, 5L), found.streams().stream().map(TraktRows.Stream::tmdb).toList());
        assertEquals("The first of Your services has it", TraktFixture.NETFLIX, found.streams().get(0).service());
        assertEquals("3 of 5", found.count());
        assertEquals("Netflix 1 · Disney Plus 1 · Prime Video 1", found.split());
        assertEquals("On Disney · 2004", found.streams().get(1).title());
        assertEquals("TV show", found.streams().get(1).line());
    }

    @Test
    public void aTitleThatCantBeLookedUpStaysAsItWas() throws Exception
    {
        aListOfFive();
        TraktRows.Found first = look(Set.of(), List.of());
        TraktFixture.answer("lists/7/items/movie,show?page=1&limit=100",
                            new JSONArray()
                                .put(TraktFixture.film(1, "On Prime and Netflix", 2001))
                                .put(TraktFixture.film(77, "Offline just now", 2007))
                                .toString());
        TraktRows.Stream held = new TraktRows.Stream("movie", 77, "Offline just now", 2007, TraktFixture.PRIME,
                                                     "Prime Video", "", "");
        TraktRows.Found second = look(Set.of(), List.of(first.streams().get(0), held));
        assertEquals(2, second.streams().size());
        assertEquals(held, second.streams().get(1));
    }

    @Test
    public void whenNothingCanBeLookedUpTheCheckFailsAndTheRowKeepsWhatItHad() throws Exception
    {
        TraktFixture.answer("lists/7/items/movie,show?page=1&limit=100",
                            new JSONArray().put(TraktFixture.film(78, "Offline just now", 2008)).toString());
        assertThrows(Exception.class, () -> look(Set.of(), List.of()));
    }

    /** R324: once the connection had gone, each of three hundred titles was still waited for, one by one. */
    @Test
    public void onceTheConnectionHasGoneTheRestAreNotWaitedFor() throws Exception
    {
        AtomicInteger asked = new AtomicInteger();
        OkHttpClient tmdb = ReflectionHelpers.getStaticField(StreamingRepository.class, "HTTP");
        ReflectionHelpers.setField(tmdb, "interceptors", List.<Interceptor>of(chain -> {
            asked.incrementAndGet();
            throw new IOException("The connection has gone");
        }));
        JSONArray rows = new JSONArray();
        for (int i = 0; i < 60; i++)
        {
            rows.put(TraktFixture.film(500 + i, "Film " + i, 2000));
        }
        TraktFixture.answer("lists/7/items/movie,show?page=1&limit=100", rows.toString());
        TraktFixture.on(context, "movie", 500, TraktFixture.NETFLIX);
        TraktRows.Stream held = new TraktRows.Stream("movie", 555, "Film 55", 2000, TraktFixture.PRIME, "Prime Video",
                                                     "", "");
        TraktRows.Found found = look(Set.of(), List.of(held));
        assertEquals("What the row had stays", List.of(500L, 555L),
                     found.streams().stream().map(TraktRows.Stream::tmdb).toList());
        assertEquals("60 titles", 60, found.looked());
        assertTrue(asked + " asked", asked.get() <= 3 * TraktRows.GIVE_UP);
    }

    @Test
    public void aRowIsCheckedOnceADayAndAFailedCheckOnceAnHour() throws Exception
    {
        aListOfFive();
        String asked = TraktRows.asked(context, 7, 20);
        long now = 1_800_000_000_000L;
        assertTrue("Never checked", TraktRows.due(context, ROW, asked, now));
        TraktRows.Found found = look(Set.of(), List.of());
        TraktRows.keep(context, ROW, asked, found, found.streams(), now);
        assertFalse(TraktRows.due(context, ROW, asked, now + TraktRows.DAY_MS - 1));
        assertTrue(TraktRows.due(context, ROW, asked, now + TraktRows.DAY_MS));
        assertTrue("The clock went back", TraktRows.due(context, ROW, asked, now - 1));
        TraktRows.store(context).edit().putLong("tried:" + ROW, now + TraktRows.DAY_MS).commit();
        assertFalse(TraktRows.due(context, ROW, asked, now + TraktRows.DAY_MS + TraktRows.AGAIN_MS - 1));
        assertTrue(TraktRows.due(context, ROW, asked, now + TraktRows.DAY_MS + TraktRows.AGAIN_MS));
    }

    @Test
    public void changingYourServicesOrTheRowsLengthChecksItAgain() throws Exception
    {
        aListOfFive();
        long now = System.currentTimeMillis();
        String asked = TraktRows.asked(context, 7, 20);
        TraktRows.Found found = look(Set.of(), List.of());
        TraktRows.keep(context, ROW, asked, found, found.streams(), now);
        assertFalse(TraktRows.due(context, ROW, TraktRows.asked(context, 7, 20), now + 1));
        assertTrue(TraktRows.due(context, ROW, TraktRows.asked(context, 7, 25), now + 1));
        assertTrue("Another list", TraktRows.due(context, ROW, TraktRows.asked(context, 8, 20), now + 1));
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString(StreamingRepository.PREFERRED + "GB", "" + TraktFixture.PRIME)
            .commit();
        assertTrue("Another first service", TraktRows.due(context, ROW, TraktRows.asked(context, 7, 20), now + 1));
    }

    @Test
    public void whatWasFoundIsKeptAndRowsGoneFromHomeAreForgotten() throws Exception
    {
        aListOfFive();
        TraktRows.Found found = look(Set.of(), List.of());
        TraktRows.keep(context, ROW, "asked", found, found.streams().subList(0, 2), 1L);
        assertEquals(found.streams().subList(0, 2), TraktRows.kept(context, ROW).streams());
        assertEquals("Counts every title, not only the cards", 4, TraktRows.onYourServices(context, ROW));
        assertNull(TraktRows.kept(context, "trakt:another"));
        TraktRows.store(context).edit().putString("trakt:damaged", "{not json").commit();
        assertNull(TraktRows.kept(context, "trakt:damaged"));
        assertEquals(0, TraktRows.onYourServices(context, "trakt:damaged"));
        TraktRows.forgetAllBut(context, Set.of("trakt:damaged"));
        assertNull(TraktRows.kept(context, ROW));
        assertTrue(TraktRows.store(context).contains("trakt:damaged"));
    }

    @Test
    public void theDaysCheckTellsHomeOnlyWhenTheTitlesAreNew() throws Exception
    {
        aListOfFive();
        AtomicInteger changed = new AtomicInteger();
        TraktRows.check(context, ROW, 7, false, 20, Set.of("tv:2"), changed::incrementAndGet);
        until(() -> changed.get() == 1);
        assertEquals(3, TraktRows.kept(context, ROW).streams().size());
        TraktRows.check(context, ROW, 7, false, 20, Set.of("tv:2"), changed::incrementAndGet);
        assertEquals("Not due: Trakt isn't asked again", 1, TraktFixture.ASKED.size());
        age(TraktRows.DAY_MS + 1);
        TraktRows.check(context, ROW, 7, false, 20, Set.of("tv:2"), changed::incrementAndGet);
        until(() -> TraktFixture.ASKED.size() == 2 && !TraktRows.due(context, ROW, TraktRows.asked(context, 7, 20),
                                                                     System.currentTimeMillis()));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("The same titles: Home stays as it is", 1, changed.get());
    }

    @Test
    public void aCheckThatFailsKeepsTheRowAndWaitsAnHour() throws Exception
    {
        aListOfFive();
        AtomicInteger changed = new AtomicInteger();
        TraktRows.check(context, ROW, 7, false, 20, Set.of(), changed::incrementAndGet);
        until(() -> changed.get() == 1);
        age(TraktRows.DAY_MS + 1);
        TraktFixture.answer("lists/7/items/movie,show?page=1&limit=100", "Service unavailable");
        TraktRows.check(context, ROW, 7, false, 20, Set.of(), changed::incrementAndGet);
        until(() -> TraktRows.store(context).contains("tried:" + ROW));
        assertEquals(4, TraktRows.kept(context, ROW).streams().size());
        assertEquals(1, changed.get());
        int asked = TraktFixture.ASKED.size();
        TraktRows.check(context, ROW, 7, false, 20, Set.of(), changed::incrementAndGet);
        assertEquals(asked, TraktFixture.ASKED.size());
    }

    /** The last check is made to have been this long ago. */
    private void age(long by) throws Exception
    {
        org.json.JSONObject kept = new org.json.JSONObject(TraktRows.store(context).getString(ROW, "{}"));
        kept.put("at", kept.getLong("at") - by);
        TraktRows.store(context).edit().putString(ROW, kept.toString()).commit();
    }

    private interface Check
    {
        boolean now() throws Exception;
    }

    private static void until(Check done) throws Exception
    {
        long limit = System.currentTimeMillis() + 60_000;
        while (!done.now())
        {
            assertTrue("Never happened", System.currentTimeMillis() < limit);
            Thread.sleep(10);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }
}
