package com.archos.mediaprovider.video;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Application;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import com.archos.mediacenter.utils.videodb.XmlDb;
import java.util.Set;
import java.util.TreeSet;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/** The 0.160 audit, A1: folder names with "_", "%" or an apostrophe mean exactly that folder. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class A1FolderNamesTest
{
    private static Set<String> matching(String where, String... args)
    {
        SQLiteDatabase db = SQLiteDatabase.create(null);
        db.execSQL("CREATE TABLE files(_data TEXT)");
        for (String path : new String[] {"/s/My_Films/One.mkv", "/s/My-Films/Two.mkv", "/s/100% Funny/Three.mkv",
                                         "/s/100 Very Funny/Four.mkv", "/s/Film/behind_the_scenes/Five.mkv",
                                         "/s/Film/Director's Cut/Six.mkv"})
            db.execSQL("INSERT INTO files VALUES(?)", new Object[] {path});
        Set<String> found = new TreeSet<>();
        try (Cursor rows = db.rawQuery("SELECT _data FROM files WHERE " + where, args))
        {
            while (rows.moveToNext())
                found.add(rows.getString(0).replaceAll(".*/|\\.mkv", ""));
        }
        db.close();
        return found;
    }

    @Test
    public void removingAFolderRemovesOnlyThatFolder()
    {
        String where = VideoStoreImportImpl.WHERE_PATH;
        assertEquals(Set.of("One"), matching(where, VideoStoreImportImpl.insideFolder("/s/My_Films")));
        assertEquals(Set.of("One"), matching(where, VideoStoreImportImpl.insideFolder("/s/My_Films/")));
        assertEquals(Set.of("Three"), matching(where, VideoStoreImportImpl.insideFolder("/s/100% Funny")));
    }

    @Test
    public void aSkippedFolderIsSkippedWhateverItsName()
    {
        Set<String> kept = matching("1" + ScanRules.folderClause("_data", Set.of("behind_the_scenes")));
        assertEquals(Set.of("One", "Two", "Three", "Four", "Six"), kept);
        kept = matching("1" + ScanRules.folderClause("_data", Set.of("100% funny", "director's cut")));
        assertEquals(Set.of("One", "Two", "Four", "Five"), kept);
    }

    /** A6: a stray file with an endless number, or no title, on a share never ends the look round it. */
    @Test
    public void anOddResumeFileIsIgnored()
    {
        String folder = "smb://box/films/";
        assertNotNull(XmlDb.extractBasicVideoInfoFromXmlFileName(
            Uri.parse(folder + ".Quiet Harbour.mkv.42" + XmlDb.FILE_NAME)));
        assertNull(XmlDb.extractBasicVideoInfoFromXmlFileName(
            Uri.parse(folder + ".Quiet Harbour.mkv.99999999999" + XmlDb.FILE_NAME)));
        assertNull(XmlDb.extractBasicVideoInfoFromXmlFileName(Uri.parse(folder + "Quiet.42" + XmlDb.FILE_NAME)));
    }
}
