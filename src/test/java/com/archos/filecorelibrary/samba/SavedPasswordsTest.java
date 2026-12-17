package com.archos.filecorelibrary.samba;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;

import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase.Credential;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 0.159.1 step 1 item 1 (R194, owner approved 15 Dec 2026): SMB, FTP and SFTP passwords are sealed with a key held in
 * the Android Keystore, NOVA's old scrambled rows are dropped (the owner re-enters each login once), and Android's
 * own backup is off so the credentials file never leaves the Shield. Before this build the password column held
 * NOVA's Blowfish text under a key printed in its public source, old rows were read back, and backup was allowed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class SavedPasswordsTest
{
    private static final String SECRET = "Correct-Horse-7";
    private Context context;

    @Before
    public void setUp() throws Exception
    {
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey key = generator.generateKey();
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
        context = ApplicationProvider.getApplicationContext();
    }

    @After
    public void tearDown()
    {
        NetworkCredentialsDatabase.setKeysForTest(null);
    }

    @Test
    public void noReadablePasswordInTheDatabase()
    {
        NetworkCredentialsDatabase db = new NetworkCredentialsDatabase();
        db.loadCredentials(context);
        db.saveCredential(new Credential("alex", SECRET, "smb://media-box/Films/", "", false));
        String stored = storedPassword("smb://media-box/Films/");
        assertTrue("sealed, not NOVA's text: " + stored, stored.startsWith(NetworkCredentialsDatabase.SEALED_PREFIX));
        assertFalse(stored.contains(SECRET));
        NetworkCredentialsDatabase restarted = new NetworkCredentialsDatabase();
        restarted.loadCredentials(context);
        assertEquals(SECRET, restarted.getCredential("smb://media-box/Films/film.mkv").getPassword());
    }

    @Test
    public void noOldFormatEntryIsKept()
    {
        NetworkCredentialsDatabase db = new NetworkCredentialsDatabase();
        db.loadCredentials(context);
        db.saveCredential(new Credential("alex", SECRET, "sftp://media-box/Shows/", "", false));
        // a row as NOVA wrote it: Blowfish text with no seal
        ContentValues old = new ContentValues();
        old.put("path", "ftp://old-server/Movies/");
        old.put("username", "legacy");
        old.put("password", "q0x5YWJjZGVmZ2g=");
        old.put("domain", "");
        SQLiteDatabase raw = open();
        raw.insert("credentials_table", null, old);
        raw.close();
        NetworkCredentialsDatabase restarted = new NetworkCredentialsDatabase();
        restarted.loadCredentials(context);
        assertNull(restarted.getCredential("ftp://old-server/Movies/film.mkv"));
        assertNull("the old row is deleted, not kept", storedPassword("ftp://old-server/Movies/"));
        assertEquals(SECRET, restarted.getCredential("sftp://media-box/Shows/x.mkv").getPassword());
    }

    @Test
    public void aDatabaseFromNovaLosesEveryRowOnUpgrade()
    {
        File file = context.getDatabasePath("credentials_db");
        file.getParentFile().mkdirs();
        file.delete();
        SQLiteDatabase raw = SQLiteDatabase.openOrCreateDatabase(file, null);
        raw.execSQL("create table credentials_table (path text not null primary key, username text, "
                + "password text, domain text);");
        raw.execSQL("insert into credentials_table values ('smb://old-nas/Films/', 'legacy', "
                + "'k1:looks-sealed-but-is-not', '')");
        raw.setVersion(3);
        raw.close();
        NetworkCredentialsDatabase db = new NetworkCredentialsDatabase();
        db.loadCredentials(context);
        assertTrue(db.getAllPersistentCredentials().isEmpty());
        assertNull(storedPassword("smb://old-nas/Films/"));
    }

    @Test
    public void androidBackupIsOff() throws Exception
    {
        String manifest = new String(Files.readAllBytes(Path.of("AndroidManifest.xml")), StandardCharsets.UTF_8);
        assertTrue(manifest.contains("android:allowBackup=\"false\""));
        assertTrue(manifest.contains("android:fullBackupContent=\"false\""));
    }

    private SQLiteDatabase open()
    {
        return SQLiteDatabase.openDatabase(context.getDatabasePath("credentials_db").getPath(), null,
                SQLiteDatabase.OPEN_READWRITE);
    }

    private String storedPassword(String path)
    {
        try (SQLiteDatabase raw = open();
             Cursor cursor = raw.query("credentials_table", new String[] {"password"}, "path = ?",
                     new String[] {path}, null, null, null))
        {
            return cursor.moveToFirst() ? cursor.getString(0) : null;
        }
    }
}
