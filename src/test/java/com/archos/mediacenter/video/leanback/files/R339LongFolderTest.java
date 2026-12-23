package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;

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
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;

/** R339: a folder of thousands makes only the rows around the remote, and nobody can tell. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class R339LongFolderTest
{
    private static final int FILES = 3000;
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private ActivityController<TopNavigationTest.Host> host;
    private FolderBrowser browser;

    @Before
    public void aScreen()
    {
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    private static String film(int number)
    {
        return String.format(Locale.UK, "Film %04d (2001).mkv", number);
    }

    private static String within(int number)
    {
        return String.format(Locale.UK, "Folder %04d", number);
    }

    private void open(File at, String wanted) throws Exception
    {
        browser = new FolderBrowser(host.get(), (file, inLibrary) -> {
        }, () -> {
        });
        host.get().setContentView(browser);
        browser.start(Uri.fromFile(at), "Drive");
        waitFor(wanted);
    }

    private View waitFor(String name) throws Exception
    {
        long until = System.currentTimeMillis() + 20_000;
        while (item(name) == null && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            settle();
        }
        settle();
        assertNotNull(name, item(name));
        return item(name);
    }

    private View item(String name)
    {
        return browser.findViewWithTag(FolderBrowser.itemTag(name));
    }

    private void settle()
    {
        for (int i = 0; i < 3; i++)
        {
            browser.measure(View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY));
            browser.layout(0, 0, WIDTH, HEIGHT);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40));
        }
    }

    /** What no view takes for itself Android looks at last: the next one that way has the remote. */
    private String press(int key)
    {
        if (!host.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key)))
        {
            View next = browser.findFocus().focusSearch(key == KeyEvent.KEYCODE_DPAD_UP ? View.FOCUS_UP
                                                                                       : View.FOCUS_DOWN);
            if (next != null)
            {
                next.requestFocus();
            }
        }
        host.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        settle();
        View focus = browser.findFocus();
        return focus == null ? "nothing" : String.valueOf(focus.getTag());
    }

    private static int views(View view)
    {
        int count = 1;
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            count += views(((ViewGroup) view).getChildAt(i));
        }
        return count;
    }

    private File films(int count) throws IOException
    {
        for (int number = 0; number < count; number++)
        {
            folder.newFile(film(number));
        }
        return folder.getRoot();
    }

    /** Where the focused item stands on the screen: whole, between the toolbar and the foot. */
    private void assertInSight(String step)
    {
        int[] at = new int[2];
        View focus = browser.findFocus();
        focus.getLocationOnScreen(at);
        assertTrue(step + ": " + focus.getTag() + " is at " + at[1],
                   at[1] > 60 && at[1] + focus.getHeight() <= HEIGHT + 20);
    }

    @Test
    public void onlyTheRowsAroundTheRemoteAreMade() throws Exception
    {
        open(films(FILES), film(0));
        long began = System.nanoTime();
        browser.start(Uri.fromFile(folder.getRoot()), "Drive");
        settle();
        System.out.println("SPEED a folder of " + FILES + " files seen before: " + (System.nanoTime() - began) / 1_000_000
                           + " ms, " + views(browser) + " views");
        assertTrue(views(browser) + " views for " + FILES + " files", views(browser) < 800);
        item(film(0)).requestFocus();
        settle();
        for (int number = 1; number < 90; number++)
        {
            assertEquals(FolderBrowser.itemTag(film(number)), press(KeyEvent.KEYCODE_DPAD_DOWN));
            assertInSight("Down");
        }
        assertTrue(views(browser) + " views after 90 presses", views(browser) < 2500);
        for (int number = 88; number > 60; number--)
        {
            assertEquals(FolderBrowser.itemTag(film(number)), press(KeyEvent.KEYCODE_DPAD_UP));
            assertInSight("Up");
        }
    }

    @Test
    public void theLastRowIsTheEnd() throws Exception
    {
        open(films(40), film(0));
        item(film(0)).requestFocus();
        settle();
        String last = "";
        for (int number = 1; number < 40; number++)
        {
            last = press(KeyEvent.KEYCODE_DPAD_DOWN);
        }
        assertEquals(FolderBrowser.itemTag(film(39)), last);
        assertEquals(FolderBrowser.itemTag(film(39)), press(KeyEvent.KEYCODE_DPAD_DOWN));
    }

    @Test
    public void backComesOutAtTheFolderItWentInto() throws Exception
    {
        for (int number = 0; number < FILES; number++)
        {
            folder.newFolder(within(number));
        }
        open(folder.getRoot(), within(0));
        item(within(0)).requestFocus();
        for (int number = 1; number <= 60; number++)
        {
            press(KeyEvent.KEYCODE_DPAD_DOWN);
        }
        View row = browser.findFocus();
        assertEquals(FolderBrowser.itemTag(within(60)), row.getTag());
        int[] before = new int[2];
        row.getLocationOnScreen(before);
        row.performClick();
        settle();
        assertTrue(browser.crumb(), browser.crumb().endsWith(within(60)));
        assertTrue(browser.up());
        waitFor(within(60));
        assertEquals(FolderBrowser.itemTag(within(60)), browser.findFocus().getTag());
        assertInSight("Back");
        for (int number = 59; number >= 0; number--)
        {
            assertEquals(FolderBrowser.itemTag(within(number)), press(KeyEvent.KEYCODE_DPAD_UP));
            assertInSight("Up again");
        }
        String above = press(KeyEvent.KEYCODE_DPAD_UP);
        assertTrue("the toolbar is above the first: " + above, !above.startsWith("files.item:"));
    }

    /** The folder rules' own page, on its way to a user's folder. */
    @Test
    public void theFolderPickersPageToo() throws Exception
    {
        for (int number = 0; number < 1000; number++)
        {
            folder.newFolder(within(number));
        }
        PreferenceManager.getDefaultSharedPreferences(host.get()).edit()
            .putStringSet(BrowserSelection.ROOTS, Set.of(Uri.fromFile(folder.getRoot()).toString())).apply();
        RuleFolderPage.show(host.get(), "Choose a folder for Alex", place -> {
        }, () -> {
        });
        View page = ShadowDialog.getLatestDialog().getWindow().getDecorView();
        long until = System.currentTimeMillis() + 20_000;
        while (page.findViewWithTag("files.row.first") == null && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40));
        }
        assertTrue(views(page) + " views for 1,000 folders", views(page) < 900);
        assertNull("New folder comes after the last of them", page.findViewWithTag("folder.page.new"));
        for (int number = 1; number < 50; number++)
        {
            ShadowDialog.getLatestDialog().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,
                                                                         KeyEvent.KEYCODE_DPAD_DOWN));
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40));
            String said = String.valueOf(page.findFocus().getContentDescription());
            assertEquals("Use this folder, " + within(number), said);
        }
        ShadowDialog.getLatestDialog().dismiss();
    }

    @Test
    public void cardsToo() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(host.get()).edit()
            .putBoolean("files_browse_grid", true).apply();
        open(films(FILES), film(0));
        assertTrue(views(browser) + " views for " + FILES + " cards", views(browser) < 1500);
        item(film(1)).requestFocus();
        settle();
        for (int line = 1; line < 40; line++)
        {
            assertEquals(FolderBrowser.itemTag(film(1 + 4 * line)), press(KeyEvent.KEYCODE_DPAD_DOWN));
        }
    }
}
