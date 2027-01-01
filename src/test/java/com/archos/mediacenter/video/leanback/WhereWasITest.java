package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.leanback.details.PreviewSeasonActivity;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity;
import com.archos.mediacenter.video.leanback.search.VideoSearchActivity;
import com.archos.mediacenter.video.leanback.settings.SettingsActivity;
import com.archos.mediacenter.video.people.People;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.util.List;

/**
 * RULES §16 Reopening (owner, 4 Dec): left more than 30 minutes ago, however it was left, Supernova opens on Home;
 * within 30 minutes it returns where it was left, the remote where it stood. Android ends an app in the background
 * and later brings its pages back one by one: that is the coming back meant here.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class WhereWasITest
{
    private static final long MINUTE = 60_000;
    private static final List<Class<? extends Activity>> PAGES =
        List.of(SettingsActivity.class, VideoSearchActivity.class, FixMatchActivity.class, CustomLibraryActivity.class,
                PreviewSeasonActivity.class);

    private Application app;
    private PeopleScreen page;

    @Before
    public void aLibrary()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.cached = null;
        RealLibrary.empty();
        RealLibrary.folders("smb://nas/tv");
        RealLibrary.episode("smb://nas/tv/Greenwood/Greenwood S01E01.mkv", "Greenwood", 700, 1, 1);
        ReflectionHelpers.setStaticField(CustomApplication.class, "isForeground", false);
        while (Shadows.shadowOf(app).getNextStartedActivity() != null)
        {
            // What an earlier test opened.
        }
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
        else
        {
            PreviewAsyncFixtures.drain();
        }
    }

    private void left(long minutesAgo)
    {
        ReopenMemory.left(app, System.currentTimeMillis() - minutesAgo * MINUTE);
    }

    /** The page as Android makes it again after it ended the app, or a page behind the one in front. */
    private Activity broughtBack(Class<? extends Activity> activity)
    {
        long show = RealLibrary.show("smb://nas/tv/Greenwood/Greenwood S01E01.mkv");
        Intent intent = new Intent(app, activity).putExtra("show", show).putExtra("season", 1)
            .putExtra(FixMatchActivity.EXTRA_TVSHOW_ID, show).putExtra(FixMatchActivity.EXTRA_TVSHOW_NAME, "Greenwood");
        return Robolectric.buildActivity(activity, intent).create(new Bundle()).get();
    }

    @Test
    public void brokenOffHoursAgoEveryPageGivesWayToHome()
    {
        for (Class<? extends Activity> each : PAGES)
        {
            left(40);
            Activity brought = broughtBack(each);
            assertTrue(each.getSimpleName() + " closes", brought.isFinishing());
            Intent opened = Shadows.shadowOf(app).getNextStartedActivity();
            assertEquals(MainActivityLeanback.class.getName(), opened.getComponent().getClassName());
            int fresh = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK;
            assertEquals("nothing of before is left behind it", fresh, opened.getFlags() & fresh);
        }
    }

    @Test
    public void aFewMinutesAgoEveryPageIsWhereItWas()
    {
        for (Class<? extends Activity> each : PAGES)
        {
            left(10);
            assertFalse(each.getSimpleName(), broughtBack(each).isFinishing());
        }
        assertNull(Shadows.shadowOf(app).getNextStartedActivity());
    }

    /** Going back to a page that Android had let go meanwhile is no coming back to Supernova. */
    @Test
    public void withinSupernovaNoPageIsSentHome()
    {
        left(40);
        ReflectionHelpers.setStaticField(CustomApplication.class, "isForeground", true);
        assertFalse(broughtBack(SettingsActivity.class).isFinishing());
    }

    private void start() throws Exception
    {
        page = new PeopleScreen(Robolectric.buildActivity(MainActivityLeanback.class).setup().visible());
        page.waitFor(() -> page.find("semantic:topnav.home") != null && page.focused() != null);
        // Until the library is read the start-up picture hides the page, and the remote isn't where it is going yet.
        page.waitFor(() -> !startingUp(page.activity().getWindow().getDecorView()));
        page.pass(1000);
    }

    /** The picture laid over the page; the window behind it all keeps one of its own. */
    private static boolean startingUp(View view)
    {
        boolean found = view != view.getRootView() && view.getBackground() instanceof PreviewStartupSurface;
        for (int n = 0; !found && view instanceof ViewGroup && n < ((ViewGroup) view).getChildCount(); n++)
        {
            found = startingUp(((ViewGroup) view).getChildAt(n));
        }
        return found;
    }

    /** What Files is on, and its rows. */
    private FilesPage files(View view)
    {
        return in(view, FilesPage.class);
    }

    private PreviewPages pages(View view)
    {
        return in(view, PreviewPages.class);
    }

    private static <T extends View> T in(View view, Class<T> kind)
    {
        if (kind.isInstance(view))
        {
            return kind.cast(view);
        }
        for (int n = 0; view instanceof ViewGroup && n < ((ViewGroup) view).getChildCount(); n++)
        {
            T found = in(((ViewGroup) view).getChildAt(n), kind);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    @Test
    public void filesReopensOnItsTab() throws Exception
    {
        ReopenMemory.save(app, new ReopenMemory.Place(3, "files", null, 1, FilesPage.LIBRARY_CARE));
        left(10);
        start();
        FilesPage files = files(page.activity().getWindow().getDecorView());
        assertEquals(FilesPage.LIBRARY_CARE, files.openTab());
        assertEquals("the second row", 1, files.openRow());
        assertTrue("the remote is on the page: " + page.focused(), files.hasFocus());
    }

    /** #399: a tab of figures alone, where the remote can only stand on its word, opened This Device. */
    @Test
    public void filesReopensOnYourLibrary() throws Exception
    {
        ReopenMemory.save(app, new ReopenMemory.Place(3, "files", null, 0, FilesPage.YOUR_LIBRARY));
        left(10);
        start();
        FilesPage files = files(page.activity().getWindow().getDecorView());
        assertEquals(FilesPage.YOUR_LIBRARY, files.openTab());
        assertTrue("the remote is on the page: " + page.focused(), files.hasFocus());
    }

    /** The remote on a film a few rows down: on that film again, whatever the page shows first. */
    @Test
    public void moviesReopensOnItsFilm() throws Exception
    {
        RealLibrary.folders("smb://nas/tv", "smb://nas/films");
        for (int number = 10; number < 60; number++)
        {
            RealLibrary.film("smb://nas/films/Film " + number + ".mkv", "Film " + number, number);
        }
        // Entered over several seconds on a busy machine, they would stand in another order: one moment for them all
        RealLibrary.addedAt(System.currentTimeMillis() / 1000);
        // Android would say so; without it a read begun by the test before, half way through these, was good enough.
        LibraryChanges.changed();
        start();
        page.press("semantic:topnav.movies");
        page.waitFor(() -> page.find("v" + RealLibrary.number("smb://nas/films/Film 10.mkv", "_id")) != null);
        page.pass(1000);
        page.remote(KeyEvent.KEYCODE_DPAD_DOWN);
        page.remote(KeyEvent.KEYCODE_DPAD_DOWN);
        page.remote(KeyEvent.KEYCODE_DPAD_RIGHT);
        page.remote(KeyEvent.KEYCODE_DPAD_RIGHT);
        page.pass(1000);
        String film = page.focused();
        System.out.println("WAS " + film);
        ReopenMemory.save(app, pages(page.activity().getWindow().getDecorView()).reopenPlace());
        ReflectionHelpers.callStaticMethod(LibraryCopy.class, "write",
                                           ReflectionHelpers.ClassParameter.from(android.content.Context.class, app));
        page.close();
        PreviewLibraryLoader.cached = null;
        left(10);
        start();
        assertEquals(film, page.focused());
    }

    /** Left with the remote in the bar: on the page's own word again, not on whoever's button stands first there. */
    @Test
    public void leftInTheBarItIsOnThatPagesWord() throws Exception
    {
        ReopenMemory.save(app, new ReopenMemory.Place(1, null, null, 0, 0));
        left(10);
        start();
        assertEquals("semantic:topnav.movies", page.focused());
    }
}
