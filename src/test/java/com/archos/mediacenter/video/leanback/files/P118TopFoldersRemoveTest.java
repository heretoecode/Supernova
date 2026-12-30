package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.os.Looper;
import android.view.View;

import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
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
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

/**
 * P118 (owner, 11 Dec; FILES.md): Top Folders' focused row is Open · Exclude · Remove. Remove is as on a folder in
 * the connection's form (P61): the row goes at once, with the notice and Undo. With one folder left, Open on the
 * connection browses that folder straight away; with several it opens Top Folders. Before P118 there was no Remove.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P118TopFoldersRemoveTest
{
    private static final Uri MEDIA = Uri.parse("sftp://seedbox.example.net/media");
    private static final Uri MEDIA2 = Uri.parse("sftp://seedbox.example.net/media2");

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
    public void theRemoveNoticeSaysWhatLeavesTheLibrary()
    {
        assertEquals("It was empty, so nothing leaves your library. Nothing is deleted on the server.",
                     FilesPage.removedFolderLine(0));
        assertEquals("1 title leaves your library. Nothing is deleted on the server.",
                     FilesPage.removedFolderLine(1));
        assertEquals("179 titles leave your library. Nothing is deleted on the server.",
                     FilesPage.removedFolderLine(179));
        assertEquals(2, FilesPage.foldersLeft(Arrays.asList(MEDIA, MEDIA2), Collections.emptySet()));
        assertEquals(1, FilesPage.foldersLeft(Arrays.asList(MEDIA, MEDIA2), new HashSet<>(Arrays.asList(MEDIA2))));
    }

    @Test
    public void severalFoldersOpenTopFoldersAndRemoveLeavesOneThatOpensStraightAway() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        List<FilesPage.Connection> grouped = FilesPageData.byServer(Arrays.asList(
            new FilesPage.Connection("Seedbox", MEDIA, true, 179, 0, "viewer"),
            new FilesPage.Connection("Seedbox", MEDIA2, true, 0, 0, "viewer")));
        page.setConnections(grouped, null);
        findTabs(page).select(FilesPage.CONNECTIONS);
        settle(page);
        byDescription(page, "Open, Seedbox").performClick();
        settle(page);
        assertNotNull("several folders: Top Folders", byText(page, "Top Folders"));
        assertNull("not browsing yet", ReflectionHelpers.getField(page, "browser"));
        View more = byDescription(page, "More, media2");
        assertNotNull("the focused row's More", more);
        more.requestFocus();
        settle(page);
        PreviewPagesTest.capture(page, "p118-top-folders-remove");
        MorePress.choose(more, "Remove");
        settle(page);
        assertNull("the row goes at once", byDescription(page, "media2, Included"));
        assertNotNull(byDescription(page, "media, Included"));
        Dialog notice = ShadowDialog.getLatestDialog();
        assertNotNull("the notice", notice);
        View said = notice.getWindow().getDecorView();
        assertEquals("media2 removed from Seedbox", words(said, "title") + words(said, "ending"));
        assertEquals("It was empty, so nothing leaves your library. Nothing is deleted on the server.",
                     words(said, "more"));
        assertNotNull("Undo", said.findViewWithTag("undo.notice.undo"));
        assertTrue("Understood has the remote", said.findViewWithTag("undo.notice.understood").isFocused());
        PreviewPagesTest.capture(page, "p118-top-folder-removed");
        notice.dismiss();
        assertTrue("Back returns to Connections", page.back());
        settle(page);
        assertNull(byText(page, "Top Folders"));
        byDescription(page, "Open, Seedbox").performClick();
        settle(page);
        assertNull("one folder left: no Top Folders page", byText(page, "Top Folders"));
        assertNotNull("browsing the last folder straight away", ReflectionHelpers.getField(page, "browser"));
        PreviewPagesTest.capture(page, "p118-one-folder-opens-straight-away");
    }

    private static String words(View notice, String part)
    {
        return ((android.widget.TextView) notice.findViewWithTag("undo.notice." + part)).getText().toString();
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
