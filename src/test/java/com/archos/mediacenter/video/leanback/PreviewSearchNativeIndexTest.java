package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Looper;
import android.widget.TextView;
import com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.browser.loader.SearchVideoLoader;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.archos.mediaprovider.DbHolder;
import com.archos.mediaprovider.video.*;
import com.archos.mediascraper.BaseTags;
import java.time.Duration;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;
import org.robolectric.shadows.ShadowContentResolver;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/** Actual native SQLite views/projections and the real async search path, with in-process provider transport. */
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewSearchNativeIndexTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void originalTitleCastAndStudioComeFromTheNativeIndex() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        DbHolder database = new DbHolder(new VideoOpenHelper(app));
        ScraperProvider.hookUriMatcher(new UriMatcher(UriMatcher.NO_MATCH));
        ScraperProvider scraper = new ScraperProvider(app, database);
        ContentProvider provider = new ContentProvider() {
            @Override
            public boolean onCreate() {
                return true;
            }
            @Override
            public String getType(Uri uri) {
                return null;
            }
            @Override
            public Cursor query(Uri uri, String[] columns, String where, String[] args, String order) {
                if (uri.getAuthority().equals(ScraperStore.AUTHORITY))
                    return scraper.query(uri, columns, where, args, order);
                return database.get().query(VideoOpenHelper.VIDEO_VIEW_NAME, columns, where, args, null, null, order);
            }
            @Override
            public Uri insert(Uri uri, ContentValues values) {
                throw new AssertionError("Search must be read only");
            }
            @Override
            public int update(Uri uri, ContentValues values, String where, String[] args) {
                throw new AssertionError("Search must be read only");
            }
            @Override
            public int delete(Uri uri, String where, String[] args) {
                throw new AssertionError("Search must be read only");
            }
        };
        provider.attachInfo(app, null);
        ShadowContentResolver.registerProviderInternal(VideoStore.AUTHORITY, provider);
        ShadowContentResolver.registerProviderInternal(ScraperStore.AUTHORITY, provider);
        ContentValues file = new ContentValues();
        file.put("_id", 77);
        file.put("remote_id", 77);
        file.put("_data", "file:///Movies/sample.mkv");
        file.put("title", "Sample filename");
        file.put("mime_type", "video/x-matroska");
        file.put("duration", 100000);
        file.put("media_type", 3);
        file.put(VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_TYPE, BaseTags.MOVIE);
        file.put(VideoStore.Video.VideoColumns.ARCHOS_HIDDEN_BY_USER, 0);
        database.get().insertOrThrow("files", null, file);
        long id = 77;
        ContentValues tags = new ContentValues();
        tags.put(ScraperStore.Movie.VIDEO_ID, id);
        tags.put(ScraperStore.Movie.ONLINE_ID, 550);
        tags.put(ScraperStore.Movie.NAME, "The Local Film");
        tags.put(ScraperStore.Movie.ORIGINAL_TITLE, "Le Film Original");
        tags.put(ScraperStore.Movie.ACTORS_FORMATTED, "Actual Actor");
        tags.put(ScraperStore.Movie.STUDIOS_FORMATTED, "Actual Studio");
        assertNotNull("Native movie insert", scraper.insert(ScraperStore.Movie.URI.BASE, tags));
        try (Cursor indexed = database.get().rawQuery("SELECT count(*) FROM video", null)) {
            assertTrue(indexed.moveToFirst());
            assertEquals(1, indexed.getInt(0));
        }
        try (Cursor original = app.getContentResolver().query(ScraperStore.Movie.URI.ALL,
                 new String[] {
                     "_id", ScraperStore.Movie.ORIGINAL_TITLE
                 }, null, null, null)) {
            assertNotNull(original);
            assertTrue("Native original title row", original.moveToFirst());
            assertEquals("Le Film Original", original.getString(1));
        }
        SearchVideoLoader all =
            new SearchVideoLoader(app);
        all.setQuery("");
        try (Cursor nativeFiles = app.getContentResolver().query(
                 all.getUri(), all.getProjection(), all.getSelection(), all.getSelectionArgs(), all.getSortOrder())) {
            assertNotNull(nativeFiles);
            assertTrue("Native search loader row", nativeFiles.moveToFirst());
            var mapper = new VideoCursorMapper();
            mapper.bindColumns(nativeFiles);
            assertTrue("Native mapped movie",
                mapper.bind(nativeFiles) instanceof Movie);
        }
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        PreviewSearch search = new PreviewSearch(host.get(), 0, null);
        try {
            host.get().setContentView(search);
            PreviewPagesTest.layout(search);
            assertTrue(search.isAttachedToWindow());
            // R151 (owner, 12 Dec): a studio is not a person and never matches (R145R153SearchTest.studiosAreNotPeople).
            for (String query : new String[] {
                "film original", "actual actor"
            }) {
                search.acceptVoice(query);
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300));
                long until = System.nanoTime() + 3_000_000_000L;
                List<?> results;
                do {
                    Thread.sleep(20);
                    Shadows.shadowOf(Looper.getMainLooper()).idle();
                    results = ReflectionHelpers.getField(search, "items");
                } while (results.isEmpty() && System.nanoTime() < until);
                TextView status = ReflectionHelpers.getField(search, "status");
                assertEquals("Native indexed query: " + query + " (" + status.getText() + ")", 1, results.size());
                Object result = results.get(0);
                Video video =
                    ReflectionHelpers.getField(result, "video");
                assertEquals(id, video.getId());
                search.acceptVoice("");
                Shadows.shadowOf(Looper.getMainLooper()).idle();
            }
        } finally {
            host.pause().stop().destroy();
            database.close();
        }
    }
}
