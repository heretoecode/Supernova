package com.archos.mediaprovider.video;

import android.app.Application;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import androidx.preference.PreferenceManager;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;
import static org.junit.Assert.*;

/**
 * Scanning rules (owner, approved 4 Dec; `scanning-rules/tv/01`–`04`): the scanner obeys Skip small files, Skip
 * folders named, Watch this device and each connection's Look for videos. Before 0.158.21 none of them existed, so
 * every one of these failed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class ScanRulesTest
{
    static final long MB = 1024L * 1024L;

    private SharedPreferences prefs()
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication());
        prefs.edit().clear().commit();
        return prefs;
    }

    @Test
    public void skipSmallFilesKeepsUnknownSizesAndBigVideos()
    {
        SharedPreferences prefs = prefs();
        assertEquals("Off by default", 0, ScanRules.minimumBytes(prefs));
        assertFalse(ScanRules.tooSmall(0, 10));
        prefs.edit().putString(ScanRules.SKIP_SMALL, "100").commit();
        long minimum = ScanRules.minimumBytes(prefs);
        assertEquals(100 * MB, minimum);
        assertTrue("a 40 MB sample is skipped", ScanRules.tooSmall(minimum, 40 * MB));
        assertFalse("a 2 GB film is kept", ScanRules.tooSmall(minimum, 2048 * MB));
        assertFalse("an unknown size is kept", ScanRules.tooSmall(minimum, 0));
        assertTrue(ScanRules.tooSmall(RuntimeEnvironment.getApplication(), 40 * MB));
    }

    @Test
    public void skipFoldersNamedIgnoresCapitalLetters()
    {
        SharedPreferences prefs = prefs();
        assertTrue("nothing skipped to start (all unticked)", ScanRules.skippedNames(prefs).isEmpty());
        prefs.edit().putStringSet(ScanRules.SKIP_FOLDERS, new HashSet<>(Arrays.asList("Sample", "Making of")))
            .commit();
        Set<String> names = ScanRules.skippedNames(prefs);
        assertTrue(ScanRules.skipsFolder(names, "SAMPLE"));
        assertTrue(ScanRules.skipsFolder(names, "making of"));
        assertFalse(ScanRules.skipsFolder(names, "Samples"));
        assertTrue(ScanRules.inSkippedFolder(names, "/storage/x/Films/Dune/Sample/dune-sample.mkv"));
        assertTrue(ScanRules.inSkippedFolder(names, "sftp://seedbox/media/Show/Making%20of/a.mkv"));
        assertFalse(ScanRules.inSkippedFolder(names, "/storage/x/Films/Sample.mkv"));
        assertTrue(ScanRules.skipsFolder(RuntimeEnvironment.getApplication(), "sample"));
    }

    @Test
    public void watchThisDeviceIsOnUntilTurnedOff()
    {
        SharedPreferences prefs = prefs();
        assertTrue(ScanRules.watchesDevice(RuntimeEnvironment.getApplication()));
        prefs.edit().putBoolean(ScanRules.WATCH_DEVICE, false).commit();
        assertFalse(ScanRules.watchesDevice(RuntimeEnvironment.getApplication()));
    }

    @Test
    public void eachConnectionLooksOnItsOwnClock()
    {
        SharedPreferences prefs = prefs();
        String root = "sftp://seedbox.example.net/media";
        long now = 1_000_000_000_000L;
        assertEquals("As in Settings: six hours by default", 6, ScanRules.connectionHours(prefs, root));
        assertTrue("never looked: due", ScanRules.connectionDue(prefs, root, now));
        ScanRules.scanned(RuntimeEnvironment.getApplication(), root, now);
        assertFalse("looked a minute ago", ScanRules.connectionDue(prefs, root, now + 60_000));
        assertTrue("seven hours later", ScanRules.connectionDue(prefs, root, now + 7 * ScanRules.HOUR_MS));
        prefs.edit().putString(ScanRules.CONNECTION_PREFIX + root, "24").commit();
        long sevenHours = now + 7 * ScanRules.HOUR_MS;
        assertFalse("Daily: not yet at seven hours", ScanRules.connectionDue(prefs, root, sevenHours));
        prefs.edit().putString(ScanRules.CONNECTION_PREFIX + root, "0").commit();
        assertFalse("Only when I ask", ScanRules.connectionDue(prefs, root, now + 1000 * ScanRules.HOUR_MS));
        prefs.edit().putString(ScanRules.CONNECTION_PREFIX + root, "settings")
            .putString(ScanRules.LOOK_FOR_NEW, "3").commit();
        assertEquals("As in Settings follows Settings", 3, ScanRules.connectionHours(prefs, root));
    }

    /** The local import's SQL leaves out small videos and ticked folders, keeps small subtitles. */
    @Test
    public void localImportSqlObeysTheRules()
    {
        SQLiteDatabase db = SQLiteDatabase.create(null);
        db.execSQL("CREATE TABLE files (_data TEXT, _size INTEGER)");
        db.execSQL("INSERT INTO files VALUES ('/s/Films/Dune.mkv', " + 3000 * MB + ")");
        db.execSQL("INSERT INTO files VALUES ('/s/Films/Dune.srt', 80000)");
        db.execSQL("INSERT INTO files VALUES ('/s/Films/trailer.mp4', " + 20 * MB + ")");
        db.execSQL("INSERT INTO files VALUES ('/s/Films/Dune/SAMPLE/dune.mkv', " + 900 * MB + ")");
        db.execSQL("INSERT INTO files VALUES ('/s/Films/unknown.mkv', 0)");
        String where = "1" + ScanRules.sizeClause("_size", "_data", 100 * MB)
            + ScanRules.folderClause("_data", new HashSet<>(Arrays.asList("sample")));
        Set<String> kept = new HashSet<>();
        try (Cursor rows = db.rawQuery("SELECT _data FROM files WHERE " + where, null))
        {
            while (rows.moveToNext())
            {
                kept.add(rows.getString(0));
            }
        }
        db.close();
        assertEquals(new HashSet<>(Arrays.asList("/s/Films/Dune.mkv", "/s/Films/Dune.srt", "/s/Films/unknown.mkv")),
                     kept);
        assertEquals("", ScanRules.sizeClause("_size", "_data", 0));
        assertEquals("", ScanRules.folderClause("_data", new HashSet<>()));
    }

    /** The scanner and the local import read the rules (the code paths, so a later edit can't drop them). */
    @Test
    public void theScannerCallsTheRules() throws Exception
    {
        Set<String> names = new HashSet<>(Arrays.asList("extras"));
        LocalImportScope scope = LocalImportScope.everything().withRules(100 * MB, names);
        String clause = scope.ruleClause("_data", "_size");
        assertTrue(clause.contains("_size < " + 100 * MB));
        assertTrue(clause.contains("NOT LIKE '%/extras/%'"));
    }
}
