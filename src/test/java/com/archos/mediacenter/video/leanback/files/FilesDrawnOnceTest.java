package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.archos.environment.ArchosUtils;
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
}
