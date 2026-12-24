package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.health.InventoryFixture;
import com.archos.mediaprovider.video.ScanProcessLock;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P95 (REVIEW_0158_19; BRIEF_0158_E §1.2). The owner's Library Care said 4 missing (badge, pill, top-bar dot) and
 * opened to "Nothing is missing": the count read every "missing" marker, the list only those still true (four were
 * left from titles relinked to the seedbox's other folder). Now one query, the inventory, for all four places.
 * Fails before (the badge counts the stale markers: 4 against an empty list); passes after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class P95MissingCountTest
{
    @After
    public void tearDown()
    {
        InventoryFixture.clear();
    }

    private static int dot(Activity activity)
    {
        return PreferenceManager.getDefaultSharedPreferences(activity).getInt("supernova_files_badge", -1);
    }

    private static FilesPage page(Activity activity, List<Base> media)
    {
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        page.setMedia(media);
        page.update(LibraryCareCounts.count(media, false, video -> false), media.size(), 0, false);
        return page;
    }

    private static Map<String, Object> markers(Activity activity, Map<Long, String> found)
    {
        android.content.SharedPreferences.Editor health =
            activity.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0).edit();
        Map<String, Object> markers = new HashMap<>();
        for (Map.Entry<Long, String> marker : found.entrySet())
        {
            String where = SupernovaLibraryPolicy.canonical(android.net.Uri.parse(marker.getValue()));
            health.putString("media:" + marker.getKey(), where);
            markers.put("media:" + marker.getKey(), where);
        }
        health.commit();
        return markers;
    }

    @Test
    public void fourMissingShowFourEverywhereAndListFour()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Map<Long, String> paths = new HashMap<>();
        for (long id = 1; id <= 4; id++)
            paths.put(id, "sftp://box.example/media/TV/Made.Up.Show/S01E0" + id + ".mkv");
        InventoryFixture.publish(paths, markers(activity, paths));
        FilesPage page = page(activity, new ArrayList<>());
        assertEquals(4, page.missingCount());
        assertEquals(4, dot(activity));
        FilesPageTest.findTabs(page).select(FilesPage.LIBRARY_CARE);
        View row = find(page, "Missing files, 4 files");
        assertNotNull("the pill says 4 files", row);
        row.performClick();
        int listed = 0;
        for (long id = 1; id <= 4; id++)
            if (findText(page, "Made-up title " + id) != null)
                listed++;
        assertEquals("the list shows the same 4", 4, listed);
    }

    /** R414: Remove pressed again while a scan keeps it waiting: the second go would say "nothing was removed". */
    @Test
    public void pressedTwiceItIsRemovedOnce() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Map<Long, String> paths = Map.of(1L, "sftp://box.example/media/TV/Made.Up.Show/S01E01.mkv");
        InventoryFixture.publish(paths, markers(activity, paths));
        FilesPage page = page(activity, new ArrayList<>());
        FilesPageTest.findTabs(page).select(FilesPage.LIBRARY_CARE);
        find(page, "Missing files, 1 file").performClick();
        try (ScanProcessLock scan = ScanProcessLock.acquire(new File(activity.getFilesDir(), "supernova-scan.lock"),
                                                            () -> false))
        {
            pressRemove(page);
            assertNotNull(findText(page, "Removing…"));
            pressRemove(page);
            assertEquals(1, atWork().size());
            for (Thread one : atWork())
            {
                one.interrupt();
                one.join(5000);
            }
        }
    }

    private static void pressRemove(FilesPage page)
    {
        View word = findText(page, "Remove");
        while (!word.isClickable())
        {
            word = (View) word.getParent();
        }
        word.performClick();
    }

    private static List<Thread> atWork()
    {
        List<Thread> found = new ArrayList<>();
        for (Thread one : Thread.getAllStackTraces().keySet())
        {
            if ("FilesMissing".equals(one.getName()))
            {
                found.add(one);
            }
        }
        return found;
    }

    @Test
    public void markersLeftFromRelinkedTitlesCountNothing()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Map<Long, String> paths = new HashMap<>();
        Map<Long, String> old = new HashMap<>();
        for (long id = 1; id <= 4; id++)
        {
            // Relinked to the folder that holds the titles; the markers still name the empty one.
            paths.put(id, "sftp://box.example/media/TV/Made.Up.Show/S01E0" + id + ".mkv");
            old.put(id, "sftp://box.example/media2/TV/Made.Up.Show/S01E0" + id + ".mkv");
        }
        InventoryFixture.publish(paths, markers(activity, old));
        FilesPage page = page(activity, new ArrayList<>());
        assertEquals(0, page.missingCount());
        assertEquals("no dot", 0, dot(activity));
        FilesPageTest.findTabs(page).select(FilesPage.LIBRARY_CARE);
        assertNotNull("the pill says Check now, no count", find(page, "Missing files, Check now"));
    }

    private static View find(View view, String description)
    {
        if (description.equals(String.valueOf(view.getContentDescription())))
            return view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                View found = find(((ViewGroup) view).getChildAt(i), description);
                if (found != null)
                    return found;
            }
        return null;
    }

    private static View findText(View view, String text)
    {
        if (view instanceof TextView && ((TextView) view).getText().toString().equals(text))
            return view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                View found = findText(((ViewGroup) view).getChildAt(i), text);
                if (found != null)
                    return found;
            }
        return null;
    }
}
