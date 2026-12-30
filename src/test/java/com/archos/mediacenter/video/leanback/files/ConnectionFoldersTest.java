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

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import javax.crypto.spec.SecretKeySpec;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

/**
 * P61 (#212; `refine-0158-19/tv/05`-`07`): on a connection's form each of its folders is a row of its own, with Change
 * and Remove, then Add a folder; Test answers for each. Before it, only the first folder was there.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ConnectionFoldersTest
{
    private static final String HOME = "/home/alex/";

    private final MockWebServer server = new MockWebServer();
    private Activity activity;
    private FilesPage page;

    private static String row(String path, boolean folder)
    {
        return "<d:response><d:href>" + path + "</d:href><d:propstat><d:prop><d:resourcetype>"
            + (folder ? "<d:collection/>" : "") + "</d:resourcetype></d:prop><d:status>HTTP/1.1 200 OK</d:status>"
            + "</d:propstat></d:response>";
    }

    private static String inside(String path)
    {
        switch (path)
        {
            case "":
                return row("/home/", true);
            case "/home":
                return row(HOME, true) + row("/home/sam/", true);
            case "/home/alex":
                return row(HOME + "films/", true) + row(HOME + "media/", true) + row(HOME + "media2/", true)
                    + row(HOME + "photos/", true);
            case "/home/alex/media2":
                return "";
            default:
                return row(path + "/One.mkv", false) + row(path + "/Two.mkv", false);
        }
    }

    @Before
    public void aServerWithTwoOfItsFoldersInTheLibrary() throws Exception
    {
        SecretKeySpec key = new SecretKeySpec(new byte[32], "AES");
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
        server.setDispatcher(new Dispatcher()
        {
            @Override
            public MockResponse dispatch(RecordedRequest request)
            {
                String path = request.getPath().replaceAll("/+$", "");
                return new MockResponse().setResponseCode(207).setBody(
                    "<d:multistatus xmlns:d=\"DAV:\">" + row(path + "/", true) + inside(path) + "</d:multistatus>");
            }
        });
        server.start();
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        ShortcutDbAdapter.VIDEO.close();
        ReflectionHelpers.setField(ShortcutDbAdapter.VIDEO, "mDbHelper", null);
        activity.deleteDatabase("shortcuts_db");
        NetworkCredentialsDatabase.getInstance().loadCredentials(activity);
        PreferenceManager.getDefaultSharedPreferences(activity).edit().clear().commit();
        LibraryChanges.apply(activity, selection -> {
            selection.include(at("media"));
            selection.include(at("media2"));
        });
        page = new FilesPage(activity);
        page.setBackgroundColor(0xff16181c);
        activity.setContentView(page);
        page.setConnections(FilesPageData.byServer(Arrays.asList(
            new FilesPage.Connection("Seedbox", at("media"), true, 179, 0, ""),
            new FilesPage.Connection("Seedbox", at("media2"), true, 0, 0, ""))), null);
        ((PageTabs) find(page, view -> view instanceof PageTabs)).select(FilesPage.CONNECTIONS);
        settle();
    }

    @After
    public void stop() throws Exception
    {
        NetworkCredentialsDatabase.setKeysForTest(null);
        server.shutdown();
    }

    private Uri at(String folder)
    {
        return Uri.parse("webdav://" + server.getHostName() + ":" + server.getPort() + HOME + folder + "/");
    }

    private Set<String> library()
    {
        Set<String> places = new java.util.TreeSet<>();
        for (Uri place : LibraryChanges.inLibrary(activity))
        {
            places.add(ConnectionFolders.plain(place));
        }
        return places;
    }

    private void edit()
    {
        MorePress.choose(described(page, "More, Seedbox"), "Edit");
        settle();
    }

    private static View find(View view, java.util.function.Predicate<View> wanted)
    {
        if (wanted.test(view))
        {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View found = find(((ViewGroup) view).getChildAt(i), wanted);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private static View described(View view, String start)
    {
        // A row says its line too ("media, 179 videos"); a button only its folder.
        View exact = find(view, one -> start.contentEquals(String.valueOf(one.getContentDescription())));
        return exact != null ? exact
            : find(view, one -> String.valueOf(one.getContentDescription()).startsWith(start + (start.endsWith(" ")
                ? "" : ",")));
    }

    private static View saying(View view, String start)
    {
        return find(view, one -> one instanceof TextView && one.isShown()
            && ((TextView) one).getText().toString().startsWith(start));
    }

    private void settle()
    {
        for (int i = 0; i < 4; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20));
            page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            page.layout(0, 0, 1920, 1080);
        }
    }

    private View waitFor(View in, String start) throws Exception
    {
        for (int i = 0; i < 200; i++)
        {
            settle();
            View found = saying(in, start);
            if (found != null)
            {
                return found;
            }
            Thread.sleep(25);
        }
        throw new AssertionError("never said: " + start);
    }

    private static View window()
    {
        return ShadowDialog.getLatestDialog().getWindow().getDecorView();
    }

    private void focusRow(View in, String folder)
    {
        View row = find(in, one -> folder.equals(one.getTag(com.archos.mediacenter.video.R.id.files_row)));
        row.requestFocus();
        settle();
    }

    private void change(String folder)
    {
        described(page, "Change, " + HOME + folder).performClick();
        settle();
    }

    @Test
    public void eachFolderIsARowWithItsVideosAndItsButtons() throws Exception
    {
        edit();
        assertNotNull(saying(page, "Connections  ›  Edit · Seedbox"));
        assertNotNull(described(page, HOME + "media, 179 videos"));
        View empty = described(page, HOME + "media2, empty");
        assertNotNull("Save, not Save and browse", page.findViewWithTag("files.form.button:Save"));
        empty.requestFocus();
        settle();
        assertEquals("Change", page.findFocus().getTag());
        assertTrue(described(page, "Remove, " + HOME + "media2").isShown());
        assertFalse(described(page, "Remove, " + HOME + "media").isShown());
        View last = described(page, "Remove, " + HOME + "media2");
        assertTrue("inside its row", last.getRight() < ((View) last.getParent()).getWidth());
        assertTrue("An arrow says there is more below", saying(page, "▼").isShown());
        PreviewPagesTest.capture(page, "connection-folders");
    }

    @Test
    public void removeTakesItsRowAtOnceAndUndoPutsItBack() throws Exception
    {
        edit();
        described(page, "Remove, " + HOME + "media2").performClick();
        settle();
        assertNull(described(page, HOME + "media2, "));
        assertEquals(Set.of(HOME + "media"), library());
        assertNull("the last folder goes with the connection", described(page, "Remove, " + HOME + "media"));
        View notice = window();
        assertEquals(HOME + "media2 removed from Seedbox",
                     ((TextView) notice.findViewWithTag("undo.notice.title")).getText().toString()
                         + ((TextView) notice.findViewWithTag("undo.notice.ending")).getText());
        assertEquals("It was empty, so nothing leaves your library. Nothing is deleted on the server.",
                     ((TextView) notice.findViewWithTag("undo.notice.more")).getText().toString());
        PreviewPagesTest.capture(page, "connection-folder-removed");
        notice.findViewWithTag("undo.notice.undo").performClick();
        settle();
        assertNotNull(described(page, HOME + "media2, empty"));
        assertEquals(Set.of(HOME + "media", HOME + "media2"), library());
        assertEquals("Change, " + HOME + "media2", page.findFocus().getContentDescription());
    }

    @Test
    public void aFolderIsAddedFromTheOnesBesideItAndJoinsWithSave() throws Exception
    {
        edit();
        page.findViewWithTag("files.form.folder.add").performClick();
        waitFor(window(), "photos");
        assertNotNull(saying(window(), "On Seedbox: /home/alex"));
        assertNotNull(described(window(), "media, In this connection"));
        assertNull("already in", described(window(), "Use this folder, media"));
        focusRow(window(), "films");
        assertEquals("Open", ShadowDialog.getLatestDialog().getCurrentFocus().getTag());
        PreviewPagesTest.capture(window().findViewWithTag("folder.page"), "connection-choose-a-folder");
        described(window(), "Use this folder, films").performClick();
        settle();
        assertEquals("Change, " + HOME + "films", page.findFocus().getContentDescription());
        assertEquals("only with Save", Set.of(HOME + "media", HOME + "media2"), library());
        page.findViewWithTag("files.form.button:Save").performClick();
        settle();
        assertEquals(Set.of(HOME + "films", HOME + "media", HOME + "media2"), library());
        assertNull("back on Connections", saying(page, "Connections  ›  Edit"));
        assertNotNull(described(page, "Open, Seedbox"));
        assertEquals("", login("films"));
    }

    private String login(String folder)
    {
        NetworkCredentialsDatabase.Credential credential =
            NetworkCredentialsDatabase.getInstance().getCredential(at(folder).toString());
        return credential == null ? "none" : credential.getPassword();
    }

    @Test
    public void changeMovesOneFolderAndLeavesTheOther() throws Exception
    {
        edit();
        change("media2");
        waitFor(window(), "photos");
        assertEquals("the remote is at the folder being changed", "Open, media2",
                     ShadowDialog.getLatestDialog().getCurrentFocus().getContentDescription());
        described(window(), "Use this folder, photos").performClick();
        settle();
        assertNull(described(page, HOME + "media2, "));
        page.findViewWithTag("files.form.button:Save").performClick();
        settle();
        assertEquals(Set.of(HOME + "media", HOME + "photos"), library());
    }

    @Test
    public void theServersOtherFoldersAreAboveAsFarAsItsTop() throws Exception
    {
        edit();
        change("media");
        waitFor(window(), "photos");
        Dialog picker = ShadowDialog.getLatestDialog();
        picker.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
        picker.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
        waitFor(window(), "sam");
        assertNotNull(saying(window(), "On Seedbox: /home"));
        for (int i = 0; i < 2; i++)
        {
            picker.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            picker.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
            settle();
        }
        assertFalse(picker.isShowing());
        assertEquals("Change, " + HOME + "media", page.findFocus().getContentDescription());
    }

    @Test
    public void testAnswersForEachFolder() throws Exception
    {
        edit();
        page.findViewWithTag("files.form.button:Test connection").performClick();
        TextView said = (TextView) waitFor(page, "Connected");
        assertEquals("Connected · " + HOME + "media: 2 videos · " + HOME + "media2: empty, nothing to play",
                     said.getText().toString());
        PreviewPagesTest.capture(page, "connection-folders-tested");
    }

    @Test
    public void turnOffIsForAllOfItsFolders()
    {
        MorePress.choose(described(page, "More, Seedbox"), "Turn off");
        settle();
        Set<String> off = PreferenceManager.getDefaultSharedPreferences(activity)
            .getStringSet(SupernovaLibraryPolicy.CONNECTIONS_OFF, Set.of());
        assertEquals(Set.of(SupernovaLibraryPolicy.canonical(at("media")),
                            SupernovaLibraryPolicy.canonical(at("media2"))), off);
        List<Uri> both = List.of(at("media"), at("media2"));
        assertTrue(FilesPageData.switchOff(activity, both, false));
        assertFalse(FilesPageData.switchedOff(activity, at("media2")));
    }

    @Test
    public void addAFolderOnTopFoldersGoesStraightToChoosingOne() throws Exception
    {
        described(page, "Open, Seedbox").performClick();
        settle();
        assertNotNull(saying(page, "Top Folders"));
        find(page, one -> "Add a folder".equals(one.getTag(com.archos.mediacenter.video.R.id.files_row)))
            .performClick();
        waitFor(window(), "photos");
        assertNotNull(saying(window(), "On Seedbox: /home/alex"));
    }
}
