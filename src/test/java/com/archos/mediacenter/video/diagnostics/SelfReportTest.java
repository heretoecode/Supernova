package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** 0.160.6 item 4: the report that saves itself after a crash, a freeze or a playback failure. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class SelfReportTest
{
    private static final long HOUR = 60L * 60 * 1000;
    private static final long WEEK = 7L * 24 * HOUR;
    private static final Object[] NONE = {};

    private Application app;
    private SharedPreferences state;
    private Downloads downloads;

    /** Android's Downloads list, as far as a report needs it. */
    public static final class Downloads extends ContentProvider
    {
        final Map<Long, ContentValues> kept = new LinkedHashMap<>();
        private long next = 1;

        @Override
        public boolean onCreate()
        {
            return true;
        }

        @Override
        public synchronized Uri insert(Uri uri, ContentValues values)
        {
            kept.put(next, new ContentValues(values));
            return Uri.withAppendedPath(uri, Long.toString(next++));
        }

        long add(String name, long addedUtc)
        {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.DATE_ADDED, addedUtc / 1000);
            return Long.parseLong(insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values).getLastPathSegment());
        }

        synchronized List<String> names()
        {
            List<String> names = new ArrayList<>();
            for (ContentValues values : kept.values())
                names.add(values.getAsString(MediaStore.MediaColumns.DISPLAY_NAME));
            return names;
        }

        @Override
        public synchronized Cursor query(Uri uri, String[] columns, String where, String[] arguments, String order)
        {
            assertEquals("newest first", MediaStore.MediaColumns.DATE_ADDED + " DESC", order);
            List<Map.Entry<Long, ContentValues>> rows = new ArrayList<>(kept.entrySet());
            rows.sort((a, b) -> Long.compare(added(b.getValue()), added(a.getValue())));
            MatrixCursor found = new MatrixCursor(columns);
            for (Map.Entry<Long, ContentValues> row : rows)
                found.addRow(new Object[] {row.getKey(),
                                           row.getValue().getAsString(MediaStore.MediaColumns.DISPLAY_NAME),
                                           added(row.getValue())});
            return found;
        }

        private static long added(ContentValues values)
        {
            Long seconds = values.getAsLong(MediaStore.MediaColumns.DATE_ADDED);
            return seconds == null ? System.currentTimeMillis() / 1000 : seconds;
        }

        @Override
        public synchronized int delete(Uri uri, String where, String[] arguments)
        {
            return kept.remove(Long.parseLong(uri.getLastPathSegment())) == null ? 0 : 1;
        }

        @Override
        public int update(Uri uri, ContentValues values, String where, String[] arguments)
        {
            return 1;
        }

        @Override
        public String getType(Uri uri)
        {
            return "application/zip";
        }

        @Override
        public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException
        {
            File file = new File(getContext().getCacheDir(), "report-" + uri.getLastPathSegment() + ".zip");
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_WRITE
                                                       | ParcelFileDescriptor.MODE_CREATE);
        }
    }

    @Before
    public void open()
    {
        app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        state = app.getSharedPreferences("made_up_session", Context.MODE_PRIVATE);
        downloads = Robolectric.setupContentProvider(Downloads.class, MediaStore.AUTHORITY);
        DiagnosticSelfReport.reset();
    }

    @After
    public void close()
    {
        DiagnosticSelfReport.reset();
        Diagnostics.setEnabled(app, false);
    }

    @Test
    public void onlyACrashAFreezeOrAPlaybackFailureAsksForOne()
    {
        assertEquals("a playback failure", DiagnosticSelfReport.trouble("player_error", NONE));
        assertEquals("a freeze", DiagnosticSelfReport.trouble("main_thread_freeze", NONE));
        assertEquals("a crash", DiagnosticSelfReport.trouble("previous_session_unclean_exit",
                                                             new Object[] {"last_page", "home", "reason", 4}));
        assertEquals("stopped answering", "a freeze",
                     DiagnosticSelfReport.trouble("previous_session_unclean_exit", new Object[] {"reason", 6}));
        assertEquals("", DiagnosticSelfReport.trouble("page_switch", NONE));
        assertEquals("", DiagnosticSelfReport.trouble("android_process_exit_user_stop", NONE));
    }

    @Test
    public void itWaitsForAQuietMomentAndIsNeverMoreThanOneAnHour()
    {
        long now = 1_000_000;
        long utc = 50 * WEEK;
        assertEquals("nothing happened", "", DiagnosticSelfReport.due(now, utc, 0, false, true));
        DiagnosticSelfReport.heard("main_thread_freeze", NONE, now);
        DiagnosticSelfReport.heard("player_error", NONE, now + 1_000);
        assertEquals("the minute after it belongs in it", "",
                     DiagnosticSelfReport.due(now + 30_000, utc, 0, false, true));
        assertEquals("never while something plays", "", DiagnosticSelfReport.due(now + 61_000, utc, 0, true, true));
        assertEquals("never while the remote is used", "",
                     DiagnosticSelfReport.due(now + 61_000, utc, 0, false, false));
        assertEquals("within the hour", "",
                     DiagnosticSelfReport.due(now + 61_000, utc, utc - HOUR + 1_000, false, true));
        assertEquals("the worse of the two names it", "a playback failure",
                     DiagnosticSelfReport.due(now + 61_000, utc, utc - HOUR, false, true));
        assertEquals("one at a time", "", DiagnosticSelfReport.due(now + 71_000, utc, 0, false, true));
    }

    /** #285: a report saved at 00:26 for a freeze at 23:37 looked like one about nothing. */
    @Test
    public void itSaysWhenTheTroubleWas()
    {
        java.util.Calendar then = java.util.Calendar.getInstance();
        then.set(2026, java.util.Calendar.DECEMBER, 24, 23, 37, 0);
        DiagnosticSelfReport.heard("previous_session_unclean_exit",
                                   new Object[] {"reason", 4, "exit_utc_ms", then.getTimeInMillis()}, 0);
        String trouble = DiagnosticSelfReport.due(61_000, WEEK, 0, false, true);
        assertEquals("a crash at 23-37", DiagnosticSelfReport.named(trouble));
    }

    @Test
    public void aClockSetBackDoesNotHoldItUp()
    {
        DiagnosticSelfReport.heard("player_error", NONE, 0);
        assertEquals("a playback failure",
                     DiagnosticSelfReport.due(61_000, WEEK, 2 * WEEK, false, true));
    }

    @Test
    public void itSavesItselfAndLeavesTheOwnersNextReportWhole() throws Exception
    {
        SharedPreferences before = ReflectionHelpers.getStaticField(Diagnostics.class, "sessionState");
        ReflectionHelpers.setStaticField(Diagnostics.class, "sessionState", state);
        try
        {
            state.edit().putLong(Diagnostics.LAST_REPORT, 12_345).commit();
            long old = System.currentTimeMillis() - 3 * WEEK;
            downloads.add("Supernova Diagnostics - 2026-01-01 10-00-00.zip", old);
            downloads.add("Supernova Diagnostics - 2026-01-01 11-00-00" + DiagnosticSelfReport.MARK + "a crash.zip", old);
            DiagnosticSelfReport.heard("player_error", NONE, 0);
            String trouble = DiagnosticSelfReport.due(61_000, WEEK, 0, false, true);
            DiagnosticSelfReport.save(app, state, trouble, 2 * WEEK);
            for (int i = 0; i < 200 && state.getLong(DiagnosticSelfReport.LAST, 0) == 0; i++)
                Thread.sleep(50);
            assertTrue("it says when", state.getLong(DiagnosticSelfReport.LAST, 0) > 0);
            List<String> names = downloads.names();
            assertEquals(names.toString(), 2, names.size());
            assertEquals("the owner's own is never trimmed", "Supernova Diagnostics - 2026-01-01 10-00-00.zip",
                         names.get(0));
            assertTrue(names.get(1), names.get(1).matches(".* - saved by itself after a playback failure at \\d\\d-\\d\\d\\.zip"));
            assertEquals("the owner's next report still starts at the owner's last", 12_345,
                         state.getLong(Diagnostics.LAST_REPORT, 0));
            assertTrue("and it holds a report", new File(app.getCacheDir(), "report-3.zip").length() > 500);
        }
        finally
        {
            ReflectionHelpers.setStaticField(Diagnostics.class, "sessionState", before);
        }
    }

    @Test
    public void noMoreThanTwentyAreKept()
    {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 24; i++)
            downloads.add("Supernova Diagnostics - " + i + DiagnosticSelfReport.MARK + "a freeze.zip", now - i * HOUR);
        assertEquals(4, DiagnosticSelfReport.trim(app.getContentResolver(), now, 2 * WEEK));
        assertEquals(20, downloads.names().size());
        assertTrue(downloads.names().contains("Supernova Diagnostics - 0 - saved by itself after a freeze.zip"));
        assertFalse(downloads.names().contains("Supernova Diagnostics - 23 - saved by itself after a freeze.zip"));
    }
}
