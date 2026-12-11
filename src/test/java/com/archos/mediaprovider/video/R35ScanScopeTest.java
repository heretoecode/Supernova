package com.archos.mediaprovider.video;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/**
 * R35 (owner's report, 10 Dec 2026, on 0.158.21): the start-up import still checked 97,068 rows and the app reached
 * 880 MB. The import itself was narrowed by R20, but the rows it wrote before R20 stayed in the library's own file
 * list, and the metadata pass after every import re-checked all of them (a skipped row is never marked done). Laid
 * out as the Shield is: internal storage plus two USB drives, a folder added on each drive, nothing on internal
 * storage, and the old rows of every type everywhere. Made-up drive ids and names.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R35ScanScopeTest
{
    private static final String INTERNAL = "/storage/emulated/0";
    private static final String FIRST_DRIVE = "/storage/1A2B-3C4D";
    private static final String SECOND_DRIVE = "/storage/5E6F-7A8B";

    private static LocalImportScope shieldScope()
    {
        return new LocalImportScope(Arrays.asList(FIRST_DRIVE + "/Media", SECOND_DRIVE + "/Media"),
                                    Collections.singletonList(SECOND_DRIVE + "/Media/Unwanted"))
            .because("added folders");
    }

    /** The library's file list as 0.158.20 left it: every file of every type on every storage, plus the network. */
    private static SQLiteDatabase oldLibrary()
    {
        SQLiteDatabase files = SQLiteDatabase.create(null);
        files.execSQL("CREATE TABLE files(_id INTEGER PRIMARY KEY, _data TEXT)");
        files.beginTransaction();
        int id = 0;
        for (int i = 0; i < 1500; i++)
            insert(files, ++id, FIRST_DRIVE + "/Media/Film " + i + "/Film " + i + ".mkv");
        for (int i = 0; i < 500; i++)
            insert(files, ++id, "file://" + SECOND_DRIVE + "/Media/Show " + (i % 20) + "/Episode " + i + ".mp4");
        for (int i = 0; i < 200; i++)
            insert(files, ++id, FIRST_DRIVE + "/Media/Film " + i + "/Film " + i + ".srt");
        for (int i = 0; i < 50; i++)
            insert(files, ++id, SECOND_DRIVE + "/Media/Unwanted/Clip " + i + ".mkv");
        for (int i = 0; i < 300; i++)
            insert(files, ++id, "smb://server/share/Network film " + i + ".mkv");
        String[] others = {INTERNAL + "/DCIM/Photo %d.jpg", INTERNAL + "/Android/data/cache %d.bin",
                           INTERNAL + "/Movies/Home video %d.mp4", FIRST_DRIVE + "/Backups/Part %d.zip",
                           SECOND_DRIVE + "/Music/Track %d.mp3", FIRST_DRIVE + "/Media/Film 1/notes %d.log"};
        while (id < 97_068)
        {
            insert(files, ++id, String.format(others[id % others.length], id));
        }
        files.setTransactionSuccessful();
        files.endTransaction();
        return files;
    }

    private static void insert(SQLiteDatabase files, int id, String path)
    {
        files.execSQL("INSERT INTO files(_id,_data) VALUES(?,?)", new Object[] {id, path});
    }

    private static int count(SQLiteDatabase files, String clause)
    {
        try (Cursor rows = files.rawQuery("SELECT count(*) FROM files WHERE 1" + clause, null))
        {
            assertTrue(rows.moveToFirst());
            return rows.getInt(0);
        }
    }

    @Test
    public void theMetadataPassChecksOnlyTheAddedFoldersVideosNotEveryOldRow()
    {
        SQLiteDatabase files = oldLibrary();
        try
        {
            assertEquals("before: every old row is checked", 97_068, count(files, ""));
            // 1,500 films and 500 episodes (one drive's paths stored as file:// URIs), 200 subtitles, and the
            // network's 300, which are not local and pass untouched; nothing on internal storage, no zip, mp3 or
            // log, nothing in the excluded folder (a .txt would be checked: NOVA reads .txt as a subtitle).
            assertEquals(2_500, count(files, shieldScope().scanClause("_data")));
        }
        finally
        {
            files.close();
        }
    }

    @Test
    public void noLocalFolderAddedMeansNoLocalRowIsChecked()
    {
        SQLiteDatabase files = oldLibrary();
        try
        {
            LocalImportScope none = new LocalImportScope(Collections.emptyList(), null);
            assertEquals("only the network's rows", 300, count(files, none.scanClause("_data")));
        }
        finally
        {
            files.close();
        }
    }

    @Test
    public void theImportSaysWhichStoragesAndFoldersItReadsAndWhy()
    {
        String words = shieldScope().describe(Arrays.asList(INTERNAL, FIRST_DRIVE, SECOND_DRIVE));
        assertTrue(words, words.startsWith("added folders"));
        assertTrue(words, words.contains(INTERNAL + ": not read"));
        assertTrue(words, words.contains(FIRST_DRIVE + ": 1 folder"));
        assertTrue(words, words.contains(SECOND_DRIVE + ": 1 folder"));
        assertTrue(words, words.contains("2 of 3 storages read"));
        assertTrue(words, words.contains("1 excluded"));
        String whole = LocalImportScope.everything().because("whole storage: library folders not set up yet")
            .describe(Collections.singletonList(INTERNAL));
        assertTrue(whole, whole.startsWith("whole storage: library folders not set up yet"));
        assertTrue(whole, whole.contains("1 of 1 storages read"));
    }
}
