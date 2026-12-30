package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.health.InventoryFixture;
import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * R344: a page of Files that is drawn again keeps the remote on its row and its button; when the row has gone, the one
 * that took its place has it. It used to go back to the first row ("Accept all best guesses") each time.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
public class R344NextRowTest
{
    private Activity activity;
    private FilesPage page;
    private PageTabs tabs;

    @Before
    public void aPageUnderATopBar()
    {
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        LinearLayout screen = new LinearLayout(activity);
        screen.setOrientation(LinearLayout.VERTICAL);
        Button topBar = new Button(activity);
        topBar.setFocusableInTouchMode(true);
        page = new FilesPage(activity);
        screen.addView(topBar, new LinearLayout.LayoutParams(-1, 40));
        screen.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));
        activity.setContentView(screen);
        tabs = ReflectionHelpers.getField(page, "tabs");
    }

    @After
    public void noInventory()
    {
        InventoryFixture.clear();
    }

    private void care(int unmatched, String open)
    {
        List<Base> media = new ArrayList<>();
        for (int n = 1; n <= unmatched; n++)
        {
            // Many a folder has an "01": the name alone doesn't say which one the remote was on.
            media.add(new Video(100 + n, "/storage/Series " + n + "/" + name(n) + ".mkv", name(n), null, 6720000, 0, 0,
                                0, false, false, false, false, 0, 1000));
        }
        page.setMedia(media);
        page.update(LibraryCareCounts.count(media, false, video -> false), 1808, System.currentTimeMillis(), false);
        tabs.select(FilesPage.LIBRARY_CARE);
        if (open != null)
        {
            ReflectionHelpers.callInstanceMethod(page, "openCare",
                                                 ReflectionHelpers.ClassParameter.from(String.class, open));
        }
        settle();
    }

    private static String name(int n)
    {
        return n % 3 == 0 ? "01" : "clip " + n;
    }

    /** What the remote is on, as it is said aloud. */
    private String remote()
    {
        View focus = page.findFocus();
        return focus == null ? "nothing in Files" : String.valueOf(focus.getContentDescription());
    }

    /** Which row of the page the remote is in, counted from the first. */
    private int row()
    {
        int at = 0;
        for (View row : rows())
        {
            if (FilesPage.isInside(row, page.findFocus()))
            {
                return at;
            }
            at++;
        }
        return -1;
    }

    private List<View> rows()
    {
        List<View> rows = new ArrayList<>();
        ScrollView scroll = find(page, ScrollView.class);
        collect(scroll, rows);
        return rows;
    }

    private static void collect(View view, List<View> rows)
    {
        Object tag = view.getTag();
        if (view.isFocusable() && tag instanceof String && ((String) tag).startsWith("files.row"))
        {
            rows.add(view);
            return;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            collect(((ViewGroup) view).getChildAt(i), rows);
        }
    }

    private static <T extends View> T find(View view, Class<T> kind)
    {
        if (kind.isInstance(view))
        {
            return kind.cast(view);
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            T found = find(((ViewGroup) view).getChildAt(i), kind);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private void press(int row, String button)
    {
        View it = rows().get(row);
        assertTrue(it.requestFocus());
        settle();
        if (button != null)
        {
            it = described(it, button);
            assertNotNull(button, it);
            assertTrue(it.requestFocus());
            settle();
        }
        it.performClick();
        settle();
    }

    private static View described(View view, String words)
    {
        if (String.valueOf(view.getContentDescription()).startsWith(words))
        {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View found = described(((ViewGroup) view).getChildAt(i), words);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private static void settle()
    {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void theNextTitleHasItOnceOneIsRight()
    {
        care(9, "unmatched");
        // Row 0 is "Accept all best guesses": the sixth title is one of three called "01".
        press(6, "It's right");
        assertEquals("the seventh title: " + remote(), 6, row());
        assertEquals("Fix match, clip 7", remote());
        press(8, "It's right");
        assertEquals("after the last, the one before it: " + remote(), 7, row());
        assertEquals("Fix match, clip 8", remote());
    }

    @Test
    public void aRowThatStaysKeepsItsButton()
    {
        Map<Long, String> paths = new HashMap<>();
        for (long id = 1; id <= 4; id++)
        {
            paths.put(id, "sftp://box.example/media/TV/Made.Up.Show/S01E0" + id + ".mkv");
        }
        Map<String, Object> markers = new HashMap<>();
        android.content.SharedPreferences.Editor health =
            activity.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0).edit();
        paths.forEach((id, path) -> {
            markers.put("media:" + id, SupernovaLibraryPolicy.canonical(Uri.parse(path)));
            health.putString("media:" + id, SupernovaLibraryPolicy.canonical(Uri.parse(path)));
        });
        health.commit();
        InventoryFixture.publish(paths, markers);
        care(0, "missing");
        press(2, "Remove");
        assertEquals("the third file: " + remote(), 2, row());
        assertTrue(remote(), remote().startsWith("Remove, "));
    }

    @Test
    public void checkMatchesKeepsItWhileItRuns()
    {
        care(3, null);
        int check = rows().indexOf(described(page, "Check matches"));
        press(check, null);
        assertEquals(remote(), check, row());
        assertTrue(remote(), remote().startsWith("Check matches"));
    }

    @Test
    public void aConnectionTurnedOffKeepsIt()
    {
        List<FilesPage.Connection> connections = new ArrayList<>();
        for (String name : List.of("Attic NAS", "Garage NAS", "Put.io"))
        {
            Uri root = Uri.parse("sftp://" + name.replaceAll("[^A-Za-z]", "").toLowerCase() + ".example/Films");
            connections.add(new FilesPage.Connection(name, root, true, 12, 0, "", Collections.singletonList(root)));
        }
        page.setConnections(connections, null);
        tabs.select(FilesPage.CONNECTIONS);
        settle();
        press(1, "More");
        MorePress.chooseOpen(page, "Turn off");
        settle();
        assertEquals(remote(), 1, row());
        assertEquals("More, Garage NAS", remote());
    }

    /** Fix match is a page over this one: the library has changed by the time it closes. */
    @Test
    public void backFromFixMatchTheNextTitleHasIt()
    {
        care(9, "unmatched");
        View title = rows().get(5);
        title.requestFocus();
        settle();
        page.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        page.findFocus().clearFocus();
        assertFalse("somewhere else", page.hasFocus());
        List<Base> now = new ArrayList<>(ReflectionHelpers.<List<Base>>getField(page, "media"));
        now.remove(4);
        page.setMedia(now);
        page.update(LibraryCareCounts.count(now, false, video -> false), 1808, System.currentTimeMillis(), false);
        settle();
        page.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        page.requestFocus();
        settle();
        assertEquals(remote(), 5, row());
        assertEquals("Fix match, 01", remote());
    }

    @Test
    public void backWithNothingChangedItHasItsButton()
    {
        care(9, "unmatched");
        rows().get(5).requestFocus();
        settle();
        described(rows().get(5), "It's right").requestFocus();
        settle();
        page.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        page.findFocus().clearFocus();
        settle();
        page.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        page.requestFocus();
        settle();
        assertEquals(remote(), 5, row());
        assertEquals("It's right, clip 5", remote());
    }

    /** R345: a drive that has gone can mean thousands: only the rows around the remote are made. */
    @Test
    public void aListOfThousandsStaysQuick()
    {
        care(3000, "unmatched");
        assertTrue(rows().size() + " rows at first", rows().size() < 60);
        for (int n = 1; n < 100; n++)
        {
            down();
            assertEquals("Fix match, " + name(n), remote());
        }
        described(rows().get(row()), "It's right").requestFocus();
        page.findFocus().performClick();
        settle();
        assertEquals("the next one", "Fix match, " + name(100), remote());
        assertTrue(rows().size() + " rows around it", rows().size() < 60);
        assertInSight();
    }

    private void down()
    {
        page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
        page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN));
        settle();
    }

    private void assertInSight()
    {
        int[] at = new int[2];
        View row = rows().get(row());
        row.getLocationOnScreen(at);
        assertTrue("at " + at[1], at[1] > 60 && at[1] + row.getHeight() <= 540);
    }

    /** What was at a place on the screen stays there: only the rows under it move up. */
    @Test
    public void thePageStandsStill()
    {
        care(40, "unmatched");
        for (int n = 0; n < 20; n++)
        {
            down();
        }
        assertEquals(20, row());
        assertTrue("scrolled down", find(page, ScrollView.class).getScrollY() > 0);
        int[] was = new int[2];
        rows().get(20).getLocationOnScreen(was);
        described(rows().get(20), "It's right").requestFocus();
        page.findFocus().performClick();
        settle();
        assertEquals(20, row());
        int[] is = new int[2];
        rows().get(20).getLocationOnScreen(is);
        assertEquals("the next title stands where the last one stood", was[1], is[1]);
    }
}
