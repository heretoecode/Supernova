package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;
import android.view.View;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.ListUpdateCallback;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** R431: with 10,000 films, going from Movies to TV Shows or turning the order round held the screen for good. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class ListChangeTest
{
    private static final int SOON_MS = 1_500;

    @Before
    public void offline()
    {
        PreviewAsyncFixtures.offlineTransport();
        ReflectionHelpers.setStaticField(Picasso.class, "singleton",
                                         new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
    }

    @After
    public void drained() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    /** A list that only does what it is told, row by row. */
    private static final class Told implements ListUpdateCallback
    {
        final List<String> rows;
        int removed;
        int inserted;

        Told(List<String> before)
        {
            rows = new ArrayList<>(before);
        }

        @Override
        public void onInserted(int position, int count)
        {
            inserted += count;
            rows.addAll(position, Collections.nCopies(count, "new"));
        }

        @Override
        public void onRemoved(int position, int count)
        {
            removed += count;
            rows.subList(position, position + count).clear();
        }

        @Override
        public void onMoved(int from, int to)
        {
            rows.add(to, rows.remove(from));
        }

        @Override
        public void onChanged(int position, int count, Object payload)
        {
            for (int row = position; row < position + count; row++)
            {
                rows.set(row, "new");
            }
        }
    }

    /** Afterwards every row is the right one, or has been made anew. Rows in "changed" look different now. */
    private static Told follow(List<String> before, List<String> after, String changed)
    {
        Told list = new Told(before);
        new ListChange(before, after).tell((was, is) -> !after.get(is).equals(changed), list);
        assertEquals(after.size(), list.rows.size());
        for (int row = 0; row < after.size(); row++)
        {
            String shown = list.rows.get(row);
            assertTrue(row + " shows " + shown, shown.equals("new") || shown.equals(after.get(row)));
            assertFalse("still as it was", shown.equals(changed));
        }
        return list;
    }

    private static List<String> titles(String kind, int count)
    {
        List<String> titles = new ArrayList<>();
        titles.add("hero");
        for (int number = 1; number <= count; number++)
        {
            titles.add(kind + number);
        }
        return titles;
    }

    @Test
    public void whateverChangesTheListIsRightAfterwards()
    {
        Random dice = new Random(7);
        for (int size : new int[] {0, 1, 3, 60, 9_000})
        {
            for (int turn = 0; turn < 12; turn++)
            {
                List<String> before = titles("film", size);
                List<String> after = new ArrayList<>(before);
                Collections.shuffle(turn % 3 == 0 ? after : after.subList(0, Math.min(3, after.size())), dice);
                after.subList(0, dice.nextInt(1 + after.size() / 2)).clear();
                after.addAll(dice.nextInt(1 + after.size()), titles("other", dice.nextInt(20)).subList(0, 1));
                follow(before, after, "film" + size);
                follow(after, before, "film1");
            }
        }
    }

    @Test
    public void aFewChangesAmongManyLeaveTheRestAlone()
    {
        List<String> before = titles("film", 10_000);
        List<String> after = new ArrayList<>(before);
        after.remove(9_000);
        after.remove(40);
        after.add(12, "added");
        assertFalse(new ListChange(before, after).swaps(500));
        Told list = follow(before, after, "film77");
        assertEquals(2, list.removed);
        assertEquals(1, list.inserted);
        assertEquals("film500", list.rows.get(500));
    }

    /** 0.161.2: each redraw looked all 10,000 titles up, twice, though none had changed: a second on the emulator. */
    @Test
    public void whatHasNotChangedIsNotLookedUp()
    {
        List<String> before = titles("film", 10_000);
        List<String> after = new ArrayList<>(before);
        after.remove(5_000);
        ListChange change = new ListChange(before, after);
        int[] was = ReflectionHelpers.getField(change, "was");
        assertEquals("only the one that went", 1, Arrays.stream(was).filter(number -> number >= 0).count());
        List<Integer> gone = new ArrayList<>();
        change.tell((old, now) -> true, new ListUpdateCallback()
        {
            @Override
            public void onInserted(int position, int count)
            {
                fail("nothing came");
            }

            @Override
            public void onRemoved(int position, int count)
            {
                gone.add(position);
                gone.add(count);
            }

            @Override
            public void onMoved(int from, int to)
            {
                fail("nothing moved");
            }

            @Override
            public void onChanged(int position, int count, Object payload)
            {
                fail("nothing changed");
            }
        });
        assertEquals(List.of(5_000, 1), gone);
    }

    @Test
    public void whatIsAlikeAtTheTopStaysWhenTheRestIsSwapped()
    {
        ListChange change = new ListChange(titles("film", 10_000), titles("show", 1_000));
        assertFalse(change.swaps(0));
        assertTrue(change.swaps(1));
        assertEquals("hero", follow(titles("film", 10_000), titles("show", 1_000), null).rows.get(0));
    }

    private static long worked(Runnable work)
    {
        long began = WorkDone.nanos();
        work.run();
        return (WorkDone.nanos() - began) / 1_000_000;
    }

    @Test
    public void everyPageOfAHugeLibraryOpensAtOnce() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        PreviewPages pages = new PreviewPages(host.get(), (card, item) -> {
        });
        host.get().setContentView(pages, new FrameLayout.LayoutParams(-1, -1));
        Snapshot library = BigLibrary.of(BigLibrary.FILMS, BigLibrary.SHOWS, 2);
        pages.setSnapshot(library);
        PreviewPagesTest.layout(pages);
        for (int tab : new int[] {1, 2, 1, 0, 2, 0})
        {
            long took = worked(() -> pages.setTab(tab));
            System.out.println("R431 to page " + tab + ": " + took + " ms");
            assertTrue("page " + tab + " took " + took + " ms", took < SOON_MS);
            PreviewPagesTest.layout(pages);
        }
        pages.setTab(1);
        PreviewPagesTest.layout(pages);
        View order = pages.findViewWithTag("control:0");
        assertTrue(order.requestFocus());
        for (boolean up : new boolean[] {false, true, false})
        {
            long took = worked(() -> ReflectionHelpers.callInstanceMethod(
                pages, "setOrder", ReflectionHelpers.ClassParameter.from(boolean.class, up)));
            System.out.println("R431 the order turned: " + took + " ms");
            assertTrue("the order took " + took + " ms", took < SOON_MS);
            PreviewPagesTest.layout(pages);
            assertTrue("the remote stays on the toolbar", pages.findFocus() != null
                && String.valueOf(pages.findFocus().getTag()).startsWith("control:"));
        }
        host.pause().stop().destroy();
    }
}
