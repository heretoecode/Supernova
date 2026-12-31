package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** The one folder picker where several can be ticked (RULES §7b; ONBOARDING.md, "what each row does"). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FoldersPickerTest
{
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private ActivityController<Activity> host;
    private File drive;
    private List<Uri> brought;

    @Before
    public void aDriveWithThreeFolders() throws Exception
    {
        host = Robolectric.buildActivity(Activity.class).setup();
        drive = temporary.newFolder("made-up-drive");
        for (String folder : new String[] {"Films/Harbour", "Films/Tides", "TV Shows", "Home Videos", ".hidden"})
        {
            assertTrue(new File(drive, folder).mkdirs());
        }
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    private Uri inDrive(String path)
    {
        return Uri.fromFile(new File(drive, path));
    }

    private void show(Uri... already) throws Exception
    {
        show("Use the whole drive", Arrays.asList(already));
    }

    private void show(String whole, Collection<Uri> already) throws Exception
    {
        FoldersPicker.show(host.get(), "Choose folders for your videos", "Media Drive", Uri.fromFile(drive), whole,
                           "usbdrive", already, now -> brought = now);
        until("— ");
    }

    /** Waits for the folder to be read and its list shown; {@code words} are those of its heading. */
    private void until(String words) throws Exception
    {
        long limit = System.currentTimeMillis() + 60_000;
        String heading = words.substring(2);
        while (System.currentTimeMillis() < limit)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            if (row("Media Drive" + heading) != null && row("Looking for folders…") == null)
            {
                return;
            }
            Thread.sleep(10);
        }
        throw new AssertionError("Never showed Media Drive" + heading + ": " + all());
    }

    private View root()
    {
        Dialog latest = ShadowDialog.getLatestDialog();
        return latest == null || !latest.isShowing() ? null : latest.getWindow().getDecorView();
    }

    private List<String> all()
    {
        List<String> words = new ArrayList<>();
        collect(root(), words);
        return words;
    }

    private static void collect(View view, List<String> words)
    {
        if (view instanceof TextView)
        {
            words.add(((TextView) view).getText().toString());
        }
        else if (view instanceof ViewGroup)
        {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                collect(((ViewGroup) view).getChildAt(i), words);
            }
        }
    }

    /** The words' own view, or the row it is in. */
    private View row(String words)
    {
        return found(root(), words);
    }

    private static View found(View view, String words)
    {
        if (view instanceof TextView && ((TextView) view).getText().toString().equals(words))
        {
            for (View at = view; at != null; at = at.getParent() instanceof View ? (View) at.getParent() : null)
            {
                if (at.isFocusable() && at.getTag() instanceof Integer)
                {
                    return at;
                }
            }
            return view;
        }
        if (view instanceof ViewGroup)
        {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                View one = found(((ViewGroup) view).getChildAt(i), words);
                if (one != null)
                {
                    return one;
                }
            }
        }
        return null;
    }

    private void press(String words)
    {
        View row = row(words);
        assertNotNull(words + " in " + all(), row);
        assertTrue(words, row.performClick());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private boolean ticked(String words)
    {
        View row = row(words);
        assertNotNull(words + " in " + all(), row);
        return row.findViewWithTag("preview-check:" + row.getTag()).getVisibility() == View.VISIBLE;
    }

    private void right(String words) throws Exception
    {
        View row = row(words);
        assertTrue(row.requestFocus());
        Dialog dialog = ShadowDialog.getLatestDialog();
        dialog.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        dialog.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT));
    }

    @Test
    public void theWholeDriveIsFirstAndFocusedAndIsAnAnswerInItself() throws Exception
    {
        show();
        assertTrue(row("Use the whole drive").isFocused());
        assertNull("Hidden folders are left out", row(".hidden   ›"));
        press("Use the whole drive");
        assertEquals(Collections.singletonList(Uri.fromFile(drive)), brought);
        assertNull("The list is closed", root());
    }

    @Test
    public void foldersAreTickedAndAddKeepsThem() throws Exception
    {
        show();
        press("Films   ›");
        press("TV Shows   ›");
        assertTrue(ticked("Films   ›"));
        assertFalse(ticked("Home Videos   ›"));
        press("TV Shows   ›");
        assertFalse("OK again unticks", ticked("TV Shows   ›"));
        press("TV Shows   ›");
        assertNull("Nothing is kept until Add", brought);
        press("Add 2 folders");
        assertEquals(Arrays.asList(inDrive("Films"), inDrive("TV Shows")), brought);
    }

    /** R321: the row was greyed out, as if the folder were a feature still to come. */
    @Test
    public void aFolderCalledComingSoonIsAFolderLikeAnyOther() throws Exception
    {
        assertTrue(new File(drive, "Coming soon").mkdirs());
        show();
        assertTrue(row("Coming soon   ›").isEnabled());
        press("Coming soon   ›");
        press("Add 1 folder");
        assertEquals(Collections.singletonList(inDrive("Coming soon")), brought);
    }

    @Test
    public void openedAgainWhatIsUsedIsTicked() throws Exception
    {
        show(inDrive("TV Shows"));
        assertTrue(ticked("TV Shows   ›"));
        assertNotNull(row("Add 1 folder"));
        press("TV Shows   ›");
        press("Use nothing from here");
        assertEquals(Collections.emptyList(), brought);
    }

    @Test
    public void rightLooksInsideAndUpComesBackToTheSameRow() throws Exception
    {
        show();
        right("Films   ›");
        until("—  › Films");
        press("Tides   ›");
        press("Up");
        until("— ");
        assertNotNull("Says some of it is used: " + all(), row("Films · 1 inside   ›"));
        assertTrue(row("Films · 1 inside   ›").isFocused());
        press("Add 1 folder");
        assertEquals(Collections.singletonList(inDrive("Films/Tides")), brought);
    }

    @Test
    public void insideAFolderUseThisFolderTicksItWhole() throws Exception
    {
        show();
        right("Films   ›");
        until("—  › Films");
        press("Use this folder");
        until("— ");
        assertTrue(ticked("Films   ›"));
        assertNull(brought);
    }

    @Test
    public void oneFolderLeftOutOfAWholeDriveKeepsTheOthers() throws Exception
    {
        show(Uri.fromFile(drive));
        assertTrue(ticked("Films   ›"));
        press("Home Videos   ›");
        assertFalse(ticked("Home Videos   ›"));
        press("Add 2 folders");
        assertEquals(Arrays.asList(inDrive("Films"), inDrive("TV Shows")), brought);
    }

    /** Check 14: everything beside Films quietly left the library too. */
    @Test
    public void oneFolderLeftOutFurtherInKeepsTheOthersOnEveryLevel() throws Exception
    {
        assertTrue(new File(drive, "Films/Tides/Extras").mkdirs());
        assertTrue(new File(drive, "Films/Tides/Main").mkdirs());
        show(Uri.fromFile(drive));
        right("Films   ›");
        until("—  › Films");
        right("Tides   ›");
        until("—  › Films › Tides");
        press("Extras   ›");
        press("Up");
        until("—  › Films");
        press("Up");
        until("— ");
        assertTrue(ticked("TV Shows   ›"));
        assertTrue(ticked("Home Videos   ›"));
        press("Add 4 folders");
        assertEquals(new HashSet<>(Arrays.asList(inDrive("Home Videos"), inDrive("TV Shows"), inDrive("Films/Harbour"),
                                                 inDrive("Films/Tides/Main"))), new HashSet<>(brought));
    }

    @Test
    public void aPlaceThatDoesNotAnswerSaysSo() throws Exception
    {
        assertNull(FoldersPicker.folders(inDrive("Not there")));
        FoldersPicker.show(host.get(), "Choose the folders to use on Seedbox", "Media Drive", inDrive("Gone"), null,
                           null, Collections.emptyList(), now -> brought = now);
        until("— ");
        assertNotNull(all().toString(), row("Media Drive can’t be opened just now."));
        press("Add");
        assertNull("Nothing chosen, nothing changed", brought);
    }
}
