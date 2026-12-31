package com.archos.filecorelibrary.shares;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;
import android.net.Uri;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.MetaFile2Factory;
import com.archos.filecorelibrary.RawListerFactory;
import com.archos.filecorelibrary.ServerAnswer;
import com.archos.filecorelibrary.connections.DraftConnectionTest;
import com.archos.filecorelibrary.sshj.SshjUtils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.apache.sshd.common.file.virtualfs.VirtualFileSystemFactory;
import org.apache.sshd.server.SshServer;
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider;
import org.apache.sshd.server.session.ServerSession;
import org.apache.sshd.sftp.server.SftpEventListener;
import org.apache.sshd.sftp.server.SftpFileSystemAccessor;
import org.apache.sshd.sftp.server.SftpSubsystemFactory;
import org.apache.sshd.sftp.server.SftpSubsystemProxy;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** SFTP, from a real SSH server run by the test. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class SftpShareTest extends ShareContract
{
    private static final String NOT_FOLLOWED = "Not for this account.mkv";

    private SshServer server;
    /** While it is on, the server lets nobody take anything away. */
    private volatile boolean keepsAll;

    @Override Uri serve(File folder) throws Exception
    {
        System.setProperty("user.home", folder.getParent());
        server = SshServer.setUpDefaultServer();
        server.setHost("127.0.0.1");
        server.setPort(0);
        server.setKeyPairProvider(new SimpleGeneratorHostKeyProvider());
        server.setPasswordAuthenticator((user, password, session) -> USER.equals(user) && PASSWORD.equals(password));
        SftpSubsystemFactory sftp = new SftpSubsystemFactory();
        sftp.addSftpEventListener(new SftpEventListener()
        {
            @Override public void removing(ServerSession session, Path path, boolean folder) throws IOException
            {
                if (keepsAll)
                {
                    throw new AccessDeniedException(path.toString());
                }
            }
        });
        sftp.setFileSystemAccessor(new SftpFileSystemAccessor()
        {
            @Override public NavigableMap<String, Object> resolveReportedFileAttributes(SftpSubsystemProxy asked,
                    Path path, int flags, NavigableMap<String, Object> found, LinkOption... how) throws IOException
            {
                if (path.endsWith(NOT_FOLLOWED) && !List.of(how).contains(LinkOption.NOFOLLOW_LINKS))
                {
                    throw new AccessDeniedException(path.toString());
                }
                return found;
            }
        });
        server.setSubsystemFactories(List.of(sftp));
        server.setFileSystemFactory(new VirtualFileSystemFactory(folder.toPath()));
        server.start();
        return Uri.parse(scheme() + "://127.0.0.1:" + server.getPort());
    }

    String scheme()
    {
        return "sftp";
    }

    @Override void stop() throws Exception
    {
        server.stop(true);
    }

    /** 0.162.1 (#326): Test connection counts the videos in the folders below, on a real SFTP server. */
    @Test public void testConnectionCountsAllTheWayDown() throws Exception
    {
        File season = new File(films, "Below/Season 1");
        assertTrue(season.mkdirs());
        int before = tested().videos;
        for (String name : List.of("S1E1.mkv", "S1E2.mkv", "S1E1.srt"))
        {
            Files.write(new File(season, name).toPath(), name.getBytes(StandardCharsets.UTF_8));
        }
        DraftConnectionTest.Result after = tested();
        assertTrue(after.reason, after.succeeded());
        assertTrue(after.whole);
        assertEquals(before + 2, after.videos);
    }

    private DraftConnectionTest.Result tested() throws Exception
    {
        ArrayBlockingQueue<DraftConnectionTest.Result> answers = new ArrayBlockingQueue<>(1);
        try (DraftConnectionTest.Draft draft = new DraftConnectionTest.Draft(
                 DraftConnectionTest.Type.SFTP, "127.0.0.1", server.getPort(), "/", USER, PASSWORD.toCharArray()))
        {
            DraftConnectionTest.start(RuntimeEnvironment.getApplication(), draft, Runnable::run, answers::add);
            return answers.poll(60, TimeUnit.SECONDS);
        }
    }

    /** Such a server allows * and ? and \\ in a name: they are letters there, never "anything goes" (0.161.1). */
    private void filesWithStarsInTheirNames() throws Exception
    {
        for (String name : List.of("M*A*S*H 1.mkv", "MASH 1.mkv", "Who Sailed?.mkv", "Who Sailed!.mkv",
                                   "Back\\slash.mkv", "Backslash.mkv"))
        {
            Files.write(new File(films, name).toPath(), name.getBytes(StandardCharsets.UTF_8));
        }
    }

    @Test public void aServerThatKeepsItsFilesSaysSo() throws Exception
    {
        keepsAll = true;
        try
        {
            editor("Films", "Anchor.mkv").delete();
            fail("it said that the film had gone");
        }
        catch (Exception refused)
        {
            assertEquals(ServerAnswer.REFUSED, ServerAnswer.of(refused));
            assertFalse(ServerAnswer.unreached(refused));
        }
        assertTrue(new File(films, "Anchor.mkv").exists());
        keepsAll = false;
        assertTrue(editor("Films", "Anchor.mkv").delete());
        try
        {
            editor("Films", "Anchor.mkv").delete();
            fail("it said that the film had gone just now");
        }
        catch (Exception gone)
        {
            assertEquals(ServerAnswer.GONE, ServerAnswer.of(gone));
        }
    }

    @Test public void aStarInANameIsOnlyAStar() throws Exception
    {
        filesWithStarsInTheirNames();
        for (String name : List.of("M*A*S*H 1.mkv", "Who Sailed?.mkv", "Back\\slash.mkv"))
        {
            assertArrayEquals(name.getBytes(StandardCharsets.UTF_8), read(editor("Films", name).getInputStream()));
            assertEquals(name.length(), MetaFile2Factory.getMetaFileForUrl(at("Films", name)).length());
            assertTrue(name, editor("Films", name).exists());
        }
    }

    @Test public void deletingANameWithAStarTakesThatFileAlone() throws Exception
    {
        filesWithStarsInTheirNames();
        for (String name : List.of("M*A*S*H 1.mkv", "Who Sailed?.mkv", "Back\\slash.mkv"))
        {
            editor("Films", name).delete();
        }
        TreeSet<String> left = new TreeSet<>(List.of(films.list((folder, name) -> name.matches("[MWB].*[HhD!?].*"))));
        assertEquals(new TreeSet<>(List.of("MASH 1.mkv", "Who Sailed!.mkv", "Backslash.mkv")), left);
    }

    /** A scan and Files look into such a folder like into any other. */
    @Test public void aFolderWithAQuestionMarkListsWhatIsInIt() throws Exception
    {
        File folder = new File(films, "Who Sailed?");
        assertTrue(folder.mkdir());
        Files.write(new File(folder, "Episode 1.mkv").toPath(), new byte[7]);
        List<MetaFile2> found = RawListerFactory.getRawListerForUrl(at("Films", "Who Sailed?")).getFileList();
        assertEquals(1, found.size());
        assertEquals("Episode 1.mkv", found.get(0).getName());
        assertEquals(List.of("Episode 1.mkv"), listed("Who Sailed?"));
        assertTrue(editor("Films", "What Now?").mkdir());
        assertTrue(new File(films, "What Now?").isDirectory());
        assertTrue(editor("Films", "Anchor.mkv").rename("Anchor*?.mkv"));
        assertTrue(new File(films, "Anchor*?.mkv").exists());
        assertFalse(new File(films, "Anchor.mkv").exists());
    }

    /**
     * A link shows as what it leads to: a folder can be opened, a film has its own size. One that leads nowhere, or
     * back to a folder it is in, isn't shown: a scan would go round for ever (0.161.1).
     */
    @Test public void aLinkIsWhatItLeadsTo() throws Exception
    {
        Files.write(new File(films, "Series 2/Episode 1.mkv").toPath(), new byte[700]);
        link("Linked series", "Series 2");
        link("Series 1/Linked film.mkv", "../Breakwater.mkv");
        link("Series 1/Leads nowhere.mkv", "../Gone.mkv");
        link("Series 1/Round and round", "..");
        link("Series 1/Back again", ".");
        boolean found = false;
        for (MetaFile2 file : RawListerFactory.getRawListerForUrl(at("Films")).getFileList())
        {
            if (file.getName().equals("Linked series"))
            {
                found = true;
                assertTrue("a linked folder is a folder", file.isDirectory());
                assertFalse(file.isFile());
            }
        }
        assertTrue("the linked folder is shown", found);
        List<MetaFile2> series = RawListerFactory.getRawListerForUrl(at("Films", "Series 1")).getFileList();
        assertEquals("only the link that leads to a film", 1, series.size());
        assertEquals("the film's size, not its link's", 1000, series.get(0).length());
        assertTrue(series.get(0).isFile());
        assertEquals(List.of("Linked film.mkv"), listed("Series 1"));
        assertEquals(List.of("Episode 1.mkv"), listed("Linked series"));
        assertTrue(listed(".").contains("Linked series"));
        MetaFile2 asked = MetaFile2Factory.getMetaFileForUrl(at("Films", "Series 1", "Linked film.mkv"));
        assertEquals(1000, asked.length());
        assertTrue(MetaFile2Factory.getMetaFileForUrl(at("Films", "Linked series")).isDirectory());
    }

    /** A link into a place this account isn't let into leaves the rest of its folder to be seen (0.162.2). */
    @Test public void aLinkTheServerRefusesToFollowHidesNothingElse() throws Exception
    {
        link("Series 1/" + NOT_FOLLOWED, "../Breakwater.mkv");
        link("Series 1/Linked film.mkv", "../Breakwater.mkv");
        List<MetaFile2> series = RawListerFactory.getRawListerForUrl(at("Films", "Series 1")).getFileList();
        assertNotNull("the folder can be listed", series);
        assertEquals(1, series.size());
        assertEquals("Linked film.mkv", series.get(0).getName());
        assertEquals(List.of("Linked film.mkv"), listed("Series 1"));
    }

    /** 0.162.2: opened while a title is looked at, the connection is the one Play uses: no second one is made. */
    @Test public void theConnectionOpenedAheadIsTheOneThatIsUsed() throws Exception
    {
        assertTrue(SshjUtils.openAhead(at("Films", "Anchor.mkv")));
        assertEquals(1, server.getActiveSessions().size());
        assertArrayEquals(Files.readAllBytes(new File(films, "Anchor.mkv").toPath()),
                          read(editor("Films", "Anchor.mkv").getInputStream()));
        assertEquals("Play used it", 1, server.getActiveSessions().size());
        server.stop(true);
        assertFalse("a server that is off is no trouble", SshjUtils.openAhead(at("Films", "Anchor.mkv")));
    }

    /** Deleting a link leaves what it leads to alone. */
    @Test public void deletingALinkLeavesTheFilm() throws Exception
    {
        link("Series 1/Linked film.mkv", "../Breakwater.mkv");
        assertEquals(true, editor("Films", "Series 1", "Linked film.mkv").delete());
        assertEquals(1000, new File(films, "Breakwater.mkv").length());
        assertFalse(Files.exists(new File(films, "Series 1/Linked film.mkv").toPath(), LinkOption.NOFOLLOW_LINKS));
    }

    private void link(String name, String leadsTo) throws Exception
    {
        Files.createSymbolicLink(new File(films, name).toPath(), Path.of(leadsTo));
    }
}
