package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R19 (owner, 6 Dec 03:34): TV Shows › long press › Delete all episode files › confirm closed the app. The warning's
 * file check ran on a background thread and built NOVA's EpisodesLoader there, which needs a main-thread handler
 * ("Can't create handler inside thread … Looper.prepare()"). It now reads the episodes with a plain query.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class R19DeleteEpisodesTest
{
    @Test
    public void theWarningCheckRunsOnABackgroundThreadWithoutACrash() throws InterruptedException
    {
        Context context = RuntimeEnvironment.getApplication();
        Tvshow show = new Tvshow(100, "Fixture Series", null, 1, 4, 0, "/fixture/tv");
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        AtomicReference<List<DeleteWarning.File>> files = new AtomicReference<>();
        Thread check = new Thread(() -> {
            try
            {
                files.set(LibraryActions.warningFiles(context, show));
            }
            catch (Throwable failure)
            {
                thrown.set(failure);
            }
        }, "delete-warning-files");
        check.start();
        check.join(10_000);
        assertNull("The warning check threw on a background thread: " + thrown.get(), thrown.get());
        assertTrue("The check returned its list", files.get() != null);
    }

    @Test
    public void theDeletePathBuildsNoScreenLoader() throws IOException
    {
        for (String name : new String[] {"src/main/java/com/archos/mediacenter/video/leanback/LibraryActions.java",
                                         "src/main/java/com/archos/mediacenter/video/leanback/search/"
                                             + "SearchShowEpisodes.java"})
        {
            String text = Files.readString(Path.of(name));
            assertFalse(name + " builds a screen loader", text.matches("(?s).*new [\\w.]*Loader\\(.*"));
        }
    }

    @Test
    public void aFailureIsAPlainMessage()
    {
        assertEquals("Couldn't delete: Permission denied. Nothing was removed.",
                     LibraryActions.couldNotDelete(new RuntimeException("Permission denied")));
        assertEquals("Couldn't delete: something went wrong. Nothing was removed.",
                     LibraryActions.couldNotDelete(new RuntimeException()));
    }
}
