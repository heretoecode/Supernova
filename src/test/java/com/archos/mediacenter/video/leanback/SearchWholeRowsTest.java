package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.archos.mediacenter.video.leanback.search.PreviewSearchTestAccess;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Search's two lists show whole rows only and share the page by them (#309, #310, #311; SEARCH.md R153). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class SearchWholeRowsTest
{
    private static final String[] STREAMS = {"Harbour Lights II", "The Long Tide", "Northern Coast", "Salt Road",
        "Lantern Bay", "The Ferryman", "Undertow", "Breakwater", "Low Water", "The Mole"};

    private ActivityController<TopNavigationTest.Host> host;
    private TopNavigation nav;
    private PreviewSearch search;

    @Before
    public void setUp()
    {
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        search = new PreviewSearch(host.get(), 0, null);
        nav = new TopNavigation(host.get(), search, n -> {
        }, () -> true);
        nav.selectTab(5);
        host.get().setContentView(nav);
    }

    @After
    public void tearDown()
    {
        host.pause().stop().destroy();
    }

    private void find(String typed, int library, int streams) throws Exception
    {
        List<Object> films = new ArrayList<>();
        for (int i = 1; i <= library; i++)
        {
            String name = "Slow Burn " + i;
            films.add(new Movie(i, "/storage/Films/" + name + ".mkv", name, i, "", 2015, 0, "", null, 6720000, 0, 0,
                                0, false, false, false, false, i, 0, 1920, 1080, null, null, null, null, 0, 1, 1000,
                                0));
        }
        PreviewSearchTestAccess.results(search, typed, films, null);
        if (streams > 0)
        {
            PreviewSearchTestAccess.streams(search, "Stream more from the world of Slow Burn", "Disney+",
                                            java.util.Arrays.copyOf(STREAMS, streams));
        }
        for (int i = 0; i < 6; i++)
        {
            Thread.sleep(20);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100));
        }
        Review0158Fixture.settle(nav);
    }

    private RecyclerView library()
    {
        return (RecyclerView) ((ViewGroup) search.findViewWithTag("search.library")).getChildAt(1);
    }

    private View streaming()
    {
        return search.findViewWithTag("search.streaming.list");
    }

    private void press(int key)
    {
        search.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        search.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        Review0158Fixture.settle(nav);
    }

    private int remote()
    {
        View focus = library().findFocus();
        return focus == null ? -1 : library().getChildAdapterPosition(library().findContainingItemView(focus));
    }

    @Test
    public void everyRowThatShowsIsWholeAllTheWayDownAndUp() throws Exception
    {
        find("slow", 12, 10);
        PreviewPagesTest.capture(nav, "search-whole-rows");
        int shown = PreviewSearchTestAccess.wholeRows(library()).size();
        assertTrue("three rows or more, not " + shown, shown >= 3);
        assertTrue("three to stream or more", PreviewSearchTestAccess.wholeRows(streaming()).size() >= 3);
        assertFalse("nothing above before it has scrolled", PreviewSearchTestAccess.more(library(), true));
        assertTrue(PreviewSearchTestAccess.more(library(), false));
        library().getChildAt(0).requestFocus();
        for (int row = 1; row < 12; row++)
        {
            press(KeyEvent.KEYCODE_DPAD_DOWN);
            List<Integer> whole = PreviewSearchTestAccess.wholeRows(library());
            assertEquals(row, remote());
            assertTrue("row " + row + " stands whole among " + whole, whole.contains(row));
            assertEquals("no row is lost on the way", shown, whole.size());
            assertEquals("by a row at a time", Math.max(0, row - shown + 1), (int) whole.get(0));
        }
        assertFalse(PreviewSearchTestAccess.more(library(), false));
        assertTrue(PreviewSearchTestAccess.more(library(), true));
        for (int row = 10; row >= 0; row--)
        {
            press(KeyEvent.KEYCODE_DPAD_UP);
            assertTrue(PreviewSearchTestAccess.wholeRows(library()).contains(row));
            assertEquals(shown, PreviewSearchTestAccess.wholeRows(library()).size());
        }
        assertFalse(PreviewSearchTestAccess.more(library(), true));
    }

    @Test
    public void withOneMatchTheStreamingListMovesUpAndTakesTheRest() throws Exception
    {
        find("slow", 12, 10);
        int each = PreviewSearchTestAccess.wholeRows(streaming()).size();
        int rows = PreviewSearchTestAccess.wholeRows(library()).size() + each;
        find("slow", 1, 10);
        PreviewPagesTest.capture(nav, "search-one-match");
        assertEquals(List.of(0), PreviewSearchTestAccess.wholeRows(library()));
        assertEquals("the rest is the streaming list's", rows - 1,
                     PreviewSearchTestAccess.wholeRows(streaming()).size());
        View row = library().getChildAt(0);
        View part = search.findViewWithTag("search.library");
        View heading = search.findViewWithTag("search.streaming.heading");
        int foot = part.getTop() + library().getTop() + row.getBottom();
        int gap = ((View) heading.getParent()).getTop() + heading.getTop() - foot;
        assertEquals("64 px from the last match to the next heading", 64, gap, 4);
    }

    /** The first letter typed matches thousands of a big library: only the rows that show are made, or it freezes. */
    @Test
    public void thousandsOfMatchesMakeOnlyTheRowsThatShow() throws Exception
    {
        int[] most = {0};
        library().addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener()
        {
            @Override
            public void onChildViewAttachedToWindow(View row)
            {
                most[0] = Math.max(most[0], library().getChildCount());
            }

            @Override
            public void onChildViewDetachedFromWindow(View row)
            {
            }
        });
        find("slow", 2000, 10);
        assertTrue("rows show", most[0] > 0);
        assertTrue("rows made at once: " + most[0], most[0] < 30);
    }

    /** Also spotted: with Your services on, the tips under the keyboard ran off the foot of the screen. */
    @Test
    public void everyTipUnderTheKeyboardIsOnThePage() throws Exception
    {
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(host.get()).edit()
            .putBoolean(com.archos.mediacenter.video.streaming.StreamingRepository.ENABLED, true).commit();
        search = new PreviewSearch(host.get(), 0, null);
        nav = new TopNavigation(host.get(), search, n -> {
        }, () -> true);
        nav.selectTab(5);
        host.get().setContentView(nav);
        Review0158Fixture.settle(nav);
        ViewGroup tips = search.findViewWithTag("search.tips");
        assertEquals("the heading and five tips", 6, tips.getChildCount());
        ViewGroup column = (ViewGroup) tips.getParent();
        for (int i = 0; i < 6; i++)
        {
            int foot = tips.getTop() + tips.getChildAt(i).getBottom();
            assertTrue("tip " + i + " ends at " + foot + " of " + column.getHeight(), foot <= column.getHeight());
        }
        PreviewPagesTest.capture(nav, "search-tips-whole");
    }

    @Test
    public void aGenreIsntSaidAgainAndTheButtonNamesTheService() throws Exception
    {
        find("drama", 2, 3);
        assertNotNull(Review0158Fixture.anyText(search, "2015 · Movie · 1 h 52 min"));
        assertNotNull(Review0158Fixture.anyText(search, "Disney+"));
        assertNull(Review0158Fixture.anyText(search, "Open Disney+"));
    }
}
