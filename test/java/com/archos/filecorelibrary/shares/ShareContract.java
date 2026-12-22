package com.archos.filecorelibrary.shares;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.net.Uri;
import android.os.Looper;
import androidx.test.core.app.ApplicationProvider;
import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileEditorFactory;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.ListingEngine;
import com.archos.filecorelibrary.ListingEngine.SortOrder;
import com.archos.filecorelibrary.ListingEngineFactory;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.MetaFile2Factory;
import com.archos.filecorelibrary.RawListerFactory;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase.Credential;
import com.archos.filecorelibrary.sftp.SftpHostTrust;
import com.archos.filecorelibrary.smbj.SmbjUtils;
import com.archos.filecorelibrary.sshj.SshjUtils;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.robolectric.Shadows;

/**
 * What the library, Files and the player ask of a share, the same for every kind (0.160.5, coverage). Each kind serves
 * a made-up folder from a small server of its own, on this machine, and has to pass all of it.
 */
public abstract class ShareContract
{
    static final String USER = "anna";
    static final String PASSWORD = "harbour";
    /** Spaces, brackets, accents and the characters an address gives a meaning of its own. */
    static final String ODD = (accents() ? "Crème" : "Creme") + " & Sugar [2024] #1 100% + more.mkv";
    @Rule public final TemporaryFolder folder = new TemporaryFolder();
    Context context;
    File films;
    private byte[] film;
    private Uri root;

    /** Starts serving the folder and says where; the share asks for USER and PASSWORD unless the kind has none. */
    abstract Uri serve(File folder) throws Exception;

    abstract void stop() throws Exception;

    boolean asksForAPassword()
    {
        return true;
    }

    @Before public void aShareWithThreeFilms() throws Exception
    {
        context = ApplicationProvider.getApplicationContext();
        ArchosUtils.setGlobalContext(context);
        SmbjUtils.getInstance(context);
        SshjUtils.getInstance(context);
        SftpHostTrust.initialise(context);
        films = folder.newFolder("served", "Films");
        film = new byte[300_000];
        for (int i = 0; i < film.length; i++)
        {
            film[i] = (byte)(i * 31 + i / 256);
        }
        write("Anchor.mkv", film);
        write("Breakwater.mkv", Arrays.copyOf(film, 1000));
        write("Breakwater.srt", "1".getBytes(StandardCharsets.UTF_8));
        write(".hidden.mkv", new byte[10]);
        write(ODD, Arrays.copyOf(film, 5000));
        assertTrue(new File(films, "Series 2").mkdir());
        assertTrue(new File(films, "Series 1").mkdir());
        root = serve(films.getParentFile());
        logIn(PASSWORD);
    }

    @After public void close() throws Exception
    {
        stop();
    }

    @Test public void aFolderListsWhatIsInIt() throws Exception
    {
        List<MetaFile2> found = RawListerFactory.getRawListerForUrl(at("Films")).getFileList();
        TreeSet<String> names = new TreeSet<>();
        for (MetaFile2 file : found)
        {
            names.add(file.getName());
            File real = new File(films, file.getName());
            assertEquals(file.getName(), real.isDirectory(), file.isDirectory());
            if (real.isFile())
            {
                assertEquals(file.getName(), real.length(), file.length());
            }
        }
        assertEquals(new TreeSet<>(List.of("Anchor.mkv", "Breakwater.mkv", "Breakwater.srt", ".hidden.mkv", ODD,
                                           "Series 1", "Series 2")),
                     names);
    }

    @Test public void filesShowsFoldersFirstAndLeavesOutHiddenOnes() throws Exception
    {
        assertEquals(List.of("Series 1", "Series 2", "Anchor.mkv", "Breakwater.mkv", "Breakwater.srt", ODD),
                     shown(SortOrder.SORT_BY_NAME_ASC, "Films").names);
        assertEquals(List.of("Series 2", "Series 1", ODD, "Breakwater.srt", "Breakwater.mkv", "Anchor.mkv"),
                     shown(SortOrder.SORT_BY_NAME_DESC, "Films").names);
        assertEquals(List.of("Breakwater.srt", "Breakwater.mkv", ODD, "Anchor.mkv"),
                     shown(SortOrder.SORT_BY_SIZE_ASC, "Films").names.subList(0, 4));
        assertEquals("Anchor.mkv", shown(SortOrder.SORT_BY_SIZE_DESC, "Films").names.get(0));
        assertEquals(6, shown(SortOrder.SORT_BY_DATE_DESC, "Films").names.size());
        assertEquals(6, shown(SortOrder.SORT_BY_URI_ASC, "Films").names.size());
    }

    @Test public void onlyTheKindsAskedForAreShown() throws Exception
    {
        Shown videos = new Shown();
        ListingEngine engine = engine("Films", videos, SortOrder.SORT_BY_NAME_ASC);
        engine.setFilter(new String[] {"video/"}, new String[] {"iso"});
        videos.wait(engine);
        assertEquals(List.of("Series 1", "Series 2", "Anchor.mkv", "Breakwater.mkv", ODD), videos.names);
    }

    /** A folder that has gone must never show, or be scanned as, what is in another one. */
    @Test public void aFolderThatHasGoneIsAnErrorNotAnotherFolder() throws Exception
    {
        Shown shown = shown(SortOrder.SORT_BY_NAME_ASC, "Gone");
        assertNull("listed " + shown.names, shown.names);
        assertNotNull(shown.error);
        List<MetaFile2> found;
        try
        {
            found = RawListerFactory.getRawListerForUrl(at("Gone")).getFileList();
        }
        catch (Exception expected)
        {
            return;
        }
        assertNull("a scan was told it holds " + found, found);
    }

    @Test public void aFileIsReadWholeAndFromTheMiddle() throws Exception
    {
        assertArrayEquals(film, read(editor("Films", "Anchor.mkv").getInputStream()));
        assertArrayEquals(Arrays.copyOfRange(film, 123_457, film.length),
                          read(editor("Films", "Anchor.mkv").getInputStream(123_457)));
        assertArrayEquals(Arrays.copyOf(film, 5000), read(editor("Films", ODD).getInputStream(0)));
    }

    /** The player seeks by leaving one read half-way and starting another. */
    @Test public void readsLeftHalfWayDoNotStopTheNext() throws Exception
    {
        for (int seek = 0; seek < 6; seek++)
        {
            int from = seek * 40_000;
            try (InputStream in = editor("Films", "Anchor.mkv").getInputStream(from))
            {
                assertEquals(film[from], (byte)in.read());
            }
        }
        assertArrayEquals(film, read(editor("Films", "Anchor.mkv").getInputStream(0)));
    }

    @Test public void aFilesOwnFactsAreRight() throws Exception
    {
        for (String name : List.of("Anchor.mkv", ODD))
        {
            MetaFile2 file = MetaFile2Factory.getMetaFileForUrl(at("Films", name));
            assertEquals(new File(films, name).length(), file.length());
            assertTrue(file.isFile());
            assertFalse(file.isDirectory());
            assertTrue(editor("Films", name).exists());
        }
    }

    /** A scan starts by asking about the folder it was given, whatever that folder holds. */
    @Test public void aFoldersOwnFactsAreRight() throws Exception
    {
        write("Series 1/The only one.mkv", new byte[20]);
        for (Uri folder : List.of(at(), at("Films"), at("Films", "Series 1"), at("Films", "Series 2")))
        {
            MetaFile2 found = MetaFile2Factory.getMetaFileForUrl(folder);
            assertNotNull("nothing known of " + folder, found);
            assertTrue(folder + " is a folder", found.isDirectory());
            assertFalse(folder + " is not a file", found.isFile());
            assertEquals(folder.getPath(), found.getUri().getPath());
        }
    }

    @Test public void whatIsNotThereIsNotFound() throws Exception
    {
        assertFalse(editor("Films", "Gone.mkv").exists());
        MetaFile2 found;
        try
        {
            found = MetaFile2Factory.getMetaFileForUrl(at("Films", "Gone.mkv"));
        }
        catch (Exception expected)
        {
            return;
        }
        assertTrue("found " + found, found == null || !found.isFile() && !found.isDirectory());
    }

    @Test public void aFileIsWrittenRenamedMovedAndDeleted() throws Exception
    {
        byte[] words = "1\n00:00:01,000 --> 00:00:02,000\nÀ demain\n".getBytes(StandardCharsets.UTF_8);
        try (OutputStream out = editor("Films", "Anchor.en.srt").getOutputStream())
        {
            out.write(words);
        }
        assertArrayEquals(words, Files.readAllBytes(new File(films, "Anchor.en.srt").toPath()));
        assertTrue(editor("Films", "Anchor.en.srt").rename("Anchor.fr.srt"));
        assertFalse(new File(films, "Anchor.en.srt").exists());
        assertTrue(new File(films, "Anchor.fr.srt").exists());
        assertTrue(editor("Films", "New folder").mkdir());
        assertTrue(new File(films, "New folder").isDirectory());
        if (editor("Films", "Anchor.fr.srt").move(at("Films", "New folder", "Moved.srt")))
        {
            assertArrayEquals(words, Files.readAllBytes(new File(films, "New folder/Moved.srt").toPath()));
        }
        else
        {
            assertTrue("a move that didn't happen leaves the file", new File(films, "Anchor.fr.srt").exists());
        }
        editor("Films", "Breakwater.srt").delete();
        assertFalse(new File(films, "Breakwater.srt").exists());
        assertEquals("nothing else went", 300_000, new File(films, "Anchor.mkv").length());
    }

    @Test public void aFileIsCopiedToThisDevice() throws Exception
    {
        File copy = new File(folder.getRoot(), "copy.mkv");
        assertTrue(editor("Films", "Anchor.mkv").copyFileTo(Uri.fromFile(copy), context));
        assertArrayEquals(film, Files.readAllBytes(copy.toPath()));
    }

    @Test public void aWrongPasswordIsAskedForAgain() throws Exception
    {
        if (!asksForAPassword())
        {
            return;
        }
        logIn("wrong");
        Shown shown = shown(SortOrder.SORT_BY_NAME_ASC, "Films");
        assertNull(shown.names);
        assertTrue("it said " + shown.error, shown.asked);
        try
        {
            RawListerFactory.getRawListerForUrl(at("Films")).getFileList();
            fail("listed without the password");
        }
        catch (Exception expected)
        {
            assertFalse(editor("Films", "Anchor.mkv").rename("Taken.mkv"));
        }
    }

    /** A computer set to plain English letters can't make a file with an accent in its name. */
    private static boolean accents()
    {
        String letters = System.getProperty("sun.jnu.encoding", "UTF-8");
        return Charset.forName(letters).newEncoder().canEncode('è');
    }

    Uri at(String... names)
    {
        Uri at = root;
        for (String name : names)
        {
            at = FileUtils.buildChildUri(at, name);
        }
        return at;
    }

    FileEditor editor(String... names)
    {
        return FileEditorFactory.getFileEditorForUrl(at(names), context);
    }

    void logIn(String password)
    {
        if (asksForAPassword())
        {
            NetworkCredentialsDatabase.getInstance().addCredential(
                new Credential(USER, password, root.toString(), "", true));
        }
    }

    static byte[] read(InputStream stream) throws Exception
    {
        try (InputStream in = stream)
        {
            return in.readAllBytes();
        }
    }

    private void write(String name, byte[] bytes) throws Exception
    {
        try (OutputStream out = new FileOutputStream(new File(films, name)))
        {
            out.write(bytes);
        }
    }

    private Shown shown(SortOrder order, String... names) throws Exception
    {
        Shown shown = new Shown();
        shown.wait(engine(names[0], shown, order));
        return shown;
    }

    private ListingEngine engine(String name, Shown shown, SortOrder order)
    {
        ListingEngine engine = ListingEngineFactory.getListingEngineForUrl(context, at(name));
        engine.setListener(shown);
        engine.setSortOrder(order);
        engine.setListingTimeOut(60_000);
        return engine;
    }

    /** What the Files page is told. */
    private static final class Shown implements ListingEngine.Listener
    {
        List<String> names;
        ListingEngine.ErrorEnum error;
        boolean asked;
        private boolean started;
        private boolean ended;

        void wait(ListingEngine engine) throws Exception
        {
            engine.start();
            long until = System.nanoTime() + 60_000_000_000L;
            while (!ended && error == null && !asked && System.nanoTime() < until)
            {
                Shadows.shadowOf(Looper.getMainLooper()).idle();
                Thread.sleep(5);
            }
            assertTrue("never said it had started", started);
            assertTrue("never said it had finished", ended || error != null || asked);
        }

        @Override public void onListingStart()
        {
            started = true;
        }

        @Override public void onListingUpdate(List<? extends MetaFile2> files)
        {
            names = new ArrayList<>();
            for (MetaFile2 file : files)
            {
                names.add(file.getName());
            }
        }

        @Override public void onListingEnd()
        {
            ended = true;
        }

        @Override public void onListingTimeOut()
        {
            fail("timed out");
        }

        @Override public void onCredentialRequired(Exception why)
        {
            asked = true;
        }

        @Override public void onListingFatalError(Exception why, ListingEngine.ErrorEnum code)
        {
            error = code;
        }

        @Override public void onListingFileInfoUpdate(Uri uri, MetaFile2 file)
        {
        }
    }
}
