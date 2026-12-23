package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.people.People;
import com.archos.mediaprovider.ImportState;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Collections;
import java.util.List;

/** R331: Movies and TV Shows with nothing in them, as approved (LIBRARY.md › Empty pages; `library-pages/34`). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EmptyLibraryPagesTest
{
    private ActivityController<TopNavigationTest.Host> host;
    private PreviewPages pages;
    private TopNavigation navigation;

    @Before
    public void aLibraryThatIsSetUp()
    {
        Application app = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear()
            .putBoolean("supernova_onboarding_complete", true).commit();
        PreviewAsyncFixtures.offlineTransport();
        People.reread();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException none)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
    }

    @After
    public void close() throws Exception
    {
        if (host != null)
        {
            host.pause().stop().destroy();
        }
        PreviewAsyncFixtures.drain();
    }

    private void open(String tab)
    {
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        pages = new PreviewPages(host.get(), (holder, item) -> {
        });
        navigation = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
        host.get().setContentView(navigation);
        pages.setArtworkListener(navigation::setArtwork);
        pages.setDiscovery(new PreviewDiscovery());
        pages.setSnapshot(new PreviewLibraryLoader.Snapshot());
        pages.setFiles(List.of(new Box(Box.ID.FOLDERS, "Internal storage", 0)));
        View word = navigation.findViewWithTag("semantic:topnav." + tab);
        assertTrue(word.requestFocus());
        assertTrue(word.performClick());
        settle();
    }

    private void settle()
    {
        Review0157RenderTest.settle(navigation);
    }

    private void picture(String name) throws Exception
    {
        Review0157RenderTest.save(navigation, name);
    }

    private void says(String words)
    {
        assertNotNull(words, PreviewPagesTest.findText(pages, words));
    }

    /** Where the message's middle is, in thousandths of the screen's height. */
    private int middle()
    {
        View icon = ((android.view.ViewGroup) pages.findViewWithTag("library.empty")).getChildAt(0);
        View button = pages.findViewWithTag("library.empty.action");
        int[] top = new int[2];
        int[] foot = new int[2];
        icon.getLocationInWindow(top);
        button.getLocationInWindow(foot);
        return (top[1] + foot[1] + button.getHeight()) * 500 / navigation.getHeight();
    }

    @Test
    public void nothingAddedYet() throws Exception
    {
        open("movies");
        says("No movies yet");
        says("Add a folder, a drive or a network share and your movies will appear here.");
        assertNull("no toolbar", pages.findViewWithTag("control:0"));
        assertTrue("in the middle of the page: " + middle(), Math.abs(middle() - 520) < 25);
        picture("r331-1-no-movies-yet");
        View add = pages.findViewWithTag("library.empty.action");
        assertTrue(add.requestFocus());
        assertTrue(add.performClick());
        settle();
        assertNotNull("Set up already: Files", Review0157RenderTest.find(navigation, FilesPage.class));
    }

    @Test
    public void whileTheFirstScanLooks() throws Exception
    {
        ImportState.VIDEO.setState(ImportState.State.INITIAL_IMPORT);
        try
        {
            open("tv");
            says("Finding your TV shows");
            says("The first ones will appear here in a moment.");
            assertNull("nothing to press", pages.findViewWithTag("library.empty.action"));
            picture("r331-2-finding-your-tv-shows");
        }
        finally
        {
            ImportState.VIDEO.setState(ImportState.State.IDLE);
        }
    }

    @Test
    public void yourOwnPageBeforeItIsSetUp() throws Exception
    {
        open("movies");
        pages.configureCustomLibrary(new CustomLibraryPage(), () -> {
        });
        pages.setCustomUnset(true);
        settle();
        says("Make this page your own");
        says("Choose what it shows: a genre, a service, what you haven’t watched yet, anything you like. Give it a "
                 + "name and it takes the place of the + in the top bar.");
        says("More options for your library are in Files and Settings.");
        assertEquals("Customise page", ((android.widget.TextView) pages.findViewWithTag("library.empty.action"))
                         .getText().toString());
        picture("r331-3-make-this-page-your-own");
    }

    @Test
    public void everythingHiddenHasItsOwnIconAndNoButton() throws Exception
    {
        assertEquals(Collections.emptyList(), new PreviewLibraryLoader.Snapshot().hidden);
        EmptyPage hidden = new EmptyPage("Everything here is hidden by Me.", null, "people", null);
        android.widget.LinearLayout box = new android.widget.LinearLayout(RuntimeEnvironment.getApplication());
        hidden.draw(box, "Nothing on this page yet");
        PreviewIcon icon = (PreviewIcon) ((android.widget.ImageView) box.getChildAt(0)).getDrawable();
        java.lang.reflect.Field kind = PreviewIcon.class.getDeclaredField("kind");
        kind.setAccessible(true);
        assertEquals("people", kind.get(icon));
        assertEquals("the icon, the title and the reason", 3, box.getChildCount());
    }
}
