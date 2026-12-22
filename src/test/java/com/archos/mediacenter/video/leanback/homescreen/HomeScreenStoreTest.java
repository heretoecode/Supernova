package com.archos.mediacenter.video.leanback.homescreen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentValues;
import android.content.Intent;

import androidx.tvprovider.media.tv.TvContractCompat.Channels;
import androidx.tvprovider.media.tv.TvContractCompat.PreviewPrograms;

import com.archos.mediacenter.video.leanback.homescreen.HomeScreenStore.There;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** #78: what Supernova writes to Android's home screen, and that it only writes what changed. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public final class HomeScreenStoreTest
{
    private FakeHomeScreen android;
    private HomeScreenStore store;

    @Before
    public void setUp()
    {
        android = FakeHomeScreen.install();
        store = new HomeScreenStore(RuntimeEnvironment.getApplication());
    }

    private static ContentValues title(String key, String name)
    {
        ContentValues title = new ContentValues();
        title.put(PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID, key);
        title.put(PreviewPrograms.COLUMN_TITLE, name);
        return title;
    }

    private static List<ContentValues> titles(String... names)
    {
        List<ContentValues> titles = new ArrayList<>();
        for (String name : names)
        {
            titles.add(title("v" + name.hashCode(), name));
        }
        return titles;
    }

    @Test
    public void aNewRowHasItsNameItsTileAndAWayIntoSupernova()
    {
        There row = store.add("recent", "Supernova · Recently Added", new Intent("open"));
        ContentValues written = android.named("Supernova · Recently Added");
        assertEquals(Channels.TYPE_PREVIEW, written.getAsString(Channels.COLUMN_TYPE));
        assertTrue(written.getAsString(Channels.COLUMN_APP_LINK_INTENT_URI).contains("action=open"));
        assertEquals("led by Supernova's tile", 1, android.logos);
        assertFalse("not there until Android has its yes", store.rows().get("recent").seen);
        android.allow("Supernova · Recently Added");
        assertTrue(store.rows().get("recent").seen);
        assertEquals(row.id, store.rows().get("recent").id);
    }

    @Test
    public void novasOldRowsGo()
    {
        ContentValues old = new ContentValues();
        old.put(Channels.COLUMN_DISPLAY_NAME, "Recently added");
        android.insert(Channels.CONTENT_URI, old);
        old.put(Channels.COLUMN_INTERNAL_PROVIDER_ID, "42");
        android.insert(Channels.CONTENT_URI, old);
        store.add("recent", "Supernova · Recently Added", new Intent());
        assertEquals(1, store.rows().size());
        assertEquals(List.of("Supernova · Recently Added"), android.rowNames());
    }

    @Test
    public void onlyWhatChangedIsWritten()
    {
        There row = store.add("recent", "Row", new Intent());
        assertEquals(3, store.titles(row, titles("Flow", "Anora", "Conclave")));
        assertEquals(List.of("Flow", "Anora", "Conclave"), android.names("Row"));
        int before = android.writes;
        assertEquals(0, store.titles(row, titles("Flow", "Anora", "Conclave")));
        assertEquals("nothing at all", before, android.writes);
        // One goes, and those below it move up: only their places are written.
        store.titles(row, titles("Flow", "Conclave"));
        assertEquals(List.of("Flow", "Conclave"), android.names("Row"));
        store.titles(row, titles("Conclave", "Flow", "Nosferatu"));
        assertEquals(List.of("Conclave", "Flow", "Nosferatu"), android.names("Row"));
    }

    @Test
    public void offTakesEverythingAway()
    {
        store.titles(store.add("recent", "Row", new Intent()), titles("Flow", "Anora"));
        store.playNext(titles("Flow"));
        assertEquals("a row and Play Next's one", 2, store.clear());
        assertTrue(android.channels.isEmpty());
        assertTrue(android.programs.isEmpty());
        assertTrue(android.playNext.isEmpty());
        assertEquals(0, store.clear());
    }
}
