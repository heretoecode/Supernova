package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.View;

import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;

import java.util.Arrays;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/**
 * P94 (owner, 6 Dec; mock-ups versions-and-folders/tv/04 and 05): Open on a connection with several folders opens its
 * Top Folders page (before: a menu of folder names). Each folder shows Included / Excluded with its count; the
 * focused row shows Open · Exclude; Exclude keeps the folder listed, marked Excluded, and Undo brings it back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P94TopFoldersTest
{
    @Before
    public void cleanShortcuts()
    {
        ShortcutDbAdapter.VIDEO.close();
        ReflectionHelpers.setField(ShortcutDbAdapter.VIDEO, "mDbHelper", null);
        RuntimeEnvironment.getApplication().deleteDatabase("shortcuts_db");
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit().clear().commit();
    }

    @Test
    public void openShowsTopFoldersAndExcludeKeepsTheFolderListed() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        List<FilesPage.Connection> grouped = FilesPageData.byServer(Arrays.asList(
            new FilesPage.Connection("Seedbox", Uri.parse("sftp://seedbox.example.net/media"), true, 179, 0, "viewer"),
            new FilesPage.Connection("Seedbox", Uri.parse("sftp://seedbox.example.net/media2"), true, 0, 0,
                                     "viewer")));
        page.setConnections(grouped, null);
        PageTabs tabs = findTabs(page);
        tabs.select(FilesPage.CONNECTIONS);
        settle(page);
        View open = byDescription(page, "Open, Seedbox");
        assertNotNull(open);
        open.performClick();
        settle(page);
        assertNull("no menu of folder names", org.robolectric.shadows.ShadowDialog.getLatestDialog());
        assertNotNull("Top Folders heading", byText(page, "Top Folders"));
        assertNotNull(byDescription(page, "media, Included"));
        assertNotNull(byDescription(page, "media2, Included"));
        assertNotNull(byText(page, "179 videos"));
        assertNotNull(byText(page, "Empty · nothing to play"));
        assertNotNull(byDescription(page, "Add a folder"));
        View exclude = byDescription(page, "Exclude, media2");
        assertNotNull("the focused row's Exclude", exclude);
        exclude.requestFocus();
        settle(page);
        PreviewPagesTest.capture(page, "p94-top-folders");
        exclude.performClick();
        settle(page);
        assertTrue(LibraryChanges.excluded(activity, Uri.parse("sftp://seedbox.example.net/media2")));
        assertNotNull("still listed, marked Excluded", byDescription(page, "media2, Excluded"));
        assertNotNull(byText(page, "Excluded · not looked in"));
        PreviewPagesTest.capture(page, "p94-folder-excluded");
        assertNotNull(byDescription(page, "Include, media2"));
        // Back leaves Top Folders for the connections list.
        assertTrue(page.back());
        settle(page);
        assertNull(byText(page, "Top Folders"));
    }

    @Test
    public void aTopFoldersSecondLine()
    {
        assertEquals("179 videos · looked in at 10:32", FilesPage.topFolderLine(179, false, "10:32"));
        assertEquals("Empty · nothing to play", FilesPage.topFolderLine(0, false, "10:32"));
        assertEquals("Excluded · not looked in", FilesPage.topFolderLine(5, true, null));
        assertEquals("1 video", FilesPage.topFolderLine(1, false, null));
    }

    private static void settle(View page)
    {
        for (int i = 0; i < 3; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            page.layout(0, 0, 1920, 1080);
        }
    }

    private static PageTabs findTabs(View view)
    {
        if (view instanceof PageTabs)
            return (PageTabs) view;
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                PageTabs found = findTabs(group.getChildAt(i));
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static View byDescription(View view, String start)
    {
        if (view.getContentDescription() != null && view.getContentDescription().toString().startsWith(start))
            return view;
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                View found = byDescription(group.getChildAt(i), start);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static View byText(View view, String start)
    {
        if (view instanceof android.widget.TextView && view.isShown()
            && ((android.widget.TextView) view).getText().toString().startsWith(start))
            return view;
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                View found = byText(group.getChildAt(i), start);
                if (found != null)
                    return found;
            }
        }
        return null;
    }
}
