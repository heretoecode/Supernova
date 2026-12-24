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

package com.archos.mediacenter.video.browser;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.net.Uri;
import android.provider.BaseColumns;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/** Stores and queries saved browsing shortcuts in a database. */
public enum ShortcutDb {

    STATIC();

    private static final Logger log = LoggerFactory.getLogger(ShortcutDb.class);

    private static final String DATABASE_NAME = "shortcuts2_db";
    private static final String TABLE_NAME = "shortcuts";

    // To be incremented each time the architecture of the database is changed
    private static final int DATABASE_VERSION = 2;

    public static final String KEY_URI = "uri";
    public static final String KEY_SHORTCUT_NAME = "shortcut_name";
    public static final String KEY_FRIENDLY_URI = "friendly_uri";
    private static final String[] SHORTCUT_COLS = { BaseColumns._ID, KEY_URI, KEY_SHORTCUT_NAME, KEY_FRIENDLY_URI };

    private DatabaseHelper mDbHelper;
    private synchronized SQLiteDatabase getDb(Context context) {
        if (mDbHelper == null)
            mDbHelper = new DatabaseHelper(context.getApplicationContext());
        return mDbHelper.getWritableDatabase();
    }

    public long isShortcut(Context context, String path) {
        SQLiteDatabase db = getDb(context);
        Cursor c = db.query(TABLE_NAME,
                SHORTCUT_COLS,
                KEY_URI+" = ?",
                new String[] {path},
                null,
                null,
                null);
        c.moveToFirst();
        long id=-1;
        if (c.getCount()>0) {
            id = c.getLong(c.getColumnIndexOrThrow(BaseColumns._ID));
        }
        c.close();
        db.close();
        return id;
    }

    /**
     * get Cursor with all columns of all shortcuts
     * @param context
     * @return
     */
    public Cursor getCursorAllShortcuts(Context context) {
        if (context == null) return null;
        try {
            SQLiteDatabase db = getDb(context);
            return db.query(TABLE_NAME,
                    SHORTCUT_COLS,
                    null,
                    null,
                    null,
                    null,
                    null);
        }
        catch (SQLiteException e) {
            // The table corresponding to this type does not exist yet
            log.warn("getCursorAllShortcuts: caught SQLiteException", e);
            return null;
        }
    }

    /**
     * Insert a new shortcut into the database
     * @param uri: string obtained with android.net.Uri.toString()
     * @param name
     * @return true if the insert succeeded
     */
    public boolean insertShortcut(Context context, Uri uri, String name, String friendlyUri) {
        if (log.isDebugEnabled()) log.debug("insertShortcut {} {}", uri, name);
        if (name == null) name = uri.toString();
        ContentValues initialValues = new ContentValues(2);
        initialValues.put(KEY_URI, uri.toString());
        initialValues.put(KEY_SHORTCUT_NAME, name);
        initialValues.put(KEY_FRIENDLY_URI, friendlyUri);

        SQLiteDatabase db = getDb(context);
        return (db.insert(TABLE_NAME, null, initialValues)!=-1);
    }

    private class DatabaseHelper extends SQLiteOpenHelper {

        DatabaseHelper(Context context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            // This method is only called once when the database is created for the first time
            db.execSQL("create table " + TABLE_NAME + "( "
                    + BaseColumns._ID + " integer primary key autoincrement, "
                    + KEY_URI + " text not null, "
                    + KEY_SHORTCUT_NAME + " text not null, "
                    + KEY_FRIENDLY_URI + " text );");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            log.info("onUpgrade: upgrading database from version " + oldVersion + " to " + newVersion);
            if (oldVersion < 2) {
                db.execSQL("ALTER TABLE "+TABLE_NAME+" ADD COLUMN " + KEY_FRIENDLY_URI + " TEXT");
            }
        }
    }
}
