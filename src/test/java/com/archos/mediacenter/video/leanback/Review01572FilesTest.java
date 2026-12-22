package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.files.FolderBrowser;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.time.Duration;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 0.157.2, Files (page sheet docs/design/pages/FILES.md; Definition of done 3 and 4): every action in the sheet is
 * pressed inside the real app frame, with realistic data (long names, several drives, an empty folder, a file that
 * is not a video), a render of where it leads is saved, and focus is checked never to land in the top bar unasked.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class Review01572FilesTest
{
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;

    private static com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Row found(String name, String uri,
                                                                                         boolean smb)
    {
        return new com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Row(android.net.Uri.parse(uri),
            name, smb ? com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Kind.SMB_SERVER
                : com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Kind.MEDIA_SERVER,
            com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Membership.NEW);
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void everyFilesActionPressed() throws Exception
    {
        File drive = drive();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_files_page", true)
            .commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewPages pages = new PreviewPages(host.get(), (holder, item) -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setArtworkListener(nav::setArtwork);
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(snapshot(drive));
            pages.setFiles(Arrays.asList(new Box(Box.ID.FOLDERS, "Internal storage", 0),
                                         new Box(Box.ID.USB, "Backup #2 (the big grey one in the cupboard)", 0,
                                                 drive.getPath()),
                                         new Box(Box.ID.USB, "Holiday stick", 0, drive.getPath() + "/Empty folder"),
                                         new Box(Box.ID.NETWORK, "Network", 0)));
            View filesTab = nav.findViewWithTag("semantic:topnav.network");
            assertNotNull(filesTab);
            filesTab.performClick();
            settle(nav);
            FilesPage page = Review0157RenderTest.find(nav, FilesPage.class);
            assertNotNull(page);
            assertTrue("Item 17: self-repair knows Files is on screen",
                       com.archos.mediacenter.video.leanback.files.SelfRepair.filesShown());
            PageTabs tabs = Review0157RenderTest.find(page, PageTabs.class);
            assertEquals("Files opens on This Device (F2)", FilesPage.THIS_DEVICE, tabs.openTab());

            // This Device: tab row, then the rows (F14, F19).
            tabs.tab(FilesPage.THIS_DEVICE).requestFocus();
            settle(nav);
            save(nav, "01572-files-01-this-device-tab");
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            assertInFiles(nav, page, "Down from the tab row");
            save(nav, "01572-files-02-this-device-rows");

            // Up from the tab row reaches the top bar (F1); Down comes back.
            press(host, KeyEvent.KEYCODE_DPAD_UP, nav);
            assertTrue("Up from content lands on the open tab (F17)", tabs.tab(FilesPage.THIS_DEVICE).isFocused());
            press(host, KeyEvent.KEYCODE_DPAD_UP, nav);
            assertFalse("Up from the tab row reaches the top bar (F1)", FilesPage.isInside(page, nav.findFocus()));
            save(nav, "01572-files-03-up-to-top-bar");
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            assertInFiles(nav, page, "Down from the top bar");

            // OK on the USB drive opens it in List view (F5): focus stays on the page (F9).
            View usb = byDescription(page, "Backup #2");
            assertNotNull("USB drive row", usb);
            usb.requestFocus();
            usb.performClick();
            waitForFolder(nav, page);
            assertInFiles(nav, page, "Opening a drive");
            assertOnItem(nav, "Opening a drive");
            save(nav, "01572-files-04-drive-list");

            // OK on a folder: opens below the same tab, focus on its first item, never the top bar (F9).
            View movies = page.findViewWithTag(FolderBrowser.itemTag("Movies"));
            assertNotNull(movies);
            movies.requestFocus();
            movies.performClick();
            waitForFolder(nav, page);
            assertInFiles(nav, page, "Opening a folder");
            assertOnItem(nav, "Opening a folder");
            save(nav, "01572-files-05-folder-list");

            // Long-press on a file: its menu beside it (F16).
            View film = page.findViewWithTag(FolderBrowser.itemTag("Conclave (2024) Director's Cut.mkv"));
            assertNotNull(film);
            film.requestFocus();
            settle(nav);
            film.performLongClick();
            settle(nav);
            View menu = ShadowDialog.getLatestDialog().getWindow().getDecorView();
            assertNotNull("USERS_TAGS.md: a matched file's menu has its title's tags",
                          Review0158Fixture.anyText(menu, "None yet"));
            saveWithMenu(nav, "01572-files-06-file-menu");
            dismissMenu(nav);

            // Back: up one level, focus on the folder we came from (sheet).
            press(host, KeyEvent.KEYCODE_BACK, nav);
            waitForFolder(nav, page);
            assertInFiles(nav, page, "Back up a level");
            View focus = nav.findFocus();
            assertEquals(FolderBrowser.itemTag("Movies"), focus.getTag());
            save(nav, "01572-files-07-back-to-drive");

            // Long-press on a folder: Open · Add to library · Scan this folder · Exclude.
            focus.performLongClick();
            settle(nav);
            saveWithMenu(nav, "01572-files-08-folder-menu");
            dismissMenu(nav);

            // Empty folder.
            View empty = page.findViewWithTag(FolderBrowser.itemTag("Empty folder"));
            empty.requestFocus();
            empty.performClick();
            waitForFolder(nav, page);
            assertInFiles(nav, page, "Opening an empty folder");
            save(nav, "01572-files-09-empty-folder");
            press(host, KeyEvent.KEYCODE_BACK, nav);
            waitForFolder(nav, page);

            // Grid / List: switches view, focus stays on the same item.
            View gridButton = byText(page, "Grid");
            assertNotNull(gridButton);
            page.findViewWithTag(FolderBrowser.itemTag("Movies")).requestFocus();
            gridButton.performClick();
            settle(nav);
            save(nav, "01572-files-10-drive-grid");
            View inGrid = page.findViewWithTag(FolderBrowser.itemTag("Movies"));
            inGrid.requestFocus();
            inGrid.performClick();
            waitForFolder(nav, page);
            save(nav, "01572-files-11-folder-grid");

            // Sort menu beside its button; Order follows the sort.
            View sortButton = byTextStart(page, "Sort:");
            sortButton.requestFocus();
            sortButton.performClick();
            settle(nav);
            saveWithMenu(nav, "01572-files-12-sort-menu");
            dismissMenu(nav);
            View order = byText(page, "A → Z");
            assertNotNull("Order button says A → Z for Name", order);
            order.performClick();
            settle(nav);
            assertNotNull(byText(page, "Z → A"));
            order = byText(page, "Z → A");
            order.performClick();
            byText(page, "List").performClick();
            settle(nav);

            // Moving along the tabs and back keeps the folder (F11); OK on the open tab resets it (F12).
            tabs.tab(FilesPage.THIS_DEVICE).requestFocus();
            settle(nav);
            page.setConnections(Arrays.asList(
                new FilesPage.Connection("Put.io", android.net.Uri.parse("webdavs://webdav.put.io/Films"), true, 1204,
                                         0, "alex.morgan"),
                new FilesPage.Connection("Seedbox in the attic (the slow one)", android.net.Uri.parse(
                    "sftp://seedbox.example.net/TV"), false, 512, 0, "alex"),
                new FilesPage.Connection("Home server", android.net.Uri.parse("smb://192.168.1.20/Media"), true, 0, 0,
                                         "")), null);
            // P114: the names devices really announce, tidied as network-names/01 (made-up addresses and ids).
            page.setFound(com.archos.mediacenter.video.leanback.files.FilesPageData.found(
                new com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Snapshot(Arrays.asList(
                    found("DESKTOP-7Q", "smb://desktop-7q/", true),
                    found("192.168.1.20", "smb://192.168.1.20/", true),
                    found("192.168.1.32 - Sonos One Media Server - RINCON_48A6B8C0FFEE01400", "upnp://192.168.1.32/",
                          false),
                    found("BRW1A2B3C4D5E6F", "smb://BRW1A2B3C4D5E6F/", true)),
                    com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.State.FINISHED, false)));
            tabs.tab(FilesPage.CONNECTIONS).requestFocus();
            settle(nav);
            save(nav, "01572-files-13-connections-tab");
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            assertInFiles(nav, page, "Down into Connections");
            save(nav, "01572-files-14-connections-rows");
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            save(nav, "01572-files-14b-connections-found-focused");
            assertNotNull("P114: a speaker by its model, not its long network name", byDescription(page,
                                                                                                "Sonos One, New"));
            assertNotNull("P114: a printer by its maker", byDescription(page, "Brother printer, New"));
            assertNotNull("P114: a computer that gives no name", byDescription(page, "Unnamed computer, New"));
            PreviewPagesTest.capture(nav, "p114-found-on-your-network");
            java.util.ArrayList<View> heading = new java.util.ArrayList<>();
            page.findViewsWithText(heading, "Found on your network", View.FIND_VIEWS_WITH_TEXT);
            assertFalse("R162: the heading in sentence case", heading.isEmpty());
            // Item 17: presses with nowhere to go on Connections are held, never passed on (no focus slips).
            settle(nav);
            // Found again after the page settles: a late refresh may have rebuilt the rows.
            View firstRow = byDescription(page, "Network options");
            assertNotNull(firstRow);
            assertTrue("the row takes focus", firstRow.requestFocus());
            // Down to the real foot of the page (found devices may sit below Network options).
            for (int i = 0; i < 40; i++)
            {
                View at = page.findFocus();
                page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
                page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN));
                settle(nav);
                if (page.findFocus() == at)
                    break;
            }
            View lastRow = page.findFocus();
            assertNotNull("focus is still in Files", lastRow);
            // R37 (10 Dec): Left at a row's start stays put, never jumping to the Your Library tab.
            for (int key : new int[] {KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT,
                                      KeyEvent.KEYCODE_DPAD_DOWN})
            {
                View before = page.findFocus();
                int direction = key == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT : View.FOCUS_DOWN;
                View next = before == null ? null : before.focusSearch(direction);
                assertTrue("held at the foot of Connections: focus " + describe(before) + ", next " + describe(next),
                           page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key)));
                page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
            }
            assertTrue("focus stays on the last row", lastRow.hasFocus());

            // Add a connection: the form as a page in the tab, the one keyboard beside it (F34, F39).
            View add = byDescription(page, "Add a connection");
            assertNotNull(add);
            add.requestFocus();
            add.performClick();
            settle(nav);
            assertInFiles(nav, page, "Opening the connection form");
            save(nav, "01572-files-14c-connection-form");
            assertNamesWhole(page);
            // Type first: OK opens a menu with the four kinds (FILES.md tv/12c); SFTP chosen from it.
            View type = page.findViewWithTag("files.form.type");
            assertNotNull(type);
            type.requestFocus();
            type.performClick();
            settle(nav);
            saveWithMenu(nav, "01572-files-14c2-connection-type-menu");
            dismissMenu(nav);
            com.archos.mediacenter.video.leanback.files.ConnectionFormPage form =
                findForm(page);
            assertNotNull(form);
            // R161: Remember password is a switch, as in Settings.
            assertTrue("Remember password is a switch", page.findViewWithTag(
                "files.form.switch.state:Remember password") instanceof androidx.appcompat.widget.SwitchCompat);
            PreviewPagesTest.capture(nav, "r161-form-switches");
            form.chooseType(2);
            settle(nav);
            View encryption = page.findViewWithTag("files.form.switch:Encryption");
            assertNotNull("Encryption greyed with its reason", encryption);
            org.junit.Assert.assertFalse("Focus skips the greyed row", encryption.isFocusable());
            save(nav, "01572-files-14d-connection-form-sftp");
            View address = page.findViewWithTag("files.form.field:Address");
            address.requestFocus();
            address.performClick();
            settle(nav);
            save(nav, "01572-files-14e-connection-form-keyboard");
            press(host, KeyEvent.KEYCODE_BACK, nav);
            press(host, KeyEvent.KEYCODE_BACK, nav);
            assertNotNull("Back leaves the form", byDescription(page, "Add a connection"));

            // Edit: the saved connection's form, filled in (F32).
            View edit = byDescription(page, "Edit, Put.io");
            assertNotNull(edit);
            edit.performClick();
            settle(nav);
            save(nav, "01572-files-14f-connection-edit");
            // Scanning rules (owner, 4 Dec; `scanning-rules/tv/04`): the connection's own Look for videos.
            View lookFor = page.findViewWithTag("files.form.lookfor");
            assertNotNull("Look for videos is on the Edit page", lookFor);
            android.widget.TextView looked = page.findViewWithTag("files.form.lookfor.value");
            assertTrue(looked.getText().toString().contains("As in Settings · every 6 hours"));
            lookFor.requestFocus();
            press(host, KeyEvent.KEYCODE_DPAD_RIGHT, nav);
            assertTrue("Right steps to the next choice", looked.getText().toString().contains("Every 3 hours"));
            PreviewPagesTest.capture(nav, "scan-rules-04-connection-look-for-videos");
            press(host, KeyEvent.KEYCODE_BACK, nav);
            tabs.tab(FilesPage.THIS_DEVICE).requestFocus();
            settle(nav);
            assertNotNull("The folder is still open", page.findViewWithTag(FolderBrowser.itemTag(
                "Conclave (2024) Director's Cut.mkv")));
            tabs.tab(FilesPage.THIS_DEVICE).performClick();
            settle(nav);
            assertNotNull("OK on the open tab returns it to its start", byDescription(page, "Backup #2"));
            save(nav, "01572-files-15-tab-reset");

            // Library Care and Your Library.
            tabs.tab(FilesPage.LIBRARY_CARE).requestFocus();
            settle(nav);
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            save(nav, "01572-files-16-library-care");
            android.widget.ScrollView careScroll = Review0157RenderTest.find(page, android.widget.ScrollView.class);
            assertNotNull("P109: Library Care's headings come back into view",
                          careScroll.getTag(com.archos.mediacenter.video.R.id.heading_reveal));
            View check = byDescription(page, "Check matches");
            assertNotNull(check);
            check.requestFocus();
            settle(nav);
            save(nav, "01572-files-16b-check-matches-focused");
            View scanOne = byDescription(page, "Scan one source");
            if (scanOne != null)
            {
                scanOne.requestFocus();
                settle(nav);
                save(nav, "01572-files-16c-scan-one-source");
            }
            View notMatched = byDescription(page, "Not matched");
            notMatched.requestFocus();
            settle(nav);
            save(nav, "01572-files-16d-not-matched-focused");
            tabs.tab(FilesPage.YOUR_LIBRARY).requestFocus();
            settle(nav);
            save(nav, "01572-files-17-your-library");
            // FILES.md › Your Library: read-only; Down scrolls while the remote stays on the tab.
            press(host, KeyEvent.KEYCODE_DPAD_DOWN, nav);
            assertTrue("The remote stays on the tab", tabs.tab(FilesPage.YOUR_LIBRARY).isFocused());
            save(nav, "01572-files-17b-your-library-scrolled");
            assertEquals("No other screen opened from Files", null,
                         Shadows.shadowOf(host.get()).getNextStartedActivity());
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    /** A realistic drive: long names, nested shows, an empty folder, a file that is not a video. */
    /**
     * R155 (FILES.md, files-0158-25/tv/1): the focused folder row shows Open · Add to library · Exclude on the right
     * (Add only when not added), the pill straight after the name block; Left and Right move between the buttons and
     * Up and Down still move between rows.
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void r155FolderRowsCarryTheirButtons() throws Exception
    {
        File drive = drive();
        // R157: a Supernova backup on the drive (a zip holding the backup record).
        String backupName = "Supernova backup 2026-12-12 1955.zip";
        try (java.util.zip.ZipOutputStream zip =
                 new java.util.zip.ZipOutputStream(new FileOutputStream(new File(drive, backupName))))
        {
            zip.putNextEntry(new java.util.zip.ZipEntry("manifest.json"));
            zip.write("{\"applicationVersion\":\"0.158.25\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_files_page", true)
            .putBoolean("files_browse_all", true)
            .commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewPages pages = new PreviewPages(host.get(), (holder, item) -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(snapshot(drive));
            pages.setFiles(Arrays.asList(new Box(Box.ID.FOLDERS, "Internal storage", 0),
                                         new Box(Box.ID.USB, "Backup #2", 0, drive.getPath()),
                                         new Box(Box.ID.NETWORK, "Network", 0)));
            nav.findViewWithTag("semantic:topnav.network").performClick();
            settle(nav);
            FilesPage page = Review0157RenderTest.find(nav, FilesPage.class);
            View usb = byDescription(page, "Backup #2");
            assertNotNull(usb);
            // R156: a drive in the library: Open · Exclude, pill In library; Internal storage (nothing in the
            // library): Open · Add to library.
            assertEquals("Backup #2, In library", String.valueOf(usb.getContentDescription()));
            assertNotNull(byDescription(page, "Exclude, Backup #2"));
            assertNotNull(byDescription(page, "Add to library, Internal storage"));
            usb.requestFocus();
            settle(nav);
            assertTrue("Focus lands on the drive's first button", byDescription(page, "Open, Backup #2").isFocused());
            PreviewPagesTest.capture(nav, "r156-drive-row-buttons");
            usb.performClick();
            waitForFolder(nav, page);
            String unadded = "Documentaries about very long subjects that go on and on";
            View row = page.findViewWithTag(FolderBrowser.itemTag(unadded));
            assertNotNull(row);
            row.requestFocus();
            settle(nav);
            View open = page.findViewWithTag("files.button:Open:" + unadded);
            View add = page.findViewWithTag("files.button:Add to library:" + unadded);
            View exclude = page.findViewWithTag("files.button:Exclude:" + unadded);
            assertNotNull(open);
            assertNotNull("Add to library shows on a folder not added", add);
            assertNotNull(exclude);
            assertEquals(View.VISIBLE, exclude.getVisibility());
            press(host, KeyEvent.KEYCODE_DPAD_RIGHT, nav);
            assertTrue("Right keeps focus on the row, moving to the next button", row.isFocused());
            PreviewPagesTest.capture(nav, "r155-folder-row-buttons");
            View movies = page.findViewWithTag(FolderBrowser.itemTag("Movies"));
            movies.requestFocus();
            settle(nav);
            assertEquals("A folder in the library has no Add button", null,
                         page.findViewWithTag("files.button:Add to library:Movies"));
            assertEquals(View.GONE, add.getVisibility());
            int[] pillAt = new int[2];
            int[] namesAt = new int[2];
            page.findViewWithTag("files.pill:Movies").getLocationOnScreen(pillAt);
            page.findViewWithTag("files.pill:" + unadded).getLocationOnScreen(namesAt);
            assertEquals("Pills line up in one column", pillAt[0], namesAt[0]);

            // R157: the backup is recognised once its zip is read on the list thread, then shows Restore · Details.
            waitForFolder(nav, page);
            View backup = page.findViewWithTag(FolderBrowser.itemTag(backupName));
            assertNotNull(backup);
            TextView backupPill = page.findViewWithTag("files.pill:" + backupName);
            assertEquals("Backup", String.valueOf(backupPill.getText()));
            backup = page.findViewWithTag(FolderBrowser.itemTag(backupName));
            backup.requestFocus();
            settle(nav);
            assertNotNull(page.findViewWithTag("files.button:Restore:" + backupName));
            assertNotNull(page.findViewWithTag("files.button:Details:" + backupName));
            PreviewPagesTest.capture(nav, "r157-backup-row");
            backup.performClick();
            android.content.Intent opened = Shadows.shadowOf(host.get()).getNextStartedActivity();
            assertNotNull("Restore opens Settings", opened);
            assertEquals(new File(drive, backupName).getAbsolutePath(),
                         opened.getStringExtra(com.archos.mediacenter.video.leanback.settings.OpenBackup.EXTRA));

            // R159: back from a folder, the drive's list is there at once (kept from the last visit), not rebuilt
            // from blank placeholders while it is read again.
            View moviesAgain = page.findViewWithTag(FolderBrowser.itemTag("Movies"));
            moviesAgain.requestFocus();
            moviesAgain.performClick();
            waitForFolder(nav, page);
            press(host, KeyEvent.KEYCODE_BACK, nav);
            assertNotNull("The drive's rows show at once", page.findViewWithTag(FolderBrowser.itemTag("Movies")));
            assertEquals(FolderBrowser.itemTag("Movies"), nav.findFocus().getTag());
            PreviewPagesTest.capture(nav, "r159-return-at-once");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static File drive() throws Exception
    {
        File root = java.nio.file.Files.createTempDirectory("backup2").toFile();
        File movies = new File(root, "Movies");
        movies.mkdirs();
        String[] films = {"Conclave (2024) Director's Cut.mkv", "Flow.2024.2160p.HDR.mkv", "Anora (2024).mp4",
                          "The Brutalist (2024) [Remux 2160p HDR10 Atmos] Part One and Part Two.mkv",
                          "home-video-2019-08-14.mkv", "poster.jpg"};
        for (String film : films)
        {
            sized(new File(movies, film), film.endsWith(".jpg") ? 1 : 14);
        }
        File season = new File(root, "TV Shows/Slow Horses/Season 4");
        season.mkdirs();
        for (int episode = 1; episode <= 6; episode++)
        {
            sized(new File(season, "Slow.Horses.S04E0" + episode + ".mkv"), 2);
        }
        new File(root, "Empty folder").mkdirs();
        new File(root, "Documentaries about very long subjects that go on and on").mkdirs();
        sized(new File(root, "Nosferatu (2024).mkv"), 9);
        return root;
    }

    private static void sized(File file, int megabytes) throws Exception
    {
        try (RandomAccessFile out = new RandomAccessFile(file, "rw"))
        {
            out.setLength(megabytes * 1024L * 1024L);
        }
    }

    private static Snapshot snapshot(File drive)
    {
        Snapshot s = new Snapshot();
        String[][] films = {{"Movies/Conclave (2024) Director's Cut.mkv", "Conclave"},
                            {"Movies/Anora (2024).mp4", "Anora"},
                            {"Movies/Flow.2024.2160p.HDR.mkv", "Flow"},
                            {"Nosferatu (2024).mkv", "Nosferatu"}};
        for (int i = 0; i < films.length; i++)
        {
            Movie movie = new Movie(i + 1, drive.getPath() + "/" + films[i][0], films[i][1], i + 1, "A film.", 2024,
                                    7, "", null, 100000, 0, 0, 0, false, false, false, false, i + 1, i + 1, 3840,
                                    2160, "Atmos", null, null, null, 0, 1, 1000, 0);
            Entry entry = new Entry(movie, i + 1, 0, "Drama");
            s.movies.add(entry);
            s.recent.add(entry);
            s.technical.add(entry);
        }
        return s;
    }

    private static void assertInFiles(View nav, FilesPage page, String step)
    {
        View focus = nav.findFocus();
        assertNotNull(step + ": nothing focused", focus);
        assertTrue(step + ": focus jumped out of Files to " + focus, FilesPage.isInside(page, focus));
    }

    /** Focus is on a folder or file (the first item, or the one you came from), not the toolbar. */
    private static void assertOnItem(View nav, String step)
    {
        Object tag = nav.findFocus() == null ? null : nav.findFocus().getTag();
        assertTrue(step + ": focus is not on an item but " + tag,
                   tag instanceof String && ((String) tag).startsWith("files.item:"));
    }

    private static void press(ActivityController<TopNavigationTest.Host> host, int key, View nav)
    {
        host.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        host.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        settle(nav);
    }

    private static void waitForFolder(View nav, View page) throws Exception
    {
        for (int wait = 0; wait < 30; wait++)
        {
            Thread.sleep(40);
            settle(nav);
        }
    }

    private static String describe(View view)
    {
        if (view == null)
            return "none";
        return view.getClass().getSimpleName() + " '" + view.getContentDescription() + "'";
    }

    /** R283: "Remember password" had lost its last letter; no row's name may be cut. */
    private static void assertNamesWhole(View view)
    {
        if ("form.name".equals(view.getTag()))
        {
            TextView name = (TextView)view;
            float words = name.getPaint().measureText(name.getText().toString());
            int room = name.getWidth() - name.getCompoundPaddingLeft() - name.getCompoundPaddingRight();
            assertTrue(name.getText() + " is cut: " + words + " px of words in " + room, words <= room);
        }
        if (view instanceof ViewGroup)
        {
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
            {
                assertNamesWhole(((ViewGroup)view).getChildAt(i));
            }
        }
    }

    private static View byDescription(View view, String start)
    {
        if (view.getContentDescription() != null && view.getContentDescription().toString().startsWith(start)
            && view.isFocusable())
        {
            return view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                View match = byDescription(group.getChildAt(i), start);
                if (match != null)
                {
                    return match;
                }
            }
        }
        return null;
    }

    private static View byText(View view, String words)
    {
        if (view instanceof android.widget.TextView && words.equals(((android.widget.TextView) view).getText()
            .toString()) && view.isFocusable())
        {
            return view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                View match = byText(group.getChildAt(i), words);
                if (match != null)
                {
                    return match;
                }
            }
        }
        return null;
    }

    private static View byTextStart(View view, String words)
    {
        if (view instanceof android.widget.TextView && ((android.widget.TextView) view).getText().toString()
            .startsWith(words) && view.isFocusable())
        {
            return view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                View match = byTextStart(group.getChildAt(i), words);
                if (match != null)
                {
                    return match;
                }
            }
        }
        return null;
    }

    static void settle(View v)
    {
        for (int i = 0; i < 4; i++)
        {
            v.measure(View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, WIDTH, HEIGHT);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120));
        }
    }

    private static void dismissMenu(View nav)
    {
        Dialog menu = ShadowDialog.getLatestDialog();
        if (menu != null && menu.isShowing())
        {
            menu.dismiss();
        }
        settle(nav);
    }

    static void save(View v, String name) throws Exception
    {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bitmap));
        write(bitmap, name);
    }

    /** The page with the open menu drawn where its window sits, as on the screen. */
    static void saveWithMenu(View v, String name) throws Exception
    {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        v.draw(canvas);
        Dialog menu = ShadowDialog.getLatestDialog();
        assertNotNull("No menu opened", menu);
        assertTrue("The menu is not showing", menu.isShowing());
        View decor = menu.getWindow().getDecorView();
        WindowManager.LayoutParams at = menu.getWindow().getAttributes();
        // Windows sized to their content measure themselves; centred windows (the default) are drawn centred.
        decor.measure(at.width > 0 ? View.MeasureSpec.makeMeasureSpec(at.width, View.MeasureSpec.EXACTLY)
                          : View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.AT_MOST),
                      at.height > 0 ? View.MeasureSpec.makeMeasureSpec(at.height, View.MeasureSpec.EXACTLY)
                          : View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.AT_MOST));
        int width = decor.getMeasuredWidth();
        int height = decor.getMeasuredHeight();
        decor.layout(0, 0, width, height);
        int horizontal = at.gravity & android.view.Gravity.HORIZONTAL_GRAVITY_MASK;
        int vertical = at.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK;
        int x = horizontal == android.view.Gravity.LEFT ? at.x
            : horizontal == android.view.Gravity.RIGHT ? WIDTH - width - at.x : (WIDTH - width) / 2;
        int y = vertical == android.view.Gravity.TOP ? at.y
            : vertical == android.view.Gravity.BOTTOM ? HEIGHT - height - at.y : (HEIGHT - height) / 2;
        canvas.drawColor(0x59000000);
        canvas.save();
        canvas.translate(x, y);
        decor.draw(canvas);
        canvas.restore();
        write(bitmap, name);
    }

    private static void write(Bitmap bitmap, String name) throws Exception
    {
        File file = new File("build/reports/preview-ui/" + name + ".png");
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file))
        {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static com.archos.mediacenter.video.leanback.files.ConnectionFormPage findForm(View view)
    {
        if (view instanceof com.archos.mediacenter.video.leanback.files.ConnectionFormPage)
        {
            return (com.archos.mediacenter.video.leanback.files.ConnectionFormPage) view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                com.archos.mediacenter.video.leanback.files.ConnectionFormPage found = findForm(group.getChildAt(i));
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }
}
