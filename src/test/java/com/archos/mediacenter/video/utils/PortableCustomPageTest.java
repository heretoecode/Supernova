package com.archos.mediacenter.video.utils;

import android.app.Application;
import android.content.*;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.CustomLibraryPage;
import com.archos.mediacenter.video.utils.backup.PortableCustomPage;
import java.util.*;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks portable custom page filters round-trip and reject injected credentials or unsupported collections. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PortableCustomPageTest {
    private Context scope(String prefix) {
        return new ContextWrapper(RuntimeEnvironment.getApplication()) {
            @Override
            public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences(prefix + "-" + name, mode);
            }
            @Override
            public Context getApplicationContext() {
                return this;
            }
        };
    }

    @Test
    public void completePageFiltersRoundTripAndFranchiseIsNotLegacyCollections() throws Exception {
        Context source = scope("source"), target = scope("target");
        CustomLibraryPage page = new CustomLibraryPage();
        page.name = "Crime / Drama";
        page.icon = "TV Shows";
        page.type = "tv";
        page.genres.addAll(Set.of("Crime", "Drama"));
        page.allGenres = true;
        page.watched = "progress";
        page.year = 2025;
        page.rating = 7.5;
        page.language = "eng";
        page.studio = "Studio";
        page.collection = "Provider franchise";
        page.view = "list";
        page.sort = "added";
        page.descending = true;
        assertTrue(page.save(source));
        JSONObject payload = PortableCustomPage.export(source);
        assertFalse(payload.getJSONObject("page").has("collection"));
        assertEquals("Provider franchise", payload.getJSONObject("page").getString("franchise"));
        var targetPrefs = PreferenceManager.getDefaultSharedPreferences(target);
        targetPrefs.edit().putString("auth_token", "CANARY").putString("preview_library_1_genre", "Comedy").commit();
        Map<String, ?> before = targetPrefs.getAll();
        SharedPreferences.Editor staged = PortableCustomPage.replace(target, payload);
        assertEquals(before, targetPrefs.getAll());
        assertTrue(staged.commit());
        assertEquals(page.encode(), CustomLibraryPage.load(target).encode());
        assertEquals("CANARY", targetPrefs.getString("auth_token", ""));
        assertEquals("Comedy", targetPrefs.getString("preview_library_1_genre", ""));
        PortableCustomPage.replace(target, new JSONObject().put("schema", 1).put("page", JSONObject.NULL)).commit();
        assertNull(CustomLibraryPage.load(target));
        assertTrue(targetPrefs.contains("auth_token"));
        assertEquals("Comedy", targetPrefs.getString("preview_library_1_genre", ""));
    }

    /** #370: up to four pages, each with where it shows, what narrows it and its place among the others. */
    @Test
    public void everyPageComesBackInItsPlace() throws Exception {
        Context source = scope("source"), target = scope("target");
        CustomLibraryPage first = new CustomLibraryPage();
        first.name = "Little Ones";
        first.folders.add(new CustomLibraryPage.Folder("smb://attic/Cartoons/", "Cartoons", "attic"));
        first.folders.add(new CustomLibraryPage.Folder("smb://person:CANARY@attic/Hidden/", "Hidden", "attic"));
        assertTrue(first.save(source));
        CustomLibraryPage second = new CustomLibraryPage();
        second.id = "2";
        second.name = "Documentaries";
        second.topBar = false;
        second.home = true;
        second.genres.add("Documentary");
        assertTrue(second.save(source));
        JSONObject payload = PortableCustomPage.export(source);
        assertFalse(payload.toString().contains("CANARY"));
        assertTrue(PortableCustomPage.replace(target, payload).commit());
        List<CustomLibraryPage> back = CustomLibraryPage.all(target);
        assertEquals(2, back.size());
        assertEquals("Little Ones", back.get(0).name);
        assertEquals(1, back.get(0).folders.size());
        assertEquals(second.id, back.get(1).id);
        assertFalse(back.get(1).topBar);
        assertTrue(back.get(1).home);
        assertEquals(Set.of("Documentary"), back.get(1).genres);
    }

    /** R337: a page called "The Secret: ..." stopped every backup, the daily one too. */
    @Test
    public void aPagesNameNeverStopsTheBackup() throws Exception {
        Context source = scope("source");
        CustomLibraryPage page = new CustomLibraryPage();
        page.name = "The Secret: CANARY films";
        page.studio = "smb://person:CANARY@host/share";
        assertTrue(page.save(source));
        JSONObject saved = PortableCustomPage.export(source).getJSONObject("page");
        assertEquals("The Secret", saved.getString("name"));
        assertEquals("", saved.getString("studio"));
        PortableCustomPage.replace(scope("target"), PortableCustomPage.export(source));
    }

    @Test
    public void injectedCredentialLocationOrLegacyCollectionPayloadIsRejectedBeforeMutation() throws Exception {
        Context source = scope("source"), target = scope("target");
        CustomLibraryPage page = new CustomLibraryPage();
        assertTrue(page.save(source));
        JSONObject good = PortableCustomPage.export(source);
        var prefs = PreferenceManager.getDefaultSharedPreferences(target);
        Map<String, ?> before = prefs.getAll();
        for (String key : List.of("credentials", "user_collection", "putio")) {
            JSONObject bad = new JSONObject(good.toString());
            bad.getJSONObject("page").put(key, "CANARY");
            try {
                PortableCustomPage.replace(target, bad);
                fail();
            } catch (JSONException expected) {
            }
            assertEquals(before, prefs.getAll());
        }
        JSONObject missing = new JSONObject().put("schema", 1).put("credentials", "CANARY");
        try {
            PortableCustomPage.replace(target, missing);
            fail();
        } catch (JSONException expected) {
        }
        assertEquals(before, prefs.getAll());
        JSONObject bad = new JSONObject(good.toString());
        bad.getJSONObject("page").put("name", "smb://person:CANARY@host/share");
        try {
            PortableCustomPage.replace(target, bad);
            fail();
        } catch (JSONException expected) {
        }
        assertEquals(before, prefs.getAll());
    }
}
