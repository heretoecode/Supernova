package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertNotNull;

import android.app.Application;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.player.PlayerActivity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.List;

/** R369: a setting without a row in Settings does nothing: nobody could switch it off again. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class RetiredSettingsTest
{
    private static final String SEEN = "smb://nas/films/The Far Shore (2003).mkv";
    private static final String OTHER = "smb://nas/films/The Salt Road (2005).mkv";
    private static final long LENGTH_MS = 6_000_000;

    private Application app;
    private PeopleScreen page;

    @Before
    public void anEmptyLibrary()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        RealLibrary.empty();
    }

    @After
    public void close() throws Exception
    {
        page.close();
    }

    private static Entry entry(Video film)
    {
        return new Entry(film, System.currentTimeMillis() / 1000, 0, "Drama");
    }

    /** "Hide watched titles", switched on in a version that still had the row. */
    @Test
    public void whatWasWatchedStaysOnThePage()
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean("hide_watched", true).commit();
        RealLibrary.film(SEEN, "The Far Shore", 101);
        RealLibrary.stopped(SEEN, LENGTH_MS, PlayerActivity.LAST_POSITION_END);
        Video other = RealLibrary.film(OTHER, "The Salt Road", 102);
        page = new PeopleScreen("movies", PreviewLibraryLoader.build(
            List.of(entry(RealLibrary.read(SEEN)), entry(other)), List.of()));
        assertNotNull(Review0158Fixture.byDescription(page.pages, "The Salt Road"));
        assertNotNull(Review0158Fixture.byDescription(page.pages, "The Far Shore"));
    }
}
