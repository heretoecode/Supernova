package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import android.app.Application;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R19 (owner, 6 Dec 03:34): TV Shows › long press › Delete all episode files › confirm closed the app. The warning's
 * file check ran on a background thread and built NOVA's EpisodesLoader there, which needs a main-thread handler
 * ("Can't create handler inside thread … Looper.prepare()"). It now reads the episodes with a plain query.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R19DeleteEpisodesTest
{
    @Test
    public void theWarningCheckRunsOnABackgroundThreadWithoutACrash() throws Exception
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        PeopleScreen.ready();
        RealLibrary.empty();
        String file = "smb://nas/tv/Fixture Series/Fixture Series S01E04.mkv";
        RealLibrary.episode(file, "Fixture Series", 100, 1, 4);
        PeopleScreen page = new PeopleScreen("tv");
        try
        {
            Tvshow show = new Tvshow(RealLibrary.show(file), "Fixture Series", null, 1, 1, 0, file);
            Deletion.of(page.activity(), show, "Fixture Series");
            page.waitFor(() -> page.find("delete.warning") != null);
            assertNotNull(page.text("Delete Fixture Series?"));
            assertNotNull(page.text("S1 E4 · Part 4"));
        }
        finally
        {
            page.close();
        }
    }

    @Test
    public void theDeletePathBuildsNoScreenLoader() throws IOException
    {
        for (String name : new String[] {"Deletion.java", "StrayEpisodes.java", "search/SearchShowEpisodes.java"})
        {
            String text = Files.readString(Path.of("src/main/java/com/archos/mediacenter/video/leanback", name));
            assertFalse(name + " builds a screen loader", text.matches("(?s).*new [\\w.]*Loader\\(.*"));
        }
    }

    @Test
    public void aFailureIsAPlainMessage()
    {
        assertEquals("Couldn't delete: Permission denied. Nothing was removed.",
                     Deletion.couldNotDelete(new RuntimeException("Permission denied")));
        assertEquals("Couldn't delete: something went wrong. Nothing was removed.",
                     Deletion.couldNotDelete(new RuntimeException()));
    }
}
