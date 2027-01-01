package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.TransferRules;
import com.archos.mediacenter.video.transfers.TransferScenes;
import com.archos.mediacenter.video.transfers.TransferSettings;
import com.archos.mediacenter.video.transfers.Transfers;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Files › Transfers (TRANSFERS.md, `transfers-v6/tv/03`–`05`): what each row says, offers and does. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TransfersTabTest
{
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private Transfers queue;
    private FilesPage page;
    private Activity activity;

    @Before public void open() throws Exception
    {
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit().clear().commit();
        queue = TransferScenes.frame(RuntimeEnvironment.getApplication(), folder.getRoot(),
                                     System.currentTimeMillis());
    }

    @After public void close()
    {
        TransferScenes.none();
    }

    private void show()
    {
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        page = new FilesPage(activity);
        activity.setContentView(page);
        tabs(page).select(FilesPage.TRANSFERS);
        settle(1080);
    }

    private void settle(int height)
    {
        for (int i = 0; i < 4; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            page.layout(0, 0, 1920, height);
        }
    }

    private static PageTabs tabs(View view)
    {
        return find(view, PageTabs.class);
    }

    private TransfersTab tab()
    {
        return find(page, TransfersTab.class);
    }

    private static <T> T find(View view, Class<T> kind)
    {
        if (kind.isInstance(view))
        {
            return kind.cast(view);
        }
        if (view instanceof ViewGroup)
        {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                T found = find(((ViewGroup) view).getChildAt(i), kind);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }

    private static List<String> words(View view)
    {
        List<String> words = new ArrayList<>();
        gather(view, words);
        return words;
    }

    private static void gather(View view, List<String> words)
    {
        if (view.getVisibility() != View.VISIBLE)
        {
            return;
        }
        if (view instanceof TextView && ((TextView) view).length() > 0)
        {
            words.add(((TextView) view).getText().toString());
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            gather(((ViewGroup) view).getChildAt(i), words);
        }
    }

    private void press(String row, int... keys)
    {
        TransferRow at = tab().rowOf(row);
        for (int key : keys)
        {
            at.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
            at.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static View notice()
    {
        Dialog notice = ShadowDialog.getLatestDialog();
        assertNotNull("a notice", notice);
        return notice.getWindow().getDecorView().findViewWithTag("undo.notice");
    }

    @Test public void theTabStandsBetweenLibraryCareAndYourLibraryWithItsCount() throws Exception
    {
        show();
        assertEquals(Arrays.asList("This Device", "Connections", "Library Care", "Transfers", "Your Library"),
                     Arrays.asList(FilesPage.TABS));
        assertEquals("the page has its sections in the drawn order",
                     Arrays.asList("dune", "five", "conclave", "six", "series 77", "salt", "tidelands", "keep", "watch",
                                   "hours", "once", "clear", "movies", "shows", "remove"), tab().keys());
        tab().rowOf("five").requestFocus();
        settle(2950);
        PreviewPagesTest.capture(page, "transfers-03-tab");
        assertTrue(words(tabs(page)).toString(), words(tabs(page)).contains("1"));
        List<String> five = words(tab().rowOf("five"));
        assertEquals("Marshals · S1 E5", five.get(0));
        assertEquals("Put.io · 1.4 of 2.1 GB · 67% · slowed while you watch", five.get(1));
        assertEquals("OK does the first; the rest are to its right",
                     Arrays.asList("Boost this", "Pause", "More"), five.subList(2, five.size()));
    }

    /** #399: after Android had ended the app the remote was on the first row, and the copies come a moment later. */
    @Test public void itComesBackOnTheRowItWasLeftOn() throws Exception
    {
        show();
        tab().rowOf("tidelands").requestFocus();
        settle(1080);
        int left = page.openRow();
        assertEquals("tidelands", tab().keys().get(left));

        TransferScenes.none();
        queue = TransferScenes.empty(RuntimeEnvironment.getApplication(), folder.newFolder());
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        page = new FilesPage(activity);
        activity.setContentView(page);
        page.reopen(FilesPage.TRANSFERS, left);
        page.requestFocus();
        settle(1080);
        Transfers read = TransferScenes.frame(RuntimeEnvironment.getApplication(), folder.newFolder(),
                                              System.currentTimeMillis());
        List<Transfer> copies = ReflectionHelpers.getField(queue, "queue");
        copies.addAll(ReflectionHelpers.<List<Transfer>>getField(read, "queue"));
        List<Object> followed = ReflectionHelpers.getField(queue, "followed");
        followed.addAll(ReflectionHelpers.<List<Object>>getField(read, "followed"));
        TransferScenes.tell(queue);
        settle(1080);
        assertTrue("on the same copy again", tab().rowOf("tidelands").hasFocus());

        page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
        tab().rowOf("movies").requestFocus();
        TransferScenes.remove(queue, "salt");
        TransferScenes.tell(queue);
        settle(1080);
        assertTrue("and free to go from there", tab().rowOf("movies").hasFocus());
    }

    @Test public void aCopyThatNeedsAnOkShortensItsWordsForItsButtons() throws Exception
    {
        show();
        TransferRow dune = tab().rowOf("dune");
        assertEquals(Arrays.asList("Dune: Part Two · 62 GB",
                                   "Paused: would leave 31 GB, under your 10%", "Needs your OK"),
                     words(dune));
        dune.requestFocus();
        settle(1080);
        assertEquals(Arrays.asList("Dune: Part Two · 62 GB", "Paused: would leave 31 GB free", "Needs your OK",
                                   "Copy anyway", "Another folder", "More"), words(dune));
        PreviewPagesTest.capture(page, "transfers-04-needs-your-ok");
        press("dune", KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("allowed, and waiting for its turn", Transfer.State.WAITING,
                     TransferScenes.held(queue, "dune").state);
        assertTrue(TransferScenes.held(queue, "dune").allowed);
    }

    /** R319: a folder of thousands of files drew a row for each, and the settings below were as far away. */
    @Test public void aBigFolderShowsItsNextFewAndHowManyMore()
    {
        for (int file = 0; file < 300; file++)
        {
            TransferScenes.put(queue, "file" + file, "Lantern Street · S1 E" + file, "Seedbox", true, 1);
        }
        show();
        List<String> keys = tab().keys();
        assertTrue(keys.contains("file0") && keys.contains("file37"));
        assertFalse("the two that were waiting and 38 of these", keys.contains("file38"));
        assertTrue(words(tab()).toString(), words(tab()).contains("and 262 more, as these are done"));
        tab().rowOf("file1").requestFocus();
        TransferScenes.held(queue, "conclave").state = Transfer.State.COPYING;
        TransferScenes.tell(queue);
        settle(1080);
        assertTrue("the next one comes up", tab().keys().contains("file38"));
        assertTrue(words(tab()).contains("and 261 more, as these are done"));
        assertTrue(tab().rowOf("file1").isFocused());
    }

    /** #327: focused or not, the pill stands in the column This Device's pills have (856 px). */
    @Test public void thePillStaysInItsColumn()
    {
        show();
        TransferRow dune = tab().rowOf("dune");
        assertEquals(856, pillAt(dune), 4);
        dune.requestFocus();
        settle(1080);
        assertEquals(856, pillAt(dune), 4);
        View last = dune.findViewWithTag(FileRows.MORE);
        assertTrue("its buttons fit beside it", at(last) + last.getWidth() <= at(dune) + dune.getWidth());
        assertTrue(at(last) > pillAt(dune) && last.getWidth() > 100);
    }

    private static int pillAt(View row)
    {
        return at(row.findViewWithTag("transfer.pill"));
    }

    private static int at(View view)
    {
        int[] place = new int[2];
        view.getLocationInWindow(place);
        return place[0];
    }

    /** #327. */
    @Test public void finishedCopiesAreListedByTheTimeTheyFinished()
    {
        long now = System.currentTimeMillis();
        TransferScenes.put(queue, "later", "The Late One", "Seedbox", false, 10).state = Transfer.State.FINISHED;
        TransferScenes.held(queue, "later").finished = now - 1000;
        TransferScenes.put(queue, "earlier", "The Early One", "Seedbox", false, 10).state = Transfer.State.FINISHED;
        TransferScenes.held(queue, "earlier").finished = now - 60_000;
        show();
        List<String> keys = tab().keys();
        assertTrue(keys.toString(), keys.indexOf("later") < keys.indexOf("earlier"));
    }

    @Test public void focusStaysWithTheRowWhenItMovesToAnotherSection()
    {
        show();
        TransferRow dune = tab().rowOf("dune");
        dune.requestFocus();
        press("dune", KeyEvent.KEYCODE_DPAD_CENTER);
        settle(1080);
        TransferRow moved = tab().rowOf("dune");
        assertTrue("it went to Waiting and took the focus along", moved.isFocused());
        assertFalse(words(page).contains("Needs your OK"));
    }

    @Test public void aFinishedCopyLeavesItsFocusBehindOnlyWhenItIsGone()
    {
        show();
        tab().rowOf("conclave").requestFocus();
        press("conclave", KeyEvent.KEYCODE_DPAD_CENTER);
        settle(1080);
        assertNull("Cancel took it off the list", tab().rowOf("conclave"));
        assertTrue("the row now in its place has the focus", tab().rowOf("six").isFocused());
        assertEquals("Conclave won't be copied", String.join("", words(notice()).subList(0, 2)));
        notice().findViewWithTag("undo.notice.undo").performClick();
        settle(1080);
        assertNotNull("Undo brings it back", tab().rowOf("conclave"));
    }

    @Test public void theWordsChangeWhereTheyStandWhileACopyGoesOn()
    {
        show();
        TransferRow five = tab().rowOf("five");
        five.requestFocus();
        press("five", KeyEvent.KEYCODE_DPAD_RIGHT);
        TransferScenes.held(queue, "five").done = 1_700_000_000L;
        TransferScenes.held(queue, "five").slowed = false;
        TransferScenes.tell(queue);
        settle(1080);
        assertSame("the same row", five, tab().rowOf("five"));
        assertTrue(five.isFocused());
        assertEquals("Put.io · 1.7 of 2.1 GB · 80%", words(five).get(1));
        press("five", KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals("the button chosen before is still the one OK presses", Transfer.State.PAUSED,
                     TransferScenes.held(queue, "five").state);
    }

    /** Check 14: another copy moving on drew the list anew, and OK then did the row's first button. */
    @Test public void theChosenButtonStaysWhenAnotherCopyMovesOn()
    {
        show();
        TransferRow five = tab().rowOf("five");
        five.requestFocus();
        press("five", KeyEvent.KEYCODE_DPAD_RIGHT);
        TransferScenes.held(queue, "conclave").state = Transfer.State.COPYING;
        TransferScenes.tell(queue);
        settle(1080);
        assertNotSame("the list was drawn anew", five, tab().rowOf("five"));
        assertTrue(tab().rowOf("five").isFocused());
        press("five", KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(Transfer.State.PAUSED, TransferScenes.held(queue, "five").state);
    }

    @Test public void boostGoesOnAndOff() throws Exception
    {
        show();
        TransferScenes.held(queue, "five").slowed = false;
        tab().rowOf("five").requestFocus();
        press("five", KeyEvent.KEYCODE_DPAD_CENTER);
        settle(1080);
        List<String> five = words(tab().rowOf("five"));
        assertEquals("Put.io · 1.4 of 2.1 GB · 67% · boosted until done", five.get(1));
        assertEquals(Arrays.asList("Stop boost", "Pause", "More"), five.subList(2, five.size()));
        PreviewPagesTest.capture(page, "transfers-05-boosted");
        press("five", KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(TransferScenes.held(queue, "five").boosted);
    }

    @Test public void theSettingsStepWhereTheyStand()
    {
        show();
        TransferSettings settings = queue.settings();
        tab().rowOf("keep").requestFocus();
        press("keep", KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("the next one up", 15, settings.keepFree());
        tab().rowOf("watch").requestFocus();
        press("watch", KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(TransferRules.PAUSE, settings.whileWatching());
        tab().rowOf("remove").requestFocus();
        press("remove", KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue(settings.removesSource());
        assertTrue(words(tab().rowOf("movies")).toString(),
                   words(tab().rowOf("movies")).contains("This device › Movies"));
        tab().rowOf("movies").requestFocus();
        press("movies", KeyEvent.KEYCODE_DPAD_CENTER);
        assertNotNull(ShadowDialog.getLatestDialog());
    }

    private static View question(String tag)
    {
        Dialog asked = ShadowDialog.getLatestDialog();
        return asked == null || !asked.isShowing() ? null : asked.getWindow().getDecorView().findViewWithTag(tag);
    }

    private static void picture(View question, String name) throws Exception
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        View box = question.getRootView();
        box.forceLayout();
        box.measure(View.MeasureSpec.makeMeasureSpec(980, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST));
        box.layout(0, 0, box.getMeasuredWidth(), box.getMeasuredHeight());
        PreviewPagesTest.capture(box, name);
    }

    /** #272: asked once, only while films are on their way there; Yes takes them along. */
    @Test public void anotherFolderAsksWhetherTheCopiesUnderWayFollow() throws Exception
    {
        show();
        java.io.File shows = queue.settings().folder(true);
        java.io.File movies = queue.settings().folder(false);
        TransferScenes.held(queue, "conclave").root = movies.getPath();
        TransferScenes.held(queue, "dune").root = movies.getPath();
        tab().chose(false, new java.io.File(movies.getParentFile(), "Films"));
        View asked = question("transfers.send.on");
        assertNotNull(asked);
        assertEquals("Send the 2 copies in progress to the new folder too?", words(asked).get(0));
        picture(asked, "transfers-08-send-on");
        View yes = asked.findViewWithTag("send.on.yes");
        assertTrue(yes.isFocused());
        yes.performClick();
        settle(1080);
        assertEquals(movies.getParent() + "/Films", TransferScenes.held(queue, "conclave").root);
        assertEquals("a finished one stays", "/storage/emulated/0/Movies", TransferScenes.held(queue, "salt").root);
        for (String id : List.of("five", "six"))
        {
            TransferScenes.held(queue, id).root = shows.getPath();
            TransferScenes.held(queue, id).state = Transfer.State.FINISHED;
        }
        tab().chose(true, new java.io.File(movies.getParentFile(), "Series"));
        assertNull("nothing under way there: nothing to ask", question("transfers.send.on"));
    }

    /** #273: how many, from which connection; the answer that removes nothing has the focus. */
    @Test public void removingTheNetworkCopyAsksAboutTheCopiesDone() throws Exception
    {
        Transfer salt = TransferScenes.held(queue, "salt");
        java.io.File here = folder.newFile("salt.mkv");
        java.nio.file.Files.write(here.toPath(), new byte[1000]);
        salt.file = here.getPath();
        salt.size = 1000;
        TransferScenes.onItsConnection(queue, salt);
        show();
        tab().rowOf("remove").requestFocus();
        press("remove", KeyEvent.KEYCODE_DPAD_CENTER);
        for (int wait = 0; wait < 500 && question("transfers.also.remove") == null; wait++)
        {
            Thread.sleep(10);
            settle(1080);
        }
        View asked = question("transfers.also.remove");
        assertNotNull(asked);
        assertEquals("Also remove the network copy of the video already copied and checked?", words(asked).get(0));
        assertEquals("1 from Seedbox.", words(asked).get(1));
        picture(asked, "transfers-09-also-remove");
        View no = asked.findViewWithTag("also.remove.no");
        assertTrue(no.isFocused());
        no.performClick();
        assertEquals(Transfer.State.FINISHED, salt.state);
        press("remove", KeyEvent.KEYCODE_DPAD_CENTER);
        press("remove", KeyEvent.KEYCODE_DPAD_CENTER);
        for (int wait = 0; wait < 500 && question("transfers.also.remove") == null; wait++)
        {
            Thread.sleep(10);
            settle(1080);
        }
        question("transfers.also.remove").findViewWithTag("also.remove.yes").performClick();
        assertTrue("its network copy goes next", salt.clearing());
    }

    /** #314 (0.162.1): kept while the library hadn't the copy yet; now it has, one row offers to clear them away. */
    @Test public void networkCopiesThatMayGoNowAreOfferedOnce() throws Exception
    {
        Transfer salt = TransferScenes.held(queue, "salt");
        java.io.File here = folder.newFile("salt.mkv");
        java.nio.file.Files.write(here.toPath(), new byte[1000]);
        salt.file = here.getPath();
        salt.size = 1000;
        TransferScenes.onItsConnection(queue, salt);
        queue.settings().removesSource(true);
        show();
        for (int wait = 0; wait < 500 && tab().rowOf("still.there") == null; wait++)
        {
            Thread.sleep(10);
            settle(1080);
        }
        assertEquals("1 network copy is still there", words(tab().rowOf("still.there")).get(0));
        tab().rowOf("still.there").requestFocus();
        settle(1080);
        List<String> row = words(tab().rowOf("still.there"));
        assertEquals(Arrays.asList("Remove it", "Keep it"), row.subList(row.size() - 2, row.size()));
        PreviewPagesTest.capture(page, "transfers-10-still-there");
        press("still.there", KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER);
        settle(1080);
        assertNull("answered", tab().rowOf("still.there"));
        assertTrue("and not asked again", queue.stillOnTheNetwork().isEmpty());
        assertEquals("nothing is removed", Transfer.State.FINISHED, salt.state);
    }

    /** #280. */
    @Test public void aFinishedCopyCanBeTakenOffTheList()
    {
        show();
        tab().rowOf("salt").requestFocus();
        List<String> salt = words(tab().rowOf("salt"));
        assertEquals(Arrays.asList("Play", "Details", "More"), salt.subList(salt.size() - 3, salt.size()));
        press("salt", KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER);
        MorePress.chooseOpen(page, "Remove from list");
        settle(1080);
        assertNull(tab().rowOf("salt"));
        assertTrue(words(notice()).toString(), words(notice()).contains("The copied file stays."));
        notice().findViewWithTag("undo.notice.undo").performClick();
        settle(1080);
        assertNotNull(tab().rowOf("salt"));
        tab().rowOf("clear").requestFocus();
        assertEquals("7 days", tab().rowOf("clear").shownValue());
        press("clear", KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Never", tab().rowOf("clear").shownValue());
    }

    @Test public void beforeTheFirstCopyThePageSaysHowToStartOne() throws Exception
    {
        TransferScenes.empty(RuntimeEnvironment.getApplication(), folder.newFolder("none"));
        show();
        assertEquals("Nothing is being copied", words(tab().rowOf("none")).get(0));
        PreviewPagesTest.capture(page, "transfers-empty");
    }
}
