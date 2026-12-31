// Copyright 2017 Archos SA
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.filecorelibrary.samba;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import com.archos.filecorelibrary.NetworkHost;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Predicate;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

/**
 * New credentials database for every kind of remote share
 * 
 * uri -> credential
 * @author alexandre
 *
 */     
public class NetworkCredentialsDatabase {

    private static final Logger log = LoggerFactory.getLogger(NetworkCredentialsDatabase.class);

    private static NetworkCredentialsDatabase networkDatabase;
    //useful to keep both temporary and saved credentials
    private final ConcurrentHashMap<String,Credential> mCredentials;
    // Lookups scan the whole map while a replacement inserts one spelling and removes others:
    // both run under this lock so a reader never sees a folder without its credential and two
    // replacements of the same folder cannot remove each other's entries.
    private final ReentrantReadWriteLock mLock = new ReentrantReadWriteLock();
    private boolean credentialsLoaded;
    private DatabaseHelper mDBHelper;
    private SQLiteDatabase mDB;
    private static final String DATABASE_NAME = "credentials_db";
    private static final String CREDENTIALS_TABLE = "credentials_table";
    private static final String KEY_PATH = "path";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_DOMAIN = "domain";
    private static final String KEY_PASSWORD = "password";
    private static final String[] COLS = { KEY_PATH, KEY_USERNAME, KEY_PASSWORD, KEY_DOMAIN };
    // Supernova 0.159.1 (R194): passwords are sealed with AES-GCM under a key held in the Android Keystore.
    // NOVA's Blowfish scrambling used a key printed in its public source; those rows are dropped, never read.
    private static final String KEY_ALIAS = "supernova.credentials.aes.v1";
    public static final String SEALED_PREFIX = "k1:";
    private static final int IV_BYTES = 12;
    /** Where the sealing key comes from: the Android Keystore on the device, a software key in tests. */
    public interface Keys {
        SecretKey get() throws Exception;
    }
    private static Keys sKeys = NetworkCredentialsDatabase::deviceKey;

    private static final String DATABASE_CREATE_CREDENTIALS =
            "create table "+CREDENTIALS_TABLE+" (" + KEY_PATH + " text not null primary key, "+KEY_USERNAME+" text, " + KEY_PASSWORD + " text, " + KEY_DOMAIN + " text);";
    public static final int DATABASE_VERSION = 4;
    public static final int DATABASE_CREATE_VERSION = 1;

    public static class Credential implements Serializable{
        String mUsername;
        String mPassword;
        String mUriString;
        String mDomain;
        boolean mIsTemporary;
        public Credential(String username, String password, String uriString, String domain, boolean isTemporary){
            mPassword = password != null ? password : "";
            mUriString = uriString;
            mIsTemporary = isTemporary;
            setCredentials(username, domain);
        }
        public String getUriString(){
            return mUriString;
        }
        public String getPassword(){
            return mPassword;
        }
        public String getUsername(){
            return mUsername;
        }
        public String getDomain(){
            return mDomain;
        }
        public void setPassword(String password){mPassword = password != null ? password : "";}
        public void setUsername(String username){setCredentials(username, mDomain);}
        public void setDomain(String domain){setCredentials(mUsername, domain);}
        private void setCredentials(String username, String domain) {
            String u = username != null ? username.trim() : "";
            String d = domain != null ? domain.trim() : "";
            if (d.isEmpty() && !u.isEmpty() && isSmb(mUriString)) {
                int ci = u.indexOf('@');
                if (ci > 0) {
                    d = u.substring(ci + 1).trim();
                    u = u.substring(0, ci).trim();
                } else {
                    ci = u.indexOf('\\');
                    if (ci > 0) {
                        d = u.substring(0, ci).trim();
                        u = u.substring(ci + 1).trim();
                    }
                }
            }
            mUsername = u;
            mDomain = d;
        }
        private static boolean isSmb(String location) {
            String scheme=android.net.Uri.parse(location).getScheme();
            return "smb".equalsIgnoreCase(scheme)||"smbj".equalsIgnoreCase(scheme);
        }
        public boolean isTemporary(){
            return mIsTemporary;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;

            Credential that = (Credential) o;

            if (mPassword != null ? !mPassword.equals(that.mPassword) : that.mPassword != null)
                return false;
            if (mUriString != null ? !mUriString.equals(that.mUriString) : that.mUriString != null)
                return false;
            if (mUsername != null ? !mUsername.equals(that.mUsername) : that.mUsername != null)
                return false;
            if (mDomain != null ? !mDomain.equals(that.mDomain) : that.mDomain != null)
                return false;

            return true;
        }

        @Override
        public int hashCode() {
            int result = mUsername != null ? mUsername.hashCode() : 0;
            result = 31 * result + (mPassword != null ? mPassword.hashCode() : 0);
            result = 31 * result + (mUriString != null ? mUriString.hashCode() : 0);
            result = 31 * result + (mDomain != null ? mDomain.hashCode() : 0);
            return result;
        }
    }


    public NetworkCredentialsDatabase(){
        mCredentials = new ConcurrentHashMap<String, NetworkCredentialsDatabase.Credential>();
    }
    /**
     * Will add a credential to temporary credential list, 
     * THIS WON'T SAVE IT use saveCredential instead
     */
    public void addCredential(Credential cred){
        replaceInMemory(cred, false);
    }

    public synchronized void saveCredential(Credential cred){
        persist(cred, true);
        replaceInMemory(cred, false);
    }

    /**
     * A login that isn't to be remembered: what was saved for the same folder before goes, however it was spelled, and
     * this one is used until the app is started afresh (0.162.2).
     */
    public synchronized void useWithoutSaving(Credential cred) {
        open();
        try {
            for (String stored : savedFor(cred.getUriString()))
                mDB.delete(CREDENTIALS_TABLE, KEY_PATH + "= ?", new String[]{stored});
        } finally {
            close();
        }
        replaceInMemory(cred, false);
    }

    /** The saved rows for this folder, in every spelling; the database is open. */
    private List<String> savedFor(String uri) {
        String folder = NetworkHost.folderKey(uri);
        List<String> found = new ArrayList<>();
        try (Cursor cursor = mDB.query(CREDENTIALS_TABLE, new String[]{KEY_PATH}, null, null, null, null, null)) {
            while (cursor != null && cursor.moveToNext()) {
                String stored = cursor.getString(0);
                if (stored != null && (stored.equals(uri)
                        || folder != null && folder.equals(NetworkHost.folderKey(stored)))) found.add(stored);
            }
        }
        return found;
    }

    // Stores the credential; with replaceEquivalent, also deletes the rows saved for the same
    // folder under other spellings.
    private synchronized void persist(Credential cred, boolean replaceEquivalent) {
        if (log.isDebugEnabled()) log.debug("saveCredential: path {}, username={}", cred.getUriString(), cred.getUsername());
        String folder = NetworkHost.folderKey(cred.getUriString());
        open();
        try {
            mDB.beginTransaction();
            try {
                // rows saved for the same folder under another spelling, including ones no longer
                // in memory because a temporary credential replaced them there
                if (replaceEquivalent && folder != null) {
                    for (String stored : savedFor(cred.getUriString()))
                        mDB.delete(CREDENTIALS_TABLE, KEY_PATH + "= ?", new String[]{stored});
                }
                ContentValues initialValues = new ContentValues(1);
                initialValues.put(KEY_PATH, cred.getUriString());
                initialValues.put(KEY_USERNAME, cred.getUsername());
                initialValues.put(KEY_DOMAIN, cred.getDomain());
                initialValues.put(KEY_PASSWORD, encrypt(cred.getPassword()));
                mDB.insertWithOnConflict(CREDENTIALS_TABLE, null, initialValues, SQLiteDatabase.CONFLICT_REPLACE);
                mDB.setTransactionSuccessful();
            } finally {
                mDB.endTransaction();
            }
        } finally {
            close();
        }
        cred.mIsTemporary = false;
    }
    // A credential entered again for the same folder under another spelling (IPv6 text form,
    // "%3A" port separator, default port, path escaping, trailing '/') replaces the previous
    // in-memory entries; saveCredential() also replaces the stored rows. A migrated credential
    // (legacy import) keeps the other spellings and is not added when a temporary login for the
    // same folder is already in use.
    // temporary login already present for the folder wins and the entry is not added.
    private void replaceInMemory(Credential cred, boolean migrated) {
        mLock.writeLock().lock();
        try {
            String folder = NetworkHost.folderKey(cred.getUriString());
            if (migrated) {
                for (Credential stored : mCredentials.values()) {
                    if (!stored.isTemporary()) continue;
                    String storedFolder = NetworkHost.folderKey(stored.getUriString());
                    if (folder != null ? folder.equals(storedFolder) : stored.getUriString().equals(cred.getUriString()))
                        return;
                }
            }
            mCredentials.put(cred.getUriString(), cred);
            if (migrated || folder == null) return;
            for (String stored : new ArrayList<>(mCredentials.keySet())) {
                if (!stored.equals(cred.getUriString()) && folder.equals(NetworkHost.folderKey(stored)))
                    mCredentials.remove(stored);
            }
        } finally {
            mLock.writeLock().unlock();
        }
    }

    public List<Credential> getAllPersistentCredentials(){
        List<Credential> persistentCredentials =  new ArrayList<Credential>();
        for(Credential cred : mCredentials.values()){
            if(!cred.isTemporary())
                persistentCredentials.add(cred);
        }
        return persistentCredentials;
    }
    public synchronized void loadCredentials(Context ct){
        if (!credentialsLoaded) {
            mDBHelper = new DatabaseHelper(ct);
            try {
                open();
                try (Cursor cursor = mDB.query(CREDENTIALS_TABLE,
                        COLS,
                        null,
                        null,
                        null,
                        null,
                        null)) {
                    if (cursor != null) {
                        int pathColumnIndex = cursor.getColumnIndex(KEY_PATH);
                        int usernameColumnIndex = cursor.getColumnIndex(KEY_USERNAME);
                        int passwordColumnIndex = cursor.getColumnIndex(KEY_PASSWORD);
                        int domainColumnIndex = cursor.getColumnIndex(KEY_DOMAIN);
                        int shortcutCount = cursor.getCount();

                        List<Credential> loaded = new ArrayList<>();
                        List<String> stale = new ArrayList<>();
                        if (shortcutCount > 0) {
                            cursor.moveToFirst();
                            do {
                                String path = cursor.getString(pathColumnIndex);
                                String username = cursor.getString(usernameColumnIndex);
                                String domain = cursor.getString(domainColumnIndex);
                                String password = decrypt(cursor.getString(passwordColumnIndex));
                                if (password == null) {
                                    // not sealed with this device's key: asked for again, never kept
                                    stale.add(path);
                                    continue;
                                }
                                loaded.add(new Credential(username, password, path, domain,false));
                            } while (cursor.moveToNext());
                        }
                        mergeLoaded(loaded);
                        for (String path : stale) {
                            mDB.delete(CREDENTIALS_TABLE, KEY_PATH + "= ?", new String[]{path});
                        }
                    }
                }
                close();
                //load old credentials database
                for (String str : SambaConfiguration.getSingleSettingList()) {
                    // TODO to check if it is still relevant because old is really old
                    SambaSingleSetting single = SambaConfiguration.getSingleSetting(str);
                    String username = single.getUsername();
                    if (username.lastIndexOf("/") != -1) {
                        username = username.substring(username.lastIndexOf("/") + 1);
                    }
                    // TODO MARC change for other network shortcuts...
                    String password = single.getPassword();
                    String path = "smb://" + single.getServer() + (single.getShare() != null ? "/" + single.getShare() : "");
                    // stored under its own spelling only: rows the user saved for the same
                    // folder under another spelling are kept, and a temporary login entered
                    // before loading finished stays in use for this session
                    Credential migrated = new Credential(username, password, path, "",false);
                    persist(migrated, false);
                    replaceInMemory(migrated, true);
                    SambaConfiguration.deleteSingleSetting(single.getSection());

                }
            }
            finally {
                close();
            }
            credentialsLoaded = true;
        }
    }
    // A login entered before loading finished (e.g. a temporary one) is newer than the stored
    // rows: keep it and skip stored rows for the same folder under any spelling. Equivalent
    // stored rows are all loaded, getCredential() ranks them.
    private void mergeLoaded(List<Credential> loaded) {
        mLock.writeLock().lock();
        try {
            Set<String> present = new HashSet<>();
            for (String stored : mCredentials.keySet()) {
                String folder = NetworkHost.folderKey(stored);
                present.add(folder != null ? folder : stored);
            }
            for (Credential cred : loaded) {
                String path = cred.getUriString();
                if (path == null) continue;
                String folder = NetworkHost.folderKey(path);
                if (present.contains(folder != null ? folder : path)) continue;
                mCredentials.putIfAbsent(path, cred);
            }
        } finally {
            mLock.writeLock().unlock();
        }
    }
    private void open() throws SQLException {
        mDB = mDBHelper.getWritableDatabase();
    }

    /**
     * Closes database
     */
    private void close() {
        if (mDB != null) {
            mDB.close();
        }
        if (mDBHelper != null) {
            mDBHelper.close();
        }
    }
    public static synchronized NetworkCredentialsDatabase getInstance(){
        if(networkDatabase==null){
            networkDatabase = new NetworkCredentialsDatabase();
        }
        return networkDatabase;

    }
    public synchronized void deleteCredential(String uriString){
        open();
        String [] args = new String[1];
        args[0] = uriString;
        mDB.delete(CREDENTIALS_TABLE, KEY_PATH+"= ?",args);
        close();
        mLock.writeLock().lock();
        try {
            mCredentials.remove(uriString);
        } finally {
            mLock.writeLock().unlock();
        }
    }

    /** Forgets the logins, saved or only in use, of every address this is true of (Supernova 0.162.2). */
    public synchronized void forget(Predicate<String> address) {
        open();
        try {
            List<String> saved = new ArrayList<>();
            try (Cursor cursor = mDB.query(CREDENTIALS_TABLE, new String[]{KEY_PATH}, null, null, null, null, null)) {
                while (cursor != null && cursor.moveToNext()) saved.add(cursor.getString(0));
            }
            for (String stored : saved) {
                if (stored != null && address.test(stored))
                    mDB.delete(CREDENTIALS_TABLE, KEY_PATH + "= ?", new String[]{stored});
            }
        } finally {
            close();
        }
        mLock.writeLock().lock();
        try {
            mCredentials.keySet().removeIf(address);
        } finally {
            mLock.writeLock().unlock();
        }
    }

    private static String hostIdentity(String location) {
        android.net.Uri uri=android.net.Uri.parse(location);
        String host=uri.getHost(), authority=uri.getEncodedAuthority();
        if(host==null||authority==null)return location;
        int at=authority.toLowerCase(java.util.Locale.ROOT).lastIndexOf(host.toLowerCase(java.util.Locale.ROOT));
        if(at<0)return location;
        return uri.buildUpon().encodedAuthority(authority.substring(0,at)+host.toLowerCase(java.util.Locale.ROOT)+authority.substring(at+host.length())).build().toString();
    }
    public Credential getCredential(String uriString){
        if (uriString == null) return null;
        // Network URIs are matched on their canonical endpoint and the longest folder prefix,
        // so equivalent spellings of a server compete fairly; URIs without a parsable authority
        // (e.g. unbracketed IPv6 keys saved by older versions) never match.
        String key = NetworkHost.comparableKey(uriString);
        Credential ret = null;
        if (key != null) {
            mLock.readLock().lock();
            try {
                ret = getCredentialByComparableKey(key, uriString);
            } finally {
                mLock.readLock().unlock();
            }
        }
        if (ret != null) {
            if (log.isDebugEnabled()) log.debug("getCredential: found credential user {} for {} while searching for {}", ret.getUsername(), ret.getUriString(), uriString);
        } else if (log.isTraceEnabled()) log.trace("getCredential: no credential found");
        return ret;
    }

    // Matches spellings of the same server that differ from the stored key: IPv6 text form,
    // host case, explicit or omitted default port, legacy "%3A" port separator, path escaping.
    // Keys that cannot be parsed (e.g. unbracketed IPv6 saved by older versions) are ignored.
    // The longest matching folder wins. Equally specific entries (equivalent spellings stored by
    // older versions) are ranked: exact spelling of the requested URI, then a raw folder prefix
    // of it, then the smallest key so the result never depends on map iteration order.
    private Credential getCredentialByComparableKey(String key, String uriString) {
        Credential ret = null;
        int retLength = -1;
        int retSpelling = -1;
        for (Credential cred : mCredentials.values()) {
            String parent = NetworkHost.folderKey(cred.getUriString());
            if (parent == null) continue;
            if (!key.equals(parent) && !key.startsWith(parent + "/")) continue;
            int spelling = spellingRank(cred.getUriString(), uriString);
            boolean better = parent.length() > retLength
                    || (parent.length() == retLength && (spelling != retSpelling ? spelling > retSpelling
                        : cred.getUriString().compareTo(ret.getUriString()) < 0));
            if (better) {
                ret = cred;
                retLength = parent.length();
                retSpelling = spelling;
            }
        }
        return ret;
    }

    // 2: stored key is exactly the requested URI; 1: raw folder prefix of it; 0: other spelling
    private static int spellingRank(String stored, String uriString) {
        if (stored.equals(uriString)) return 2;
        String folder = stored.endsWith("/") ? stored.substring(0, stored.length() - 1) : stored;
        return uriString.equals(folder) || uriString.startsWith(folder + "/") ? 1 : 0;
    }

    /** Tests only: seal with a software key, as Robolectric has no Android Keystore. */
    public static void setKeysForTest(Keys keys) {
        sKeys = keys != null ? keys : NetworkCredentialsDatabase::deviceKey;
    }

    // One at a time: two first uses together would each make a key, and only the later one's stays.
    private static synchronized SecretKey deviceKey() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(KEY_ALIAS)) {
            return (SecretKey) store.getKey(KEY_ALIAS, null);
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }

    /** Sealed text, or null when the key can't be had: then nothing readable is written. For other logins too. */
    public static String encrypt(String password) {
        if (password == null) {
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, sKeys.get());
            byte[] iv = cipher.getIV();
            if (iv.length != IV_BYTES) {
                throw new GeneralSecurityException("Unsupported IV size");
            }
            byte[] sealed = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[IV_BYTES + sealed.length];
            System.arraycopy(iv, 0, out, 0, IV_BYTES);
            System.arraycopy(sealed, 0, out, IV_BYTES, sealed.length);
            return SEALED_PREFIX + Base64.encodeToString(out, Base64.NO_WRAP);
        }
        catch (Exception e) {
            log.warn("encrypt: password not saved, no device key ({})", e.getClass().getSimpleName());
            return null;
        }
    }

    /** The password, or null for an old NOVA row, a damaged row or one sealed with another key. */
    public static String decrypt(String stored) {
        if (stored == null || !stored.startsWith(SEALED_PREFIX)) {
            return null;
        }
        try {
            byte[] in = Base64.decode(stored.substring(SEALED_PREFIX.length()), Base64.NO_WRAP);
            if (in.length <= IV_BYTES) {
                return null;
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, sKeys.get(), new GCMParameterSpec(128, in, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(in, IV_BYTES, in.length - IV_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        }
        catch (Exception e) {
            return null;
        }
    }

    private class DatabaseHelper extends SQLiteOpenHelper {

        private final File mDatabaseFile;

        DatabaseHelper(Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
            mDatabaseFile = context.getDatabasePath(DATABASE_NAME);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL(DATABASE_CREATE_CREDENTIALS);
        }
        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            if (oldVersion < DATABASE_CREATE_VERSION) {
                if (log.isDebugEnabled()) log.debug("Upgrade not supported for version {}, recreating the database.", oldVersion);
                // triggers database deletion
                deleteDatabase();
            }
            if (oldVersion < 2) {
                db.execSQL("ALTER TABLE " + CREDENTIALS_TABLE + " ADD COLUMN " + KEY_DOMAIN + " TEXT");
            }
            if (oldVersion < 3) {
                // Credentials saved before the "@" split was removed had non-SMB logins (e.g. an
                // email address) wrongly split into username and domain, breaking authentication
                // (e.g. pCloud WebDAV). Restore the full login.
                db.execSQL("UPDATE " + CREDENTIALS_TABLE
                        + " SET " + KEY_USERNAME + " = " + KEY_USERNAME + " || '@' || " + KEY_DOMAIN
                        + ", " + KEY_DOMAIN + " = ''"
                        + " WHERE " + KEY_DOMAIN + " IS NOT NULL AND " + KEY_DOMAIN + " != ''"
                        + " AND " + KEY_USERNAME + " IS NOT NULL AND " + KEY_USERNAME + " != ''"
                        + " AND " + KEY_PATH + " NOT LIKE 'smb%'");
            }
            if (oldVersion < 4) {
                // Supernova 0.159.1 (R194): NOVA's rows were scrambled with a published key; drop them all.
                // The owner re-enters each login once (owner, 15 Dec 2026).
                db.delete(CREDENTIALS_TABLE, null, null);
            }
        }

        @Override
        public synchronized SQLiteDatabase getWritableDatabase() {
            try {
                return super.getWritableDatabase();
            } catch (SQLiteException e) {
                // we need to downgrade now.
                log.warn("Database downgrade not supported. Deleting database.");
            }
            // try to delete the file
            if (mDatabaseFile.delete()) {
                // optional callback that could be overwritten to
                // do additional cleanup.
                onDatabaseDeleted(mDatabaseFile);
            }
            // now return a freshly created database
            // or throw the error if it still does not work.
            return super.getWritableDatabase();
        }

        public void deleteDatabase() {
            throw new SQLiteDbDowngradeFailedException();
        }
        public void onDatabaseDeleted(File database) {
            // noop - overwrite it if you want to be notified about deletion.
        }

        class SQLiteDbDowngradeFailedException extends SQLiteException {
            public SQLiteDbDowngradeFailedException() {}
            public SQLiteDbDowngradeFailedException(String error) {
                super(error);
            }
        }
    }
}
