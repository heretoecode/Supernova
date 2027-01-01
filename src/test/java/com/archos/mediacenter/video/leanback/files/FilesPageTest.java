package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.view.View;

import com.archos.mediacenter.video.leanback.PageTabs;

import java.util.Collections;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class FilesPageTest
{
    @Test
    public void opensOnThisDeviceAndLibraryCareSaysNoneWithoutAnArrow()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        PageTabs tabs = findTabs(page);
        // Files opens on This Device every time (F2).
        assertEquals(FilesPage.THIS_DEVICE, tabs.openTab());
        LibraryCareCounts counts = LibraryCareCounts.count(Collections.emptyList(), false, video -> false);
        page.update(counts, 1808, System.currentTimeMillis() - 12 * 60_000L, false);
        tabs.select(FilesPage.LIBRARY_CARE);
        View first = page.findViewWithTag("files.row.first");
        assertNotNull(first);
        assertTrue(first.isFocusable());
        // P5 (owner, 27 Nov; replaces F46's "a None row does nothing"): with none missing, OK runs Check now.
        assertEquals("Missing files, Check now", String.valueOf(first.getContentDescription()));
        assertTrue(first.hasOnClickListeners());
        // The tab row's right end is only the scan control (F18).
        assertEquals("Scan library", FilesScanWords.status(false, null, 0));
        assertEquals("Looking for new videos…", FilesScanWords.status(true, null, 0));
    }

    @Test
    public void scanOneSourceOpensAMenuOfEverySource()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        java.util.List<FilesPage.Source> scanned = new java.util.ArrayList<>();
        java.util.List<FilesPage.Source> sources = java.util.List.of(
            new FilesPage.Source("This device", android.net.Uri.parse("file:///storage/Movies"), true),
            new FilesPage.Source("Media server", android.net.Uri.parse("smb://server/Films"), false));
        page.setSources(sources, scanned::add);
        findTabs(page).select(FilesPage.LIBRARY_CARE);
        // FILES.md: one "Scan one source" row; OK opens a menu of every source (no buttons per source on the page).
        assertNull(findByDescription(page, "Media server, Scan one source"));
        View row = findByDescription(page, "Scan one source");
        assertNotNull(row);
        row.performClick();
        android.app.Dialog menu = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNotNull("Scan one source opens a menu", menu);
        View server = findText(menu.getWindow().getDecorView(), "Media server");
        assertNotNull("Every source is in the menu", server);
        assertNotNull(findText(menu.getWindow().getDecorView(), "This device"));
        clickable(server).performClick();
        assertEquals("Media server", scanned.get(0).label);
    }

    private static View findText(View view, String start)
    {
        if (view instanceof android.widget.TextView
            && ((android.widget.TextView) view).getText().toString().startsWith(start))
        {
            return view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++)
            {
                View found = findText(group.getChildAt(index), start);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }

    private static View clickable(View view)
    {
        View at = view;
        while (at != null && !at.isClickable() && at.getParent() instanceof View)
        {
            at = (View) at.getParent();
        }
        return at;
    }

    @Test
    public void connectionsShowTheLoginAndTheFourButtons()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        page.setConnections(java.util.List.of(new FilesPage.Connection(
            "Office PC", android.net.Uri.parse("sftp://office/videos"), false, 512, 0, "alex")), null);
        findTabs(page).select(FilesPage.CONNECTIONS);
        View first = page.findViewWithTag("files.row.first");
        assertNotNull(first);
        assertEquals("Office PC · alex, Not reachable", String.valueOf(first.getContentDescription()));
        for (String button : new String[] {"Open", "Edit"})
        {
            assertNotNull(button, findByDescription(page, button + ", Office PC"));
        }
        // #331: Test and Remove are under More.
        findByDescription(page, "More, Office PC").performClick();
        for (String item : new String[] {"Test", "Remove"})
        {
            assertNotNull(item, MorePress.item(page, item));
        }
        assertNotNull(findByDescription(page, "Add a connection"));
    }

    private static View findByDescription(View view, String start)
    {
        if (view.getContentDescription() != null && view.getContentDescription().toString().startsWith(start))
        {
            return view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++)
            {
                View found = findByDescription(group.getChildAt(index), start);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }

    @Test
    public void thisDeviceListsStorageAndOpensIt()
    {
        VideosAllowed.give();
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        java.util.List<String> opened = new java.util.ArrayList<>();
        page.setDevices(java.util.List.of(
            new FilesPage.Device("This device", "", false, 310, 14_200_000_000L, 32_000_000_000L),
            new FilesPage.Device("Backup drive", "USB drive", true, 1203, 1_100_000_000_000L, 2_000_000_000_000L)),
            device -> opened.add(device.name));
        findTabs(page).select(FilesPage.THIS_DEVICE);
        View first = page.findViewWithTag("files.row.first");
        assertNotNull(first);
        first.performClick();
        assertEquals("This device", opened.get(0));
    }

    static PageTabs findTabs(View view)
    {
        if (view instanceof PageTabs)
        {
            return (PageTabs) view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++)
            {
                PageTabs found = findTabs(group.getChildAt(index));
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }
}
