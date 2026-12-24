package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Application;
import android.database.Cursor;
import android.net.Uri;
import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawListerFactory;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.utils.backup.PortablePhysicalReferences;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/** R408: a file on this device with "#", "?" or "%" in its name, while it plays and when the next one is looked for. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class OddNamesPlayedTest
{
    private static final List<String> NAMES =
        List.of("100% Proof.mkv", "50%25 Off.mkv", "Pier #1.mkv", "Pier #2.mkv", "Who Sailed?.mkv");

    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Before public void anEmptyLibrary()
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        RealLibrary.empty();
    }

    /** The address as the player keeps it: without "file://". */
    private static Uri played(String path)
    {
        return Uri.parse(FileUtils.escapeUriPathDelimiters(path));
    }

    private static Uri next(String path, boolean repeatFolder, boolean binge)
    {
        UpdateNextTask task = new UpdateNextTask(RuntimeEnvironment.getApplication().getContentResolver(), null,
                                                 played(path), null, -1, -1)
        {
            @Override List<MetaFile2> files(Uri folder) throws IOException
            {
                try
                {
                    return RawListerFactory.getRawListerForUrl(folder).getFileList();
                }
                catch (Exception why)
                {
                    throw new IOException(why);
                }
            }
        };
        return task.run(repeatFolder, binge).uri;
    }

    @Test public void theLibraryKnowsWhatIsPlaying()
    {
        for (String name : NAMES)
        {
            String path = "/drive/Films/" + name;
            long id = RealLibrary.film(path, name, 100 + NAMES.indexOf(name)).getId();
            VideoDbInfo known = VideoDbInfo.fromUri(RuntimeEnvironment.getApplication().getContentResolver(),
                                                    played(path));
            assertNotNull(name, known);
            assertEquals(name, id, known.id);
            try (Cursor rows = LibraryRows.copies(played(path).toString()).read(RuntimeEnvironment.getApplication()))
            {
                assertEquals(name, 1, rows.getCount());
            }
        }
    }

    /** Without its fingerprint, a file's place in the history doesn't come back with a backup. */
    @Test public void aBackupKnowsThemApart()
    {
        Set<String> marks = new HashSet<>();
        for (String name : NAMES)
        {
            String mark = PortablePhysicalReferences.fingerprint("/drive/Films/" + name);
            assertNotNull(name, mark);
            marks.add(mark);
        }
        assertEquals(NAMES.size(), marks.size());
    }

    @Test public void theNextEpisodeFollows()
    {
        for (int number = 1; number <= NAMES.size(); number++)
        {
            RealLibrary.episode("/drive/Shows/" + NAMES.get(number - 1), "Harbour", 7, 1, number);
        }
        for (int number = 1; number < NAMES.size(); number++)
        {
            Uri next = next("/drive/Shows/" + NAMES.get(number - 1), false, true);
            assertNotNull("after " + NAMES.get(number - 1), next);
            assertEquals("/drive/Shows/" + NAMES.get(number), next.getPath());
        }
    }

    @Test public void theNextInTheFolderFollows() throws Exception
    {
        for (String name : NAMES)
        {
            folder.newFile(name);
        }
        // Round the folder, one after the other, whatever their order: each comes by once
        Set<String> played = new HashSet<>();
        String name = NAMES.get(0);
        while (played.add(name))
        {
            Uri next = next(new File(folder.getRoot(), name).getPath(), true, false);
            assertNotNull("after " + name, next);
            name = new File(next.getPath()).getName();
        }
        assertEquals(new HashSet<>(NAMES), played);
    }
}
