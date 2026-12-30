package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PageTabs;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/** The audit's check 4 (speed): Files is drawn once as it opens, and adds up only what its open tab shows. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class FilesDrawnOnceTest
{
    private static View find(View root, String words)
    {
        ArrayList<View> found = new ArrayList<>();
        root.findViewsWithText(found, words, View.FIND_VIEWS_WITH_TEXT);
        return found.isEmpty() ? null : found.get(0);
    }

    @Test
    public void openingFilesDrawsItsTabOnceAndLeavesYourLibraryForLater() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        int[] drawn = {0};
        ViewGroup body = ReflectionHelpers.getField(page, "body");
        body.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener()
        {
            @Override
            public void onChildViewAdded(View parent, View child)
            {
                drawn[0] += child instanceof ScrollView ? 1 : 0;
            }

            @Override
            public void onChildViewRemoved(View parent, View child)
            {
            }
        });
        AtomicReference<Thread> addedUpOn = new AtomicReference<>();
        page.together(() -> {
            page.update(LibraryCareCounts.count(List.of(), false, video -> false), 12, 0, false);
            page.setDevices(List.of(new FilesPage.Device("Internal storage", "This device", false, 12, 0, 0, null)),
                            device -> { });
            page.setConnections(List.of(), null);
            page.setSources(List.of(), source -> { });
            page.setStats(() -> {
                addedUpOn.set(Thread.currentThread());
                return LibraryStats.of(new ArrayList<>(), 0);
            });
        });
        assertEquals("four sets of figures, one drawing", 1, drawn[0]);
        assertNotNull("with what they said", find(page, "Internal storage"));
        for (int i = 0; i < 200 && addedUpOn.get() == null; i++)
        {
            Thread.sleep(5);
        }
        assertNotNull(addedUpOn.get());
        assertNotSame("not while the page opens", Looper.getMainLooper().getThread(), addedUpOn.get());
        Shadows.shadowOf(Looper.getMainLooper()).idle();

        addedUpOn.set(null);
        PageTabs tabs = ReflectionHelpers.getField(page, "tabs");
        tabs.select(FilesPage.YOUR_LIBRARY);
        assertNull("worked out already", addedUpOn.get());
        assertEquals(2, drawn[0]);
    }

    /** A film that says how often it was asked for its number, and for its address as a link. */
    private static final class Asked extends Movie
    {
        private static int numbers;
        private static int links;

        Asked(long id, String path)
        {
            super(id, path, "A Made Up Film " + id, id, "", 2021, 7, "", null, 100000, 0, 0, 0, false, false, false,
                  false, id, 0, 1920, 1080, null, null, null, null, 0, 1, 1000, 0);
        }

        @Override
        public long getId()
        {
            numbers++;
            return super.getId();
        }

        @Override
        public Uri getFileUri()
        {
            links++;
            return super.getFileUri();
        }
    }

    private static int scrolls(ViewGroup body)
    {
        int count = 0;
        for (int i = 0; i < body.getChildCount(); i++)
        {
            count += body.getChildAt(i) instanceof ScrollView ? 1 : 0;
        }
        return count;
    }

    @Test
    public void filesWaitsForItsFiguresBeforeItDrawsAnything()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        FilesPage page = new FilesPage(activity);
        ViewGroup body = ReflectionHelpers.getField(page, "body");
        assertEquals("made, and not drawn yet", 0, scrolls(body));
        page.setDevices(List.of(new FilesPage.Device("Internal storage", "This device", false, 12, 0, 0, null)),
                        device -> { });
        assertEquals(1, scrolls(body));
        View first = body.getChildAt(0);
        page.reset();
        assertSame("chosen again from the top bar: the new figures draw it, not the old ones", first,
                   body.getChildAt(0));
        page.together(() -> { });
        assertNotSame(first, body.getChildAt(0));
        assertNotNull(find(page, "Internal storage"));
    }

    @Test
    public void theUnmatchedAreLookedForOnceForEachReading()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        MismatchStore.clear();
        FilesPage page = new FilesPage(activity);
        List<Base> films = new ArrayList<>();
        for (int i = 1; i <= 50; i++)
        {
            films.add(new Asked(i, "/storage/Films/A Made Up Film " + i + ".mkv"));
        }
        MismatchStore.workOutNow(films);
        ReflectionHelpers.setField(page, "counts", LibraryCareCounts.count(films, false, film -> false));
        List<Base> media = ReflectionHelpers.getField(page, "media");
        media.addAll(films);
        Asked.numbers = 0;
        for (int i = 0; i < 3; i++)
        {
            ReflectionHelpers.callInstanceMethod(page, "publishBadge");
        }
        assertEquals("each film once, however often the badge asks", 50, Asked.numbers);
    }

    @Test
    public void aFilmOnThisDeviceIsNotTurnedIntoALinkForAConnection()
    {
        List<Base> films = List.of(new Asked(1, "/storage/Films/One.mkv"), new Asked(2, "/storage/Films/Two.mkv"),
                                   new Asked(3, "sshj://box.example:2222/films/Three.mkv"));
        Asked.links = 0;
        assertEquals(1, FilesPageData.countUnder(films, "sshj://box.example:2222/films"));
        assertEquals("a path can't be in a connection's folder", 0, Asked.links);
        assertEquals(2, FilesPageData.countUnder(films, "file:///storage/Films"));
        assertEquals(2, FilesPageData.countUnder(films, "/storage/Films"));
    }
}
