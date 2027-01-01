package com.archos.mediacenter.video.people;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.diagnostics.DiagnosticRedactor;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediaprovider.video.VideoProvider;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.ViewerProgress;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Progress, watched state, Continue Watching and Trakt are per user (USERS_TAGS.md › How it behaves), in the library's
 * real database: what one user sees or does is never another's.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class UserSwitchTest
{
    private static final String SALT = "smb://nas/films/Salt.mkv";
    private static final String TIDE = "smb://nas/films/Tide.mkv";
    private static final Uri FILES = VideoStore.Video.Media.EXTERNAL_CONTENT_URI;
    private static final String PLACE = VideoStore.Video.VideoColumns.BOOKMARK;
    private static final String PLAYED = VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED;
    private static final String SEEN = VideoStore.Video.VideoColumns.ARCHOS_TRAKT_SEEN;

    private Application app;
    private SharedPreferences prefs;
    private long me;
    private long alex;

    @Before
    public void meAndAlex()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        prefs.edit().clear().commit();
        Robolectric.setupContentProvider(VideoProvider.class, VideoStore.AUTHORITY);
        People.reread();
        me = Person.FIRST;
        alex = People.of(app).addPerson("Alex", "Rocket").id;
        file(SALT);
        file(TIDE);
        nobodyHasWatchedAnything();
        assertEquals(me, UserSwitch.settle(app));
    }

    /** The library's own file outlives a test. */
    private void nobodyHasWatchedAnything()
    {
        Bundle fresh = new Bundle();
        fresh.putLong(ViewerProgress.ONLY, me);
        fresh.putLong(ViewerProgress.FORGET, me);
        app.getContentResolver().call(FILES, ViewerProgress.CALL, null, fresh);
        UserSwitch.startedAgain();
    }

    private void file(String path)
    {
        ContentValues values = new ContentValues();
        values.put("_data", path);
        values.put("_display_name", path.substring(path.lastIndexOf('/') + 1));
        values.put("title", path);
        values.put("_size", 2_100_000_000L);
        values.put("media_type", 3);
        app.getContentResolver().insert(Uri.parse("content://" + VideoStore.AUTHORITY + "/raw/files_scanned"), values);
    }

    private void set(String path, String column, long value)
    {
        ContentValues values = new ContentValues();
        values.put(column, value);
        assertEquals(1, app.getContentResolver().update(FILES, values, "_data=?", new String[] {path}));
    }

    private long get(String path, String column)
    {
        try (Cursor row = app.getContentResolver().query(FILES, new String[] {column}, "_data=?",
                                                         new String[] {path}, null))
        {
            assertTrue(row != null && row.moveToFirst());
            return row.getLong(0);
        }
    }

    private long number(String path)
    {
        return get(path, "_id");
    }

    private void watching(long user)
    {
        assertTrue(UserSwitch.now(app, user));
        assertEquals(user, Viewer.id(app));
    }

    /** Android can't write the settings: a folder stands where the file goes, as if the drive were full. */
    private void nothingCanBeWritten() throws Exception
    {
        File kept = new File(app.getDataDir(), "shared_prefs/" + app.getPackageName() + "_preferences.xml");
        File before = new File(kept.getPath() + ".bak");
        assertTrue(before.exists() || before.createNewFile());
        assertTrue(!kept.exists() || kept.delete());
        assertTrue(new File(kept, "full").mkdirs());
        assertFalse(prefs.edit().putBoolean("anything", true).commit());
    }

    @Test
    public void aFullDriveStillSwitchesForNow() throws Exception
    {
        nothingCanBeWritten();
        watching(alex);
        Viewer.setFirst(app, me);
        UserSwitch.open(app);
        assertEquals("nor does the app fail to open", me, Viewer.id(app));
    }

    @Test
    public void whatWasWatchedBeforeUsersArrivedIsMine()
    {
        set(SALT, PLACE, 1_234_000);
        watching(alex);
        assertEquals("others start fresh", 0, get(SALT, PLACE));
        watching(me);
        assertEquals(1_234_000, get(SALT, PLACE));
    }

    @Test
    public void eachUserKeepsTheirOwnPlaceAndWatchedState()
    {
        set(SALT, PLACE, 600_000);
        set(SALT, PLAYED, 1_790_000_000L);
        set(TIDE, SEEN, 1);
        watching(alex);
        assertEquals(0, get(SALT, PLAYED));
        assertEquals(0, get(TIDE, SEEN));
        set(SALT, PLACE, 90_000);
        set(SALT, SEEN, 1);
        watching(me);
        assertEquals(600_000, get(SALT, PLACE));
        assertEquals(1_790_000_000L, get(SALT, PLAYED));
        assertEquals(0, get(SALT, SEEN));
        assertEquals(1, get(TIDE, SEEN));
        watching(alex);
        assertEquals(90_000, get(SALT, PLACE));
        assertEquals(1, get(SALT, SEEN));
    }

    @Test
    public void switchedOffHalfWayTheLibraryCatchesUpBeforeItIsRead()
    {
        set(SALT, PLACE, 600_000);
        watching(alex);
        set(SALT, PLACE, 90_000);
        // The settings changed hands and named the new user, then the power went: the library is still Alex's.
        prefs.edit().putLong(Viewer.NOW, me).commit();
        UserSwitch.startedAgain();
        assertEquals(90_000, get(SALT, PLACE));
        assertEquals("the library says whose it is", me, UserSwitch.settle(app));
        assertEquals(600_000, get(SALT, PLACE));
    }

    /** A film's own page and the player read the library by themselves, before any page of titles has. */
    @Test
    public void switchedOffHalfWayBackTheLibraryCatchesUpAsSupernovaStarts() throws Exception
    {
        set(SALT, PLACE, 600_000);
        watching(alex);
        set(SALT, PLACE, 90_000);
        prefs.edit().putLong(Viewer.NOW, me).commit();
        UserSwitch.startedAgain();
        UserSwitch.open(app);
        ExecutorService worker = ReflectionHelpers.getStaticField(UserSwitch.class, "WORKER");
        worker.submit(() -> {
        }).get(60, TimeUnit.SECONDS);
        assertEquals(600_000, get(SALT, PLACE));
    }

    @Test
    public void aPersonsOwnSettingsGoWithThemAndTheDevicesStay()
    {
        prefs.edit().putString("preview_journey41:12", "on").putBoolean("supernova_viewed_9", true)
            .putInt("trakt_sync_flag", 3).putLong("PREFERENCE_LAST_TIME_VIDEO_PLAYED_UTC", 5L)
            .putStringSet("trakt_test_set", new HashSet<>(List.of("a", "b"))).putFloat("trakt_test_part", 0.5f)
            .putString("preview_home_rows41", "[]").commit();
        watching(alex);
        assertFalse(prefs.contains("preview_journey41:12"));
        assertFalse(prefs.contains("supernova_viewed_9"));
        assertEquals("Home's rows are the device's", "[]", prefs.getString("preview_home_rows41", null));
        assertFalse("Trakt never tracks until it is turned on",
                    prefs.getBoolean(Trakt.KEY_TRAKT_LIVE_SCROBBLING, true));
        watching(me);
        assertEquals("on", prefs.getString("preview_journey41:12", null));
        assertTrue(prefs.getBoolean("supernova_viewed_9", false));
        assertEquals(3, prefs.getInt("trakt_sync_flag", 0));
        assertEquals(5L, prefs.getLong("PREFERENCE_LAST_TIME_VIDEO_PLAYED_UTC", 0));
        assertEquals(Set.of("a", "b"), prefs.getStringSet("trakt_test_set", null));
        assertEquals(0.5f, prefs.getFloat("trakt_test_part", 0), 0);
    }

    private List<String> finishedBy(long... users)
    {
        Bundle ask = new Bundle();
        ask.putLongArray(ViewerProgress.FINISHED_BY, users);
        Bundle answer = app.getContentResolver().call(FILES, ViewerProgress.CALL, null, ask);
        List<String> found = new java.util.ArrayList<>();
        long[] days = answer.getLongArray(ViewerProgress.LAST_DAYS);
        for (int i = 0; i < days.length; i++)
        {
            found.add(answer.getStringArray(ViewerProgress.PATHS)[i] + " " + days[i]);
        }
        return found;
    }

    /** #365: the day is the last one's; a file somebody is in the middle of, again, isn't finished. */
    @Test
    public void whatEverybodyFinishedIsKnownWhoeverIsWatching()
    {
        set(SALT, PLACE, -2);
        set(SALT, PLAYED, 1_790_000_000L);
        set(TIDE, SEEN, 1);
        set(TIDE, PLAYED, 1_790_000_000L);
        assertEquals(List.of(), finishedBy(me, alex));
        assertEquals(2, finishedBy(me).size());
        watching(alex);
        assertEquals("never asked of nobody", List.of(), finishedBy());
        set(SALT, SEEN, 1);
        set(SALT, PLAYED, 1_790_500_000L);
        set(TIDE, SEEN, 1);
        set(TIDE, PLACE, 90_000);
        assertEquals(List.of(SALT + " 1790500000"), finishedBy(me, alex));
        watching(me);
        assertEquals(List.of(SALT + " 1790500000"), finishedBy(me, alex));
        watching(alex);
        set(SALT, PLAYED, 0);
        assertEquals("nobody knows when", List.of(SALT + " 0"), finishedBy(me, alex));
    }

    @Test
    public void eachUserHasTheirOwnTraktAccount()
    {
        prefs.edit().putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up-mine").putString(Trakt.KEY_TRAKT_USER, "mine")
            .commit();
        assertNull("nobody else's until they connect", TraktAccounts.name(app, alex));
        Trakt.accessToken token = new Trakt.accessToken();
        token.access_token = "made-up-alex";
        token.refresh_token = "made-up-refresh";
        TraktAccounts.keep(app, alex, token);
        assertEquals("connected, its name not known yet", "", TraktAccounts.name(app, alex));
        assertEquals("mine", TraktAccounts.name(app, me));
        assertEquals("made-up-mine", Trakt.getAccessTokenFromPreferences(prefs));
        watching(alex);
        assertEquals("made-up-alex", Trakt.getAccessTokenFromPreferences(prefs));
        assertFalse("connecting never starts tracking", prefs.getBoolean(Trakt.KEY_TRAKT_LIVE_SCROBBLING, true));
        assertEquals("mine", TraktAccounts.name(app, me));
        TraktAccounts.signOut(app, me);
        assertNull(TraktAccounts.name(app, me));
        assertEquals("only that one", "made-up-alex", Trakt.getAccessTokenFromPreferences(prefs));
    }

    @Test
    public void aSignInRenewedAsItsUserLeavesIsStillTheirs()
    {
        prefs.edit().putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up-old")
            .putString(Trakt.KEY_TRAKT_REFRESH_TOKEN, "made-up-spent").commit();
        Map<String, Object> renewed = Map.of(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up-new",
                                             Trakt.KEY_TRAKT_REFRESH_TOKEN, "made-up-next");
        watching(alex);
        UserSwitch.renewed(app, "made-up-spent"::equals, renewed);
        assertNull("nobody else gets it", Trakt.getAccessTokenFromPreferences(prefs));
        watching(me);
        assertEquals("made-up-new", Trakt.getAccessTokenFromPreferences(prefs));
        assertEquals("made-up-next", prefs.getString(Trakt.KEY_TRAKT_REFRESH_TOKEN, null));
        UserSwitch.renewed(app, "made-up-spent"::equals, Map.of(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up-late"));
        assertEquals("an answer to nobody's sign-in", "made-up-new", Trakt.getAccessTokenFromPreferences(prefs));
        UserSwitch.renewed(app, "made-up-next"::equals, Map.of(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up-back"));
        assertEquals("they were back before it came", "made-up-back", Trakt.getAccessTokenFromPreferences(prefs));
    }

    @Test
    public void aSignInKeptForSomeoneElseNeverReachesAReport()
    {
        prefs.edit().putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up-mine").commit();
        watching(alex);
        String key = UserSwitch.KEPT + me;
        assertTrue(prefs.getString(key, "").contains("made-up-mine"));
        assertEquals("[redacted]", DiagnosticRedactor.settingValue(key, prefs.getString(key, "")));
        assertTrue("and a switch isn't a hundred changed settings",
                   UserSwitch.swapped(key) && UserSwitch.swapped("preview_journey41:12"));
        assertFalse(UserSwitch.swapped("preview_home_rows41"));
    }

    @Test
    public void whatAGroupFinishesCountsForEveryMember()
    {
        long jo = People.of(app).addPerson("Jo", "Flower").id;
        watching(alex);
        set(SALT, PLACE, 90_000);
        set(SALT, VideoStore.Video.VideoColumns.ARCHOS_BOOKMARK, 40_000);
        watching(me);
        set(SALT, PLAYED, 1_790_000_000L);
        set(SALT, SEEN, 1);
        UserSwitch.watchedBy(app, Set.of(alex, jo), Set.of(number(SALT)));
        watching(alex);
        assertEquals("watched, no longer half-way through", -2, get(SALT, PLACE));
        assertEquals(1, get(SALT, SEEN));
        assertEquals(1_790_000_000L, get(SALT, PLAYED));
        assertEquals("their own mark stays", 40_000, get(SALT, VideoStore.Video.VideoColumns.ARCHOS_BOOKMARK));
        watching(jo);
        assertEquals(1, get(SALT, SEEN));
        assertEquals("only that film", 0, get(TIDE, SEEN));
    }

    @Test
    public void clearingGuestLeavesEveryoneElseAlone() throws Exception
    {
        long guest = People.of(app).guest().id;
        set(SALT, PLACE, 600_000);
        watching(guest);
        set(SALT, PLACE, 30_000);
        prefs.edit().putString("preview_journey41:12", "on").commit();
        UserSwitch.forget(app, guest);
        assertEquals("cleared while watching", 0, get(SALT, PLACE));
        assertFalse(prefs.contains("preview_journey41:12"));
        watching(me);
        assertEquals(600_000, get(SALT, PLACE));
        watching(guest);
        assertEquals(0, get(SALT, PLACE));
        assertFalse(app.getDatabasePath(ViewingHistory.database(guest)).exists());
    }

    @Test
    public void aDeletedUsersProgressIsGoneAndNoFileIs()
    {
        watching(alex);
        set(SALT, PLACE, 30_000);
        watching(me);
        UserSwitch.forget(app, alex);
        assertTrue(UserSwitch.kept(app, alex).length() == 0);
        watching(alex);
        assertEquals(0, get(SALT, PLACE));
        assertTrue(number(SALT) > 0 && number(TIDE) > 0);
    }

    @Test
    public void aCopyOnThisDeviceBringsWhatTheOthersWatched()
    {
        watching(alex);
        set(SALT, PLACE, 30_000);
        watching(me);
        String here = "/storage/drive/Movies/Salt.mkv";
        file(here);
        UserSwitch.copied(app, SALT, here);
        assertEquals(0, get(here, PLACE));
        watching(alex);
        assertEquals(30_000, get(here, PLACE));
    }

    @Test
    public void supernovaOpensAsTheDevicesDefaultUser() throws Exception
    {
        set(SALT, PLACE, 600_000);
        watching(alex);
        UserSwitch.open(app);
        assertEquals("at once, before any page is made", me, Viewer.id(app));
        assertEquals(me, UserSwitch.settle(app));
        assertEquals(600_000, get(SALT, PLACE));
        Viewer.setFirst(app, alex);
        UserSwitch.open(app);
        assertEquals(alex, Viewer.id(app));
    }

    @Test
    public void deletingTheGroupThisDeviceOpensAsLeavesMySettingsAlone() throws Exception
    {
        People people = People.of(app);
        long together = people.addGroup("Together", "Users", List.of(me, alex)).id;
        Viewer.setFirst(app, together);
        prefs.edit().putString("trakt_user", "someone").putString("preview_cw_dismiss:salt", "1").commit();
        for (Person one : people.delete(together, 0, Set.of()))
        {
            UserSwitch.gone(app, one.id, Viewer.first(app).id);
        }
        UserSwitch.open(app);
        assertEquals(me, Viewer.id(app));
        assertEquals("someone", prefs.getString("trakt_user", null));
        assertEquals("1", prefs.getString("preview_cw_dismiss:salt", null));
        assertTrue("this device opens as me now", Viewer.keepsNetworkPlaces(app));
    }

    @Test
    public void openingAsSomebodyWhoIsNoLongerThereLeavesMySettingsAlone()
    {
        Viewer.setFirst(app, 99);
        prefs.edit().putString("trakt_user", "someone").commit();
        UserSwitch.open(app);
        assertEquals("someone", prefs.getString("trakt_user", null));
        assertTrue(Viewer.keepsNetworkPlaces(app));
    }

    @Test
    public void onlyTheDefaultUsersPlaceIsKeptBesideANetworkFile()
    {
        assertTrue(Viewer.keepsNetworkPlaces(app));
        watching(alex);
        assertFalse("Alex would find somebody else's place there, or leave theirs", Viewer.keepsNetworkPlaces(app));
        watching(me);
        prefs.edit().putBoolean("network_bookmarks", false).commit();
        assertFalse(Viewer.keepsNetworkPlaces(app));
    }

    // Backup.

    private static final Set<BackupCategory> EVERYTHING = EnumSet.allOf(BackupCategory.class);

    private JSONObject backup(Set<BackupCategory> chosen) throws JSONException
    {
        JSONObject made = new JSONObject(PeopleBackup.export(app, chosen).toString());
        PeopleBackup.validate(made);
        return made;
    }

    /** This user stops a film (TMDB 42) here, as the player tells it. */
    private void stopped(long user, int position) throws Exception
    {
        watching(user);
        VideoDbInfo info = new VideoDbInfo();
        info.uri = Uri.parse(SALT);
        info.scraperMovieId = "42";
        info.resume = position;
        info.duration = 5_400_000;
        info.lastTimePlayed = 1_790_000_000L;
        ViewingHistory.record(app, info, false);
        ViewingHistory.awaitWrites();
        watching(me);
    }

    @Test
    public void usersAndTagsComeBackWithWhatEachOfThemWatched() throws Exception
    {
        People people = People.of(app);
        Tag classics = people.addTag("Classics", "Film reel", me);
        people.giveTo(Set.of("tmdb:movie:42"), alex, true);
        people.tag(Set.of("tmdb:movie:42"), classics.id, true);
        people.addRule("smb://nas/children/", "children", "NAS", alex, 0);
        stopped(alex, 30_000);
        prefs.edit().putString(UserSwitch.KEPT + alex, new JSONObject()
            .put(Trakt.KEY_TRAKT_ACCESS_TOKEN, new JSONArray().put("t").put("made-up-alex")).toString()).commit();
        JSONObject made = backup(EVERYTHING);
        assertFalse("no sign-ins in a backup", made.toString().contains("made-up-alex"));
        people.delete(alex, 0, Set.of(classics.id));
        UserSwitch.forget(app, alex);
        people.addPerson("Sam", "Dog");
        PeopleBackup.restore(app, made, true);
        People after = People.of(app);
        assertEquals("Alex", after.user(alex).name);
        assertEquals(3, after.users().size());
        assertEquals(Set.of(alex), after.usersOf("tmdb:movie:42"));
        assertEquals("Classics", after.tag(after.tagsOf("tmdb:movie:42").iterator().next()).name);
        assertEquals(1, after.rules().size());
        assertEquals(30_000, ViewingHistory.read(app, alex).get("tmdb:movie:42").position);
        assertFalse("Alex connects Trakt again", UserSwitch.kept(app, alex).has(Trakt.KEY_TRAKT_ACCESS_TOKEN));
        assertTrue("a number once used isn't given out again", after.addPerson("Jo", "Flower").id > alex);
    }

    @Test
    public void aBackupMadeAsAlexGivesTheRestoredHistoryToAlex() throws Exception
    {
        watching(alex);
        JSONObject made = backup(EVERYTHING);
        watching(me);
        PeopleBackup.restore(app, made, true);
        assertEquals(alex, Viewer.id(app));
        set(SALT, PLACE, 77_000);
        watching(me);
        assertEquals("Me's come from the backup, not from what was here", 0, get(SALT, PLACE));
    }

    @Test
    public void withoutTheHistoryEveryoneKeepsWhatTheyWatchedHere() throws Exception
    {
        JSONObject made = backup(EnumSet.of(BackupCategory.PEOPLE));
        assertEquals(0, made.getJSONObject("viewing").length());
        long sam = People.of(app).addPerson("Sam", "Dog").id;
        watching(alex);
        set(SALT, PLACE, 30_000);
        watching(me);
        PeopleBackup.restore(app, made, false);
        assertNull("Sam isn't in the backup", People.of(app).user(sam));
        watching(alex);
        assertEquals(30_000, get(SALT, PLACE));
    }

    @Test
    public void foldersGoOnlyWhereTheBackupMayNameThem() throws Exception
    {
        People.of(app).addRule("smb://nas/children/", "children", "NAS", alex, 0);
        assertFalse(backup(EnumSet.of(BackupCategory.PEOPLE)).toString().contains("children"));
        assertTrue(backup(EnumSet.of(BackupCategory.PEOPLE, BackupCategory.LOCATIONS)).toString()
                       .contains("children"));
    }

    @Test
    public void aSpoiltBackupChangesNothing() throws Exception
    {
        JSONObject made = backup(EVERYTHING);
        made.getJSONObject("people").getJSONArray("users").getJSONObject(0).put("shoe_size", 9);
        try
        {
            PeopleBackup.restore(app, made, true);
        }
        catch (java.io.IOException refused)
        {
            People.reread();
            assertEquals("Alex", People.of(app).user(alex).name);
            assertEquals(3, People.of(app).users().size());
            return;
        }
        throw new AssertionError("Restored a backup it can't read");
    }
}
