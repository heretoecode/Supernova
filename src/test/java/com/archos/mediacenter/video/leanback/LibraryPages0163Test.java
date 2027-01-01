package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Titles;
import com.squareup.picasso.Picasso;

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
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.SQLiteMode;
import org.robolectric.shadows.ShadowDialog;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/** #370 (ARR_SPACE_NIGHT.md i07 to i09): up to four library pages of your own, from Settings to the top bar and Home. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@SuppressWarnings("deprecation") // the annotation above
public class LibraryPages0163Test
{
    private static final String KIDS = "smb://attic/Kids/";

    @Rule public final TemporaryFolder folder = new TemporaryFolder();
    private final Application app = RuntimeEnvironment.getApplication();
    private final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
    private ActivityController<TopNavigationTest.Host> host;
    private Snapshot previous;
    private final Snapshot library = new Snapshot();

    @Before
    public void setUp()
    {
        PreviewAsyncFixtures.offlineTransport();
        prefs.edit().clear().putBoolean("supernova_onboarding_complete", true).commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException absent)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
        previous = PreviewLibraryLoader.cached;
        film(1, "The Paper Kite", KIDS, "Family");
        film(2, "Harbour Lights", "smb://attic/Films/", "Drama");
        film(3, "Winter Orchard", "smb://attic/Films/", "Drama");
        film(4, "Otter and the Moon", KIDS, "Family");
        PreviewLibraryLoader.cached = library;
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    @After
    public void tearDown() throws Exception
    {
        host.pause().stop().destroy();
        PreviewLibraryLoader.cached = previous;
        PreviewAsyncFixtures.drain();
    }

    private void film(long id, String name, String where, String genre)
    {
        Movie film = new Movie(id, where + name + ".mkv", name, id, "Synopsis", 2024, 7, "", null, 100000, 0, 0, 0,
                               false, false, false, false, id, id, 1920, 1080, "", null, null, null, 0, 1, 1000, 0);
        Entry entry = new Entry(film, id, 0, genre);
        entry.onlineId = id;
        library.movies.add(entry);
        library.technical.add(entry);
    }

    private CustomLibraryPage page(String name)
    {
        CustomLibraryPage page = CustomLibraryPage.another(app);
        page.name = name;
        assertTrue(page.save(app));
        return CustomLibraryPage.load(app, page.id);
    }

    private static List<String> names(List<Entry> entries)
    {
        return entries.stream().map(entry -> entry.media.getName()).toList();
    }

    private static void settle()
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60));
    }

    private View shown(String tag)
    {
        List<Dialog> dialogs = ShadowDialog.getShownDialogs();
        for (int i = dialogs.size() - 1; i >= 0; i--)
        {
            Dialog dialog = dialogs.get(i);
            View found = dialog.isShowing() ? dialog.getWindow().getDecorView().findViewWithTag(tag) : null;
            if (found != null)
            {
                return found;
            }
        }
        View found = host.get().getWindow().getDecorView().findViewWithTag(tag);
        assertNotNull(tag, found);
        return found;
    }

    private void press(String tag)
    {
        click(tag);
        settle();
    }

    /** Without waiting: here the notice's six seconds would be over as soon as the page comes to rest. */
    private void click(String tag)
    {
        View row = shown(tag);
        row.requestFocus();
        row.performClick();
    }

    private static void capture(String name) throws Exception
    {
        Dialog dialog = ShadowDialog.getLatestDialog();
        View decor = dialog.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(820, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(1500, View.MeasureSpec.AT_MOST));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
        PreviewPagesTest.capture(decor, name);
    }

    @Test
    public void fourPagesAndNoMoreEachKeptByItself()
    {
        for (int number = 1; number <= 4; number++)
        {
            page("Page " + number);
        }
        assertNull("four is the most", CustomLibraryPage.another(app));
        CustomLibraryPage.delete(app, "2");
        assertEquals(List.of("Page 1", "Page 3", "Page 4"),
                     CustomLibraryPage.all(app).stream().map(page -> page.name).toList());
        CustomLibraryPage next = CustomLibraryPage.another(app);
        assertEquals("the free place is used again", "2", next.id);
        assertEquals("with its own filters", "custom2", next.scope());
        next.name = "Back";
        next.save(app, 1);
        assertEquals("Undo puts it where it was", "Back", CustomLibraryPage.all(app).get(1).name);
    }

    @Test
    public void foldersTagsAndGenresNarrowEachOther()
    {
        CustomLibraryPage page = page("Little Ones");
        assertEquals(4, page.entries(library).size());
        page.folders.add(new CustomLibraryPage.Folder(KIDS, "Kids", "Attic"));
        assertEquals(List.of("Otter and the Moon", "The Paper Kite"), names(page.entries(library)));
        Tag rainy = People.of(app).addTag("Rainy days", "Sun", 0);
        People.of(app).tag(Set.of(Titles.of(library.movies.get(0)), Titles.of(library.movies.get(1))), rainy.id, true);
        page.tags.add(rainy.id);
        assertEquals(List.of("The Paper Kite"), names(page.entries(library)));
        page.folders.clear();
        assertEquals(List.of("Harbour Lights", "The Paper Kite"), names(page.entries(library)));
        page.genres.add("Drama");
        assertEquals(List.of("Harbour Lights"), names(page.entries(library)));
        assertEquals("your files are left alone", 4, library.movies.size());
    }

    @Test
    public void aPageIsAWordOfTheTopBarARowOnHomeOrBoth()
    {
        CustomLibraryPage first = page("Little Ones");
        CustomLibraryPage second = page("Rainy Days");
        second.topBar = false;
        second.home = true;
        second.genres.add("Drama");
        second.save(app);
        TopNavigation bar = new TopNavigation(host.get(), new FrameLayout(host.get()), i -> {
        }, () -> true);
        TextView one = bar.findViewWithTag("semantic:topnav.custom");
        assertEquals("Little Ones", one.getText().toString());
        assertEquals(View.VISIBLE, one.getVisibility());
        assertEquals(View.GONE, bar.findViewWithTag("semantic:topnav.custom2").getVisibility());
        PreviewHomeRows rows = new PreviewHomeRows(app);
        PreviewHomeRows.Row row = rows.rows.stream().filter(r -> r.id.equals("page:2")).findFirst().orElseThrow();
        assertTrue(row.visible);
        assertEquals("Rainy Days", row.name);
        assertEquals(List.of("Harbour Lights", "Winter Orchard"), names(rows.members(row, library)));
        assertFalse("not asked for", rows.rows.stream().filter(r -> r.id.equals("page:1")).findFirst()
            .orElseThrow().visible);
        row.visible = false;
        rows.save();
        assertFalse("Customise Home's Hide is the page's own switch", CustomLibraryPage.load(app, "2").home);
        CustomLibraryPage.delete(app, first.id);
        CustomLibraryPage.delete(app, second.id);
        bar.updateCustomPage();
        assertEquals("Create a New Page", one.getContentDescription().toString());
    }

    /** Frames `08` and `09`. */
    @Test
    public void addAPageFromSettings() throws Exception
    {
        int[] closed = {0};
        LibraryPagePanel.add(host.get(), () -> closed[0]++);
        settle();
        assertTrue("the remote starts on the name", shown("customise.name").isFocused());
        capture("library-pages-new-panel");
        press("customise.includes");
        press("customise.home");
        assertTrue("nothing is kept yet", CustomLibraryPage.all(app).isEmpty());
        press("page.foot.0");
        List<CustomLibraryPage> pages = CustomLibraryPage.all(app);
        assertEquals(1, pages.size());
        assertTrue(pages.get(0).topBar);
        assertTrue(pages.get(0).home);
        assertEquals(1, closed[0]);
        LibraryPagePanel.add(host.get(), () -> closed[0]++);
        settle();
        press("page.foot.1");
        assertEquals("Cancel keeps nothing", 1, CustomLibraryPage.all(app).size());
        assertEquals(2, closed[0]);
    }

    @Test
    public void changeAPageAndDeleteItWithUndo() throws Exception
    {
        CustomLibraryPage page = page("Little Ones");
        page("Rainy Days");
        page.folders.add(new CustomLibraryPage.Folder(KIDS, "Kids", "Attic"));
        page.icon = "Child";
        page.save(app);
        assertEquals("Your own page · 1 folder · in the top bar", LibraryPagePanel.line(page));
        LibraryPagePanel.edit(host.get(), page, () -> {
        });
        settle();
        capture("library-pages-edit-panel");
        press("customise.topbar");
        assertFalse("at once", CustomLibraryPage.load(app, page.id).topBar);
        assertEquals("Your own page · 1 folder · not shown anywhere", LibraryPagePanel.line(page));
        View place = shown("customise.place");
        place.requestFocus();
        place.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        settle();
        assertEquals("Little Ones", CustomLibraryPage.all(app).get(1).name);
        press("customise.folders");
        capture("library-pages-folders");
        press("page.folder:" + KIDS);
        assertTrue(CustomLibraryPage.load(app, page.id).folders.isEmpty());
        ShadowDialog.getLatestDialog().dismiss();
        settle();
        click("customise.delete");
        assertNull(CustomLibraryPage.load(app, page.id));
        press("undo.notice.undo");
        assertEquals("back in its place", "Little Ones", CustomLibraryPage.all(app).get(1).name);
    }

    /** The folder picker takes the panel's place, and the panel is there again with the folder in it. */
    @Test
    public void aFolderIsPickedInTheFolderPicker() throws Exception
    {
        folder.newFolder("Cartoons");
        prefs.edit().putStringSet(BrowserSelection.ROOTS, Set.of(Uri.fromFile(folder.getRoot()).toString())).commit();
        CustomLibraryPage page = page("Little Ones");
        LibraryPagePanel.edit(host.get(), page, () -> {
        });
        settle();
        press("customise.folders");
        press("page.folder.add");
        View picker = ShadowDialog.getLatestDialog().getWindow().getDecorView();
        long until = System.currentTimeMillis() + 30_000;
        while (picker.findViewWithTag("files.row.first") == null && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            settle();
        }
        View use = picker.findFocus();
        assertNotNull(use);
        use.performClick();
        settle();
        List<CustomLibraryPage.Folder> folders = CustomLibraryPage.load(app, page.id).folders;
        assertEquals(1, folders.size());
        assertTrue(folders.get(0).address, folders.get(0).address.contains("Cartoons"));
        assertNotNull("the list is there again", shown("page.folder.add"));
    }

    @Test
    public void tagsAreTicked() throws Exception
    {
        Tag rainy = People.of(app).addTag("Rainy days", "Sun", 0);
        People.of(app).addTag("Christmas", "Christmas tree", 0);
        CustomLibraryPage page = page("Little Ones");
        LibraryPagePanel.edit(host.get(), page, () -> {
        });
        settle();
        press("customise.tags");
        press("page.tag:" + rainy.id);
        capture("library-pages-tags");
        assertEquals(Set.of(rainy.id), CustomLibraryPage.load(app, page.id).tags);
    }
}
