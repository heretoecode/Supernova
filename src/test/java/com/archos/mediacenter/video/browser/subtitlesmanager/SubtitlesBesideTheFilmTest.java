package com.archos.mediacenter.video.browser.subtitlesmanager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.utils.MediaUtils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/** Before a film plays, the subtitles in its Subs folder are copied to this device, with the film's name in front. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 34)
public class SubtitlesBesideTheFilmTest
{
    @Rule public final TemporaryFolder folder = new TemporaryFolder();
    private File beside;
    private File here;

    @Before public void aFilmWithSubtitles() throws Exception
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        write(new File(folder.getRoot(), "Quiet Harbour.mkv"), "film");
        beside = folder.newFolder("Subs");
        here = MediaUtils.getSubsDir(RuntimeEnvironment.getApplication());
    }

    @Test public void theyArriveWithTheFilmsNameInFront() throws Exception
    {
        write(new File(beside, "en.srt"), "English");
        write(new File(beside, "fr.srt"), "Français");
        write(new File(here, "Quiet Harbour.en.srt"), "An older and much longer file");
        Told told = prepare();
        assertEquals(List.of("done"), told.answers);
        assertEquals("English", read(new File(here, "Quiet Harbour.en.srt")));
        assertEquals("Français", read(new File(here, "Quiet Harbour.fr.srt")));
        assertEquals("the originals stay", "Français", read(new File(beside, "fr.srt")));
        assertEquals(2, SubtitleManager.getPreFetchedListOfSubs().size());
    }

    /** R291: the first one that couldn't be copied stopped the others, and the wait for them never ended. */
    @Test public void onesThatCannotBeCopiedDoNotKeepTheOthersAway() throws Exception
    {
        for (String language : new String[] {"de", "en", "es", "fr"})
        {
            write(new File(beside, language + ".srt"), language);
        }
        blocked("de");
        blocked("es");
        Told told = prepare();
        assertEquals(List.of("done"), told.answers);
        assertEquals("en", read(new File(here, "Quiet Harbour.en.srt")));
        assertEquals("fr", read(new File(here, "Quiet Harbour.fr.srt")));
        assertEquals(2, SubtitleManager.getPreFetchedListOfSubs().size());
    }

    @Test public void aFilmWithoutSubtitlesSaysSo() throws Exception
    {
        assertEquals(List.of("none", "done"), prepare().answers);
    }

    /** Something else already stands where this subtitle would go, so it can't be written. */
    private void blocked(String language) throws IOException
    {
        File inTheWay = new File(here, "Quiet Harbour." + language + ".srt");
        assertTrue(inTheWay.mkdirs());
        write(new File(inTheWay, "x"), "x");
    }

    private Told prepare() throws Exception
    {
        Told told = new Told();
        Uri film = Uri.fromFile(new File(folder.getRoot(), "Quiet Harbour.mkv"));
        new SubtitleManager(RuntimeEnvironment.getApplication(), told)
            .preFetchHTTPSubtitlesAndPrepareUpnpSubs(film, film);
        long end = System.nanoTime() + 60_000_000_000L;
        while (!told.answers.contains("done") && System.nanoTime() < end)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(5);
        }
        return told;
    }

    private static void write(File file, String words) throws IOException
    {
        Files.write(file.toPath(), words.getBytes(StandardCharsets.UTF_8));
    }

    private static String read(File file) throws IOException
    {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    private static final class Told implements SubtitleManager.Listener
    {
        final List<String> answers = new ArrayList<>();

        @Override public void onAbort()
        {
            answers.add("stopped");
        }

        @Override public void onError(Uri uri, Exception why)
        {
            answers.add("failed");
        }

        @Override public void onSuccess(Uri uri)
        {
            answers.add("done");
        }

        @Override public void onNoSubtitlesFound(Uri uri)
        {
            answers.add("none");
        }
    }
}
