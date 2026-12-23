package com.archos.mediacenter.video.leanback.homescreen;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import androidx.tvprovider.media.tv.TvContractCompat;
import androidx.tvprovider.media.tv.TvContractCompat.Channels;
import androidx.tvprovider.media.tv.TvContractCompat.PreviewPrograms;
import androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms;

import org.robolectric.Robolectric;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledFuture;

/**
 * Android's own store of what apps have on the home screen, in memory: a row stays unseen until somebody says yes, and
 * like the real one it refuses an app that asks with a condition.
 */
public final class FakeHomeScreen extends ContentProvider
{
    final Map<Long, ContentValues> channels = new TreeMap<>();
    final Map<Long, ContentValues> programs = new TreeMap<>();
    final Map<Long, ContentValues> playNext = new TreeMap<>();
    int writes;
    int logos;
    boolean broken;
    private long next = 1;

    public static FakeHomeScreen install()
    {
        ProviderInfo info = new ProviderInfo();
        info.authority = TvContractCompat.AUTHORITY;
        info.grantUriPermissions = true;
        return Robolectric.buildContentProvider(FakeHomeScreen.class).create(info).get();
    }

    /**
     * Nothing goes on into the next test: an update that is booked goes, and one that is running ends. An answer can
     * book or start another update, so both are looked at until a round finds nothing left over; an update that began
     * as a test ended waited half a minute for a main thread that had been emptied, and failed the next one.
     */
    public static void quiet() throws InterruptedException
    {
        for (int round = 0; round < 3; round++)
        {
            ended("ANSWERS");
            ScheduledFuture<?> booked = ReflectionHelpers.getStaticField(HomeScreen.class, "next");
            if (booked != null)
            {
                booked.cancel(false);
            }
            ended("UPDATES");
        }
    }

    private static void ended(String worker) throws InterruptedException
    {
        ExecutorService all = ReflectionHelpers.getStaticField(HomeScreen.class, worker);
        SlowLibrary.waitFor(all.submit(() -> {
        })::isDone);
    }

    // What somebody does with the remote.

    /** Yes to Android's question about this row. */
    public void allow(String name)
    {
        named(name).put(Channels.COLUMN_BROWSABLE, 1);
    }

    /** The row taken off under Android's "Customise channels". */
    public void takeOff(String name)
    {
        named(name).put(Channels.COLUMN_BROWSABLE, 0);
    }

    /** Which row Android's question is about. */
    public String asked(Intent question)
    {
        long id = question.getLongExtra(TvContractCompat.EXTRA_CHANNEL_ID, -1);
        return channels.get(id).getAsString(Channels.COLUMN_DISPLAY_NAME);
    }

    /** "Remove from Play Next". */
    void takeOut(String title)
    {
        for (ContentValues program : playNext.values())
        {
            if (title.equals(program.getAsString(WatchNextPrograms.COLUMN_TITLE)))
            {
                program.put(WatchNextPrograms.COLUMN_BROWSABLE, 0);
                return;
            }
        }
        throw new AssertionError(title + " isn't in Play Next: " + playNextTitles());
    }

    // What is there.

    ContentValues named(String name)
    {
        for (ContentValues channel : channels.values())
        {
            if (name.equals(channel.getAsString(Channels.COLUMN_DISPLAY_NAME)))
            {
                return channel;
            }
        }
        throw new AssertionError("No row " + name + ": " + rowNames());
    }

    public List<String> rowNames()
    {
        List<String> names = new ArrayList<>();
        channels.values().forEach(row -> names.add(row.getAsString(Channels.COLUMN_DISPLAY_NAME)));
        return names;
    }

    /** As the home screen orders them: the heaviest first. */
    List<ContentValues> titles(String row)
    {
        long id = named(row).getAsLong(Channels._ID);
        List<ContentValues> titles = new ArrayList<>();
        for (ContentValues program : programs.values())
        {
            if (program.getAsLong(PreviewPrograms.COLUMN_CHANNEL_ID) == id)
            {
                titles.add(program);
            }
        }
        titles.sort(Comparator.comparingInt((ContentValues title) ->
                                                title.getAsInteger(PreviewPrograms.COLUMN_WEIGHT)).reversed());
        return titles;
    }

    public List<String> names(String row)
    {
        return words(titles(row), PreviewPrograms.COLUMN_TITLE);
    }

    public List<String> playNextTitles()
    {
        return words(new ArrayList<>(playNext.values()), WatchNextPrograms.COLUMN_TITLE);
    }

    ContentValues playNext(String title)
    {
        for (ContentValues program : playNext.values())
        {
            if (title.equals(program.getAsString(WatchNextPrograms.COLUMN_TITLE)))
            {
                return program;
            }
        }
        throw new AssertionError(title + " isn't in Play Next: " + playNextTitles());
    }

    static List<String> words(List<ContentValues> titles, String column)
    {
        List<String> words = new ArrayList<>();
        titles.forEach(title -> words.add(title.getAsString(column)));
        return words;
    }

    // The provider.

    private Map<Long, ContentValues> table(Uri uri)
    {
        if (broken)
        {
            throw new IllegalArgumentException("Unknown URL " + uri);
        }
        String table = uri.getPathSegments().get(0);
        return table.equals("channel") ? channels : table.equals("preview_program") ? programs : playNext;
    }

    @Override
    public boolean onCreate()
    {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] columns, String selection, String[] args, String order)
    {
        if (selection != null)
        {
            throw new SecurityException("Selection not allowed for " + uri);
        }
        MatrixCursor found = new MatrixCursor(columns);
        String channel = uri.getQueryParameter(TvContractCompat.PARAM_CHANNEL);
        for (ContentValues row : table(uri).values())
        {
            if (channel != null && !channel.equals(row.getAsString(PreviewPrograms.COLUMN_CHANNEL_ID)))
            {
                continue;
            }
            Object[] values = new Object[columns.length];
            for (int i = 0; i < columns.length; i++)
            {
                values[i] = row.get(columns[i]);
            }
            found.addRow(values);
        }
        return found;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values)
    {
        writes++;
        ContentValues row = new ContentValues(values);
        long id = next++;
        row.put(Channels._ID, id);
        row.put(Channels.COLUMN_BROWSABLE, table(uri) == channels ? 0 : 1);
        table(uri).put(id, row);
        return ContentUris.withAppendedId(uri, id);
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] args)
    {
        writes++;
        ContentValues row = table(uri).get(ContentUris.parseId(uri));
        if (row == null)
        {
            return 0;
        }
        row.putAll(values);
        return 1;
    }

    @Override
    public int delete(Uri uri, String selection, String[] args)
    {
        writes++;
        long id = ContentUris.parseId(uri);
        if (table(uri) == channels)
        {
            programs.values().removeIf(title -> title.getAsLong(PreviewPrograms.COLUMN_CHANNEL_ID) == id);
        }
        return table(uri).remove(id) == null ? 0 : 1;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException
    {
        try
        {
            logos++;
            File logo = File.createTempFile("logo", ".png", getContext().getCacheDir());
            return ParcelFileDescriptor.open(logo, ParcelFileDescriptor.parseMode(mode));
        }
        catch (IOException unwritable)
        {
            throw new FileNotFoundException(unwritable.getMessage());
        }
    }

    @Override
    public String getType(Uri uri)
    {
        return null;
    }
}
