package com.archos.mediacenter.video.people;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Users and tags on disk (docs/0.161/USERS_TAGS_PLAN.md). Titles are named by what they are (their TMDB number, or a
 * fingerprint of the file for one without a match), never by a library row, so a rescan forgets nothing.
 */
final class PeopleStore extends SQLiteOpenHelper
{
    static final String DATABASE = "supernova-people.db";
    private static final int VERSION = 1;
    private static PeopleStore shared;

    private final String at;

    private PeopleStore(Context context, String at)
    {
        super(context, DATABASE, null, VERSION);
        this.at = at;
    }

    /**
     * The app's one connection, open from its first use: opening the file anew for every tick took longer than the
     * tick. A test's own files come with a folder of their own.
     */
    static synchronized SQLiteDatabase of(Context context)
    {
        String at = context.getDatabasePath(DATABASE).getPath();
        if (shared == null || !shared.at.equals(at))
        {
            if (shared != null)
            {
                shared.close();
            }
            shared = new PeopleStore(context.getApplicationContext(), at);
        }
        return shared.getWritableDatabase();
    }

    /**
     * Changes go into a log beside the file first: a tick is one short write, and a power cut leaves either all of a
     * change or none of it.
     */
    @Override
    public void onConfigure(SQLiteDatabase db)
    {
        db.enableWriteAheadLogging();
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onOpen(SQLiteDatabase db)
    {
        db.execSQL("PRAGMA synchronous=NORMAL");
    }

    @Override
    public void onCreate(SQLiteDatabase db)
    {
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY, kind TEXT NOT NULL, name TEXT NOT NULL, "
                   + "icon TEXT NOT NULL)");
        db.execSQL("CREATE TABLE members (in_group INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, "
                   + "person INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, "
                   + "PRIMARY KEY (in_group, person))");
        db.execSQL("CREATE TABLE tags (id INTEGER PRIMARY KEY, name TEXT NOT NULL, icon TEXT NOT NULL, "
                   + "made_by INTEGER NOT NULL, home TEXT NOT NULL, from_day INTEGER NOT NULL, "
                   + "until_day INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE title_users (title TEXT NOT NULL, user INTEGER NOT NULL REFERENCES users(id) "
                   + "ON DELETE CASCADE, PRIMARY KEY (title, user))");
        db.execSQL("CREATE TABLE title_tags (title TEXT NOT NULL, tag INTEGER NOT NULL REFERENCES tags(id) "
                   + "ON DELETE CASCADE, PRIMARY KEY (title, tag))");
        // A rule gives its folder's titles to one user or one tag; each title once, so taking it off again holds.
        db.execSQL("CREATE TABLE folder_rules (id INTEGER PRIMARY KEY, folder TEXT NOT NULL, name TEXT NOT NULL, "
                   + "place TEXT NOT NULL, user INTEGER REFERENCES users(id) ON DELETE CASCADE, "
                   + "tag INTEGER REFERENCES tags(id) ON DELETE CASCADE)");
        db.execSQL("CREATE TABLE rule_titles (rule INTEGER NOT NULL REFERENCES folder_rules(id) ON DELETE CASCADE, "
                   + "title TEXT NOT NULL, PRIMARY KEY (rule, title))");
        // A suggestion that was skipped never comes back: "tag:4", "user:2" or, for a new tag, its subject.
        db.execSQL("CREATE TABLE skipped (title TEXT NOT NULL, what TEXT NOT NULL, PRIMARY KEY (title, what))");
        // Who watched each play, from the start.
        db.execSQL("CREATE TABLE plays (id INTEGER PRIMARY KEY, user INTEGER NOT NULL, title TEXT NOT NULL, "
                   + "played_at INTEGER NOT NULL, finished INTEGER NOT NULL)");
        db.execSQL("INSERT INTO users (id, kind, name, icon) VALUES (1, 'person', 'Me', 'Person')");
        db.execSQL("INSERT INTO users (id, kind, name, icon) VALUES (2, 'guest', 'Guest', 'Guest')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int from, int to)
    {
        throw new IllegalStateException("Unknown users and tags schema " + from);
    }
}
