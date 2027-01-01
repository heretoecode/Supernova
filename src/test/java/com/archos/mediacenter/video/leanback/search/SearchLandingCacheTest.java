package com.archos.mediacenter.video.leanback.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.RequestCreator;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** #388: which pictures Search makes ready before it opens, at which size, and which it never asks for twice. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class SearchLandingCacheTest
{
    private final Map<String, String> asked = new TreeMap<>();
    private final List<SearchLanding.Card> genres = new ArrayList<>();
    private final List<SearchLanding.Card> people = new ArrayList<>();
    private Context context;
    private MockedStatic<Picasso> pictures;
    private MockedStatic<SearchLanding> library;

    @Before
    public void setup()
    {
        context = RuntimeEnvironment.getApplication();
        SearchLandingCache.put(null, Collections.emptyMap());
        Picasso picasso = mock(Picasso.class);
        when(picasso.load(any(Uri.class))).thenAnswer(load -> request(load.getArgument(0).toString()));
        pictures = mockStatic(Picasso.class);
        pictures.when(Picasso::get).thenReturn(picasso);
        library = mockStatic(SearchLanding.class);
        library.when(() -> SearchLanding.load(any())).thenAnswer(read -> new SearchLanding(genres, people));
    }

    @After
    public void close()
    {
        library.close();
        pictures.close();
        SearchLandingCache.put(null, Collections.emptyMap());
    }

    private RequestCreator request(String address)
    {
        RequestCreator request = mock(RequestCreator.class);
        int[] size = new int[2];
        when(request.resize(anyInt(), anyInt())).thenAnswer(resize -> {
            size[0] = resize.getArgument(0);
            size[1] = resize.getArgument(1);
            return request;
        });
        when(request.centerCrop()).thenReturn(request);
        try
        {
            when(request.get()).thenAnswer(get -> {
                asked.merge(address, size[0] + "x" + size[1], (before, again) -> before + ", again " + again);
                if (address.contains("missing"))
                    throw new IOException("no such picture");
                return Bitmap.createBitmap(size[0], size[1], Bitmap.Config.ARGB_8888);
            });
        }
        catch (IOException impossible)
        {
            throw new AssertionError(impossible);
        }
        return request;
    }

    private void prepare()
    {
        ReflectionHelpers.callStaticMethod(SearchLandingCache.class, "prepareNow",
                                           ReflectionHelpers.ClassParameter.from(Context.class, context));
    }

    private static SearchLanding.Card card(String name)
    {
        return new SearchLanding.Card(name, 3, "file:///" + name + ".jpg");
    }

    @Test
    public void twoRowsOfGenresAndOneOfPeopleAreMadeReadyAndNoMore()
    {
        for (int i = 0; i < 12; i++)
        {
            genres.add(card("genre" + i));
            people.add(card("person" + i));
        }
        prepare();
        assertEquals("eight genres and seven people", 15, asked.size());
        assertNotNull("the last genre on show", SearchLandingCache.picture("file:///genre7.jpg"));
        assertNull("one nobody sees", SearchLandingCache.picture("file:///genre8.jpg"));
        assertNotNull("the last person on show", SearchLandingCache.picture("file:///person6.jpg"));
        assertNull("one nobody sees", SearchLandingCache.picture("file:///person7.jpg"));
        assertEquals("a genre in its card's size", "214x120", asked.get("file:///genre0.jpg"));
        assertEquals("a person in theirs", "112x168", asked.get("file:///person0.jpg"));
        assertEquals("the landing itself is kept", 12, SearchLandingCache.landing().genres.size());
    }

    @Test
    public void aSmallLibraryMakesReadyWhatItHas()
    {
        genres.add(card("genre0"));
        people.add(card("person0"));
        prepare();
        assertEquals(2, asked.size());
        assertNotNull(SearchLandingCache.picture("file:///genre0.jpg"));
        assertNotNull(SearchLandingCache.picture("file:///person0.jpg"));
    }

    @Test
    public void aCardWithoutAPictureAsksForNoneAndOneThatCannotBeHadIsLeftOut()
    {
        genres.add(new SearchLanding.Card("Drama", 3, ""));
        genres.add(card("missing"));
        genres.add(card("genre2"));
        prepare();
        assertEquals("only real addresses are asked", 2, asked.size());
        assertNull(SearchLandingCache.picture("file:///missing.jpg"));
        assertNotNull("the one after it is still made ready", SearchLandingCache.picture("file:///genre2.jpg"));
        assertNull(SearchLandingCache.picture(null));
    }

    @Test
    public void theSamePictureIsAskedForOnceAndKeptFromOneLibraryReadToTheNext()
    {
        genres.add(card("same"));
        genres.add(card("same"));
        prepare();
        Bitmap first = SearchLandingCache.picture("file:///same.jpg");
        prepare();
        assertEquals("one address, one reading", "214x120", asked.get("file:///same.jpg"));
        assertSame(first, SearchLandingCache.picture("file:///same.jpg"));
    }

    @Test
    public void aPictureKeptInAnotherSizeIsReadAnew()
    {
        for (int[] old : new int[][] {{100, 120}, {214, 60}})
        {
            asked.clear();
            genres.clear();
            genres.add(card("genre0"));
            Bitmap small = Bitmap.createBitmap(old[0], old[1], Bitmap.Config.ARGB_8888);
            SearchLandingCache.put(null, Map.of("file:///genre0.jpg", small));
            prepare();
            assertEquals("214x120", asked.get("file:///genre0.jpg"));
            assertEquals(214, SearchLandingCache.picture("file:///genre0.jpg").getWidth());
        }
    }

    @Test
    public void withoutTheAppThereIsNothingToPrepare()
    {
        SearchLandingCache.prepare(null);
        assertNull(SearchLandingCache.landing());
    }

    @Test
    public void theLibraryReadIsAnsweredOnAQuietWorkerOnceForEachRead() throws Exception
    {
        // Two reads close together are one preparation; the next read after it is another.
        java.util.concurrent.ExecutorService worker =
            ReflectionHelpers.getStaticField(SearchLandingCache.class, "WORKER");
        java.util.concurrent.CountDownLatch busy = new java.util.concurrent.CountDownLatch(1);
        worker.execute(() -> {
            try
            {
                busy.await();
            }
            catch (InterruptedException stopped)
            {
                Thread.currentThread().interrupt();
            }
        });
        SearchLandingCache.prepare(context);
        SearchLandingCache.prepare(context);
        int waiting = ((java.util.concurrent.atomic.AtomicBoolean) ReflectionHelpers.getStaticField(
            SearchLandingCache.class, "PENDING")).get() ? 1 : 0;
        busy.countDown();
        worker.submit(() -> { }).get(20, java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("the second waited for nothing", 1, waiting);
        assertEquals("and the next read may ask again", false,
                     ((java.util.concurrent.atomic.AtomicBoolean) ReflectionHelpers.getStaticField(
                         SearchLandingCache.class, "PENDING")).get());
    }
}
