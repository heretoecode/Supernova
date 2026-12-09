package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.files.FilesPage;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * P94, P98, P86 (REVIEW_0158_19, REVIEW_0158_18; BRIEF_0158_E §1.7). Every menu showed dark square corners outside
 * its rounded white outline (the panel's outward shadow filled the window's square corners); the focused row was a
 * white outline with white text; the Restore list opened in the top corner. Fails before (no clip; outline focus;
 * the list at the top); passes after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp")
public class MenusLookTest
{
    private static View panel(Dialog dialog)
    {
        ViewGroup content = dialog.getWindow().getDecorView().findViewById(android.R.id.content);
        return content.getChildAt(0);
    }

    private static View find(View view, String start)
    {
        if (view instanceof TextView && ((TextView) view).getText().toString().startsWith(start))
            return view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                View found = find(((ViewGroup) view).getChildAt(i), start);
                if (found != null)
                    return found;
            }
        return null;
    }

    @Test
    public void menusAreClippedToTheirRoundedOutlineAndFocusIsTheWhiteFill() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        Dialog menu = PreviewDialog.choose(activity, "Open", new String[] {"media", "downloads"}, 0, n -> { });
        assertTrue("no square corners: clipped to the outline", panel(menu).getClipToOutline());
        TextView label = (TextView) find(panel(menu), "media");
        View row = (View) label.getParent();
        row.requestFocus();
        assertTrue(row.isFocused());
        assertTrue("the white fill, not an outline", row.getBackground() instanceof StateListDrawable);
        assertEquals("black text on the white fill", SupernovaStyle.FOCUS_TEXT, label.getCurrentTextColor());
        View other = (View) find(panel(menu), "downloads").getParent();
        other.requestFocus();
        assertEquals("white again at rest", 0xFFFFFFFF, label.getCurrentTextColor());
        capture(menu, "p94-menu-rounded-white-focus");
    }

    @Test
    public void restoreFloatsLevelWithItsRowWithTwoLinesPerBackup() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        Dialog list = PreviewDialog.choose(activity, "Restore", new String[] {
            "Thu 4 Dec · 10:36\n0.158.19 · Everything · 124 KB", "Wed 3 Dec · 22:10\n0.158.18 · Settings only · 1.4 MB"},
            0, n -> { });
        assertNotNull("the second line under the date", find(panel(list), "0.158.19 · Everything · 124 KB"));
        assertNotNull(find(panel(list), "Thu 4 Dec · 10:36"));
        capture(list, "p98-restore-list");
        // Level with the row that opened it, kept on screen.
        assertEquals(300 - 12, PreviewDialog.levelWith(300, 200, 112, 1040, 12));
        assertEquals("kept above the foot", 1040 - 400, PreviewDialog.levelWith(900, 400, 112, 1040, 12));
        assertEquals("never under the top bar", 112, PreviewDialog.levelWith(40, 200, 112, 1040, 12));
    }

    @Test
    public void restoreHasABackupIconAndNoSpaceUnderTheNote() throws Exception
    {
        // P98 (REVIEW_0158_20, owner 6 Dec): the minus-in-a-circle read as "remove"; about 90 px spare under the note.
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        Dialog list = PreviewDialog.choose(activity, "Restore", new String[] {
            "Sun 6 Dec · 02:45\n0.158.20 · Everything · 124 KB", "Thu 4 Dec · 10:36\n0.158.19 · Settings only · 1.4 MB",
            "— ", PreviewDialog.NOTE + "Backups from another device: copy them into Supernova Backups on the "
                + "device's own storage and they appear here."},
            new String[] {"history", "history", null, null}, 0, n -> { });
        View row = (View) find(panel(list), "Sun 6 Dec").getParent().getParent();
        android.widget.ImageView icon = (android.widget.ImageView) ((ViewGroup) row).getChildAt(0);
        java.lang.reflect.Field kind = PreviewIcon.class.getDeclaredField("kind");
        kind.setAccessible(true);
        assertEquals("a backup's icon, not the minus", "history", kind.get(icon.getDrawable()));
        ViewGroup rows = (ViewGroup) row.getParent();
        View scroll = (View) rows.getParent();
        assertEquals("nothing spare under the note: the bottom padding is the top padding",
                     rows.getMeasuredHeight(), scroll.getLayoutParams().height);
        capture(list, "p98-restore-backup-icon-and-padding");
    }

    @Test
    public void foldersOfOneNameAreToldApart()
    {
        String[] labels = FilesPage.folderLabelsForTest(java.util.Arrays.asList(
            android.net.Uri.parse("sftp://viewer@box.example/home/viewer/media"),
            android.net.Uri.parse("sftp://viewer@box.example/media")));
        assertEquals("media · /home/viewer/media", labels[0]);
        assertEquals("media · /media", labels[1]);
    }

    /** The menu's render, under its name (the checklist looks for the name in a capture call). */
    private static void capture(android.app.Dialog dialog, String name) throws Exception
    {
        PreviewPagesTest.captureMenu(dialog, name);
    }
}
