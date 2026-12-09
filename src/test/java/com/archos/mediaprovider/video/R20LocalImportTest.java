package com.archos.mediaprovider.video;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.archos.mediacenter.video.utils.CanonicalMatchProviderTest;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/**
 * R20 (owner, 6 Dec 2026): after a start-up local scan the app held 1.2 GB and froze. The local import copied
 * Android's whole file list, 97,068 rows of every type from every storage, though only two folders were added. It now
 * reads only the added folders, only videos and the files that travel with them, and never an excluded folder. And
 * (report of 9 Dec: 7 Dec 19:56, mid-film) an import row whose id and path disagree no longer ends the app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R20LocalImportTest
{
    private static final String DRIVE = "/storage/1A2B-3C4D";
    private static final String OTHER_DRIVE = "/storage/5E6F-7A8B";
    private static final String INTERNAL = "/storage/emulated/0";

    private static LocalImportScope ownersScope()
    {
        return new LocalImportScope(Arrays.asList(DRIVE + "/NVIDIA", OTHER_DRIVE + "/NVIDIA"),
                                    Collections.singletonList(DRIVE + "/NVIDIA/Unwanted"));
    }

    @Test
    public void aStorageWithNoAddedFolderIsNotRead()
    {
        assertEquals(Collections.emptyList(), ownersScope().foldersOn(INTERNAL));
        assertEquals(Collections.singletonList(DRIVE + "/NVIDIA"), ownersScope().foldersOn(DRIVE));
        assertEquals(Collections.singletonList(DRIVE), new LocalImportScope(Arrays.asList(DRIVE), null).foldersOn(DRIVE));
        assertEquals(Collections.singletonList(INTERNAL), LocalImportScope.everything().foldersOn(INTERNAL));
    }

    @Test
    public void addedFoldersAreReadAsPathsWhateverTheirForm()
    {
        List<String> paths = LocalImportScope.localPaths(new HashSet<>(Arrays.asList(
            "file://" + DRIVE + "/NVIDIA/", DRIVE + "/Films", "sftp://seedbox/media", "")));
        Collections.sort(paths);
        assertEquals(Arrays.asList(DRIVE + "/Films", DRIVE + "/NVIDIA"), paths);
    }

    @Test
    public void hundredThousandFilesTwoThousandVideosChecksAboutTwoThousand()
    {
        SQLiteDatabase files = SQLiteDatabase.create(null);
        files.execSQL("CREATE TABLE files(_id INTEGER PRIMARY KEY, _data TEXT)");
        files.beginTransaction();
        int id = 0;
        for (int i = 0; i < 2000; i++)
            files.execSQL("INSERT INTO files(_id,_data) VALUES(?,?)",
                          new Object[] {++id, DRIVE + "/NVIDIA/Show " + (i % 40) + "/Episode " + i + ".mkv"});
        for (int i = 0; i < 300; i++)
            files.execSQL("INSERT INTO files(_id,_data) VALUES(?,?)",
                          new Object[] {++id, DRIVE + "/NVIDIA/Show " + (i % 40) + "/Episode " + i + ".srt"});
        for (int i = 0; i < 100; i++)
            files.execSQL("INSERT INTO files(_id,_data) VALUES(?,?)",
                          new Object[] {++id, DRIVE + "/NVIDIA/Unwanted/Clip " + i + ".mp4"});
        String[] others = {INTERNAL + "/DCIM/Photo %d.jpg", INTERNAL + "/Music/Track %d.mp3",
                           OTHER_DRIVE + "/Backups/Part %d.zip", DRIVE + "/Documents/Page %d.pdf",
                           INTERNAL + "/Movies/Home video %d.mp4"};
        while (id < 100_000)
        {
            String pattern = others[id % others.length];
            files.execSQL("INSERT INTO files(_id,_data) VALUES(?,?)",
                          new Object[] {++id, String.format(pattern, id)});
        }
        files.setTransactionSuccessful();
        files.endTransaction();

        LocalImportScope scope = ownersScope();
        int checked = 0;
        for (String storage : new String[] {INTERNAL, DRIVE, OTHER_DRIVE})
            for (String folder : scope.foldersOn(storage))
            {
                String selection = "_data LIKE ? ESCAPE '\\'" + LocalImportScope.typeClause("_data")
                                   + scope.exclusionClause("_data");
                String prefix = VideoStoreImportImpl.literalPrefix(folder + "/") + "%";
                try (Cursor rows = files.rawQuery("SELECT count(*) FROM files WHERE " + selection,
                                                  new String[] {prefix}))
                {
                    assertTrue(rows.moveToFirst());
                    checked += rows.getInt(0);
                }
            }
        files.close();
        // The 2,000 videos and their 300 subtitles; nothing else on any storage, nothing in the excluded folder.
        assertEquals(2300, checked);
    }

    @Test
    public void onlyVideosAndTheirCompanionsAreAskedFor()
    {
        String clause = LocalImportScope.typeClause("_data");
        assertTrue(clause.contains("'%.mkv'"));
        assertTrue(clause.contains("'%.srt'"));
        assertTrue(clause.contains("'%.nfo'"));
        assertFalse(clause.contains("'%.mp3'"));
        assertFalse(clause.contains("'%.pdf'"));
        assertFalse(clause.contains("'%.zip'"));
    }

    @Test
    public void anImportRowWhoseIdAndPathDisagreeIsSkippedNotACrash()
    {
        CanonicalMatchProviderTest fixture = new CanonicalMatchProviderTest();
        fixture.setup();
        VideoOpenHelper helper = new VideoOpenHelper(RuntimeEnvironment.getApplication());
        try
        {
            SQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("INSERT INTO files_import(_id,_data,_size) VALUES(10,'file:///one.mkv',123)");
            ContentValues clash = new ContentValues();
            clash.put("_id", 10L);
            clash.put("_data", "/storage/1A2B-3C4D/NVIDIA/other.mkv");
            clash.put("_size", 456L);
            int before = PhysicalIndexOwnership.skippedConflicts;
            assertEquals(-1, PhysicalIndexOwnership.upsertImported(db, clash));
            assertEquals(before + 1, PhysicalIndexOwnership.skippedConflicts);
            try (Cursor row = db.rawQuery("SELECT _data,_size FROM files_import WHERE _id=10", null))
            {
                assertTrue(row.moveToFirst());
                assertEquals("file:///one.mkv", row.getString(0));
                assertEquals(123, row.getLong(1));
            }
        }
        finally
        {
            helper.close();
            fixture.close();
        }
    }
}
