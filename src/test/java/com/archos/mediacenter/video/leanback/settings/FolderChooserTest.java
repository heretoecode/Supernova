package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.graphics.Paint;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewPagesTest;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** #332 (owner, 27 Dec): Files › Transfers › Where copies go, and every other place where one folder is chosen. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FolderChooserTest
{
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private ActivityController<Activity> host;
    private File drive;
    private File chosen;

    @Before
    public void aDriveWithItsOwnFoldersToo() throws Exception
    {
        host = Robolectric.buildActivity(Activity.class).setup();
        drive = temporary.newFolder("made-up-drive");
        for (String folder : new String[] {
                 "NVIDIA_SHIELD/Movies", "NVIDIA_SHIELD/TV Shows/Harbour Lights", "NVIDIA_SHIELD/Home Videos",
                 "NVIDIA_SHIELD/Android/data", "NVIDIA_SHIELD/LOST.DIR", "NVIDIA_SHIELD/System Volume Information",
                 "NVIDIA_SHIELD/$RECYCLE.BIN", "NVIDIA_SHIELD/.trash"})
        {
            assertTrue(new File(drive, folder).mkdirs());
        }
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    private void show()
    {
        FolderChooser.show(host.get(), "Choose a folder for Movies", new File(drive, "NVIDIA_SHIELD/Movies"),
                           Map.of(drive.getPath(), "Backup drive"), folder -> chosen = folder);
    }

    private static void back()
    {
        ShadowDialog.getLatestDialog().cancel();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static View root()
    {
        Dialog latest = ShadowDialog.getLatestDialog();
        return latest == null || !latest.isShowing() ? null : latest.getWindow().getDecorView();
    }

    private static void words(View view, List<String> found)
    {
        if (view instanceof TextView)
        {
            found.add(((TextView) view).getText().toString());
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            words(((ViewGroup) view).getChildAt(i), found);
        }
    }

    private static List<String> says()
    {
        List<String> found = new ArrayList<>();
        words(root(), found);
        return found;
    }

    private static View row(String words)
    {
        ArrayList<View> found = new ArrayList<>();
        root().findViewsWithText(found, words, View.FIND_VIEWS_WITH_TEXT);
        found.removeIf(view -> !((TextView) view).getText().toString().startsWith(words));
        assertFalse(words + " in " + says(), found.isEmpty());
        View row = found.get(0);
        while (!row.isClickable())
        {
            row = (View) row.getParent();
        }
        return row;
    }

    @Test
    public void onlyFoldersForVideosWithTheirOwnIconsAndAWholeHeading() throws Exception
    {
        show();
        assertEquals(List.of("Backup Drive › NVIDIA_SHIELD", "Use this folder", "Up", "Home Videos   ›",
                             "Movies · Current   ›", "TV Shows   ›", "New folder"), says());
        TextView heading = (TextView) ((ViewGroup) root().findViewWithTag(0)).getChildAt(1);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue("all of the heading fits: " + heading.getWidth(), heading.getLayout().getLineWidth(0) <= heading.getWidth());
        assertEquals(0, heading.getLayout().getEllipsisCount(0));
        assertEquals("film", FolderChooser.icon("Movies"));
        assertEquals("tv", FolderChooser.icon("TV Shows"));
        assertEquals("folder", FolderChooser.icon("Home Videos"));
        PreviewPagesTest.captureMenu(ShadowDialog.getLatestDialog(), "folder-picker-for-copies");
    }

    @Test
    public void aPressOpensAFolderAndUseThisFolderTakesTheOneYouAreIn()
    {
        show();
        row("TV Shows").performClick();
        assertEquals("Backup Drive › NVIDIA_SHIELD › TV Shows", says().get(0));
        assertTrue(says().contains("Harbour Lights   ›"));
        assertEquals("Use this folder", ((TextView) root().findFocus().findViewWithTag("preview-label:1")).getText());
        row("Use this folder").performClick();
        assertEquals(new File(drive, "NVIDIA_SHIELD/TV Shows"), chosen);
        assertNull(root());
    }

    @Test
    public void backLeavesAFolderAndThenThePicker()
    {
        show();
        row("TV Shows").performClick();
        row("Harbour Lights").performClick();
        back();
        assertTrue("on the folder just left", root().findFocus() == row("Harbour Lights"));
        back();
        assertTrue(root().findFocus() == row("TV Shows"));
        back();
        assertNull(root());
        assertNull(chosen);
    }

    @Test
    public void upFromTheTopOfADriveLeadsToTheDrives()
    {
        show();
        row("Up").performClick();
        row("Up").performClick();
        assertEquals(List.of("This device   ›", "Backup drive · Current   ›"), says());
        assertNotNull(row("Backup drive"));
    }

    @Test
    public void aLongPathLosesItsBeginning()
    {
        show();
        File deep = new File(drive, "NVIDIA_SHIELD/A folder with quite a long name/Another folder with a long name/Last");
        assertTrue(deep.mkdirs());
        row("Up").performClick();
        ShadowDialog.getLatestDialog().dismiss();
        FolderChooser.show(host.get(), "Choose a folder for Movies", new File(deep, "Movies"),
                           Map.of(drive.getPath(), "Backup drive"), folder -> chosen = folder);
        String heading = says().get(0);
        assertTrue(heading, heading.startsWith("… › ") && heading.endsWith(" › Last"));
        TextView words = (TextView) ((ViewGroup) root().findViewWithTag(0)).getChildAt(1);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        Paint paint = words.getPaint();
        assertTrue(words.getWidth() + " px", paint.measureText(heading) <= words.getWidth());
    }
}
