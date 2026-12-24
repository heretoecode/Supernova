package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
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

/** Your own library page over a real library (R363): what was just watched shows on it, and Back leaves it. */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class OwnPageFollowsTheLibraryTest
{
    private static final String LANTERN = "smb://nas/films/The Lantern Keeper (2001)/The Lantern Keeper.mkv";
    private static final String TIDE = "smb://nas/films/Slack Tide (2003)/Slack Tide.mkv";

    private Application app;
    private PeopleScreen page;

    @Before
    public void aPageOfUnwatchedFilms() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.cached = null;
        RealLibrary.empty();
        RealLibrary.folders("smb://nas/films");
        RealLibrary.film(LANTERN, "The Lantern Keeper", 501);
        RealLibrary.film(TIDE, "Slack Tide", 502);
        CustomLibraryPage own = new CustomLibraryPage();
        own.name = "Evenings";
        own.type = "movies";
        own.watched = "unwatched";
        assertTrue(own.save(app));
        page = new PeopleScreen(Robolectric.buildActivity(CustomLibraryActivity.class).setup().visible());
        page.waitFor(() -> page.count("Slack Tide") > 0);
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
    }

    private void watched(String path)
    {
        LibraryActions.markWatched(app, RealLibrary.read(path), true);
    }

    @Test
    public void whatWasWatchedElsewhereHasGoneWhenThePageIsBack() throws Exception
    {
        assertTrue(page.count("The Lantern Keeper") > 0);
        page.paused(true);
        watched(LANTERN);
        page.paused(false);
        page.waitFor(() -> page.count("The Lantern Keeper") == 0);
        assertTrue("the other one stays", page.count("Slack Tide") > 0);
    }

    /** Nothing has to be left and come back to. */
    @Test
    public void aChangeInTheLibraryShowsWhileThePageIsOpen() throws Exception
    {
        watched(TIDE);
        page.waitFor(() -> page.count("Slack Tide") == 0);
        assertTrue(page.count("The Lantern Keeper") > 0);
    }

    @Test
    public void backLeavesThePage()
    {
        page.activity().onBackPressed();
        assertTrue(page.activity().isFinishing());
        assertEquals("nothing on top of it", false, page.dialogShowing());
    }
}
