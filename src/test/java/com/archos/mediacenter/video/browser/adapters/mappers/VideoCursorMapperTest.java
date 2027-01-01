package com.archos.mediacenter.video.browser.adapters.mappers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.database.MatrixCursor;
import android.provider.BaseColumns;
import android.provider.MediaStore;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediaprovider.video.VideoStore.MediaColumns;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;
import com.archos.mediascraper.BaseTags;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;
import java.util.Map;

/** #389 (R460) and #388: each of a library row's facts lands where it belongs. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class VideoCursorMapperTest
{
    private static final long SIZE = 9_000_000_000L;

    private final Map<String, Object> row = new LinkedHashMap<>();

    private Object read()
    {
        MatrixCursor cursor = new MatrixCursor(row.keySet().toArray(new String[0]));
        cursor.addRow(row.values());
        cursor.moveToFirst();
        VideoCursorMapper mapper = new VideoCursorMapper();
        mapper.bindColumns(cursor);
        return mapper.bind(cursor);
    }

    private void aFile(int type)
    {
        row.put(BaseColumns._ID, 7);
        row.put(VideoColumns.ARCHOS_MEDIA_SCRAPER_TYPE, type);
        row.put(MediaColumns.DATA, "smb://nas.example/films/harbour.mkv");
        row.put(LibraryRows.COLUMN_NAME, "Blue Harbour");
        row.put(LibraryRows.COLUMN_COVER_PATH, "/fixture/harbour.jpg");
        row.put(LibraryRows.COLUMN_PLOT, "A lighthouse.");
        row.put(LibraryRows.COLUMN_DATE, 2024);
        row.put(LibraryRows.COLUMN_RATING, 7.6f);
        row.put(VideoColumns.SCRAPER_CONTENT_RATING, "12");
        row.put(VideoColumns.SCRAPER_ONLINE_ID, 42);
        row.put(VideoColumns.SCRAPER_MOVIE_ID, 5);
        row.put(VideoColumns.SCRAPER_EPISODE_ID, 6);
        row.put(VideoColumns.SCRAPER_E_SEASON, 2);
        row.put(VideoColumns.SCRAPER_E_EPISODE, 3);
        row.put(VideoColumns.SCRAPER_E_NAME, "The Lamp");
        row.put(VideoColumns.SCRAPER_E_PICTURE, "");
        row.put(VideoColumns.SCRAPER_TITLE, "Quiet Shore");
        row.put(VideoColumns.SIZE, SIZE);
        row.put(VideoColumns.DURATION, 5_400_000);
        row.put(VideoColumns.BOOKMARK, 60_000);
        row.put(VideoColumns.ARCHOS_BOOKMARK, 0);
        row.put(VideoColumns.ARCHOS_LAST_TIME_PLAYED, 1_793_620_800L);
        row.put(VideoColumns.SUBTITLE_COUNT_EXTERNAL, 1);
        row.put(VideoColumns.ARCHOS_VIDEO_STEREO, 0);
        row.put(VideoColumns.ARCHOS_VIDEO_DEFINITION, 0);
        row.put(VideoColumns.ARCHOS_TRAKT_SEEN, 0);
        row.put(VideoColumns.ARCHOS_TRAKT_LIBRARY, 0);
        row.put(VideoColumns.ARCHOS_HIDDEN_BY_USER, 0);
        row.put(VideoColumns.NOVA_PINNED, 0);
        row.put(VideoColumns.ARCHOS_CALCULATED_VIDEO_FORMAT, "HEVC");
        row.put(VideoColumns.ARCHOS_CALCULATED_BEST_AUDIOTRACK_FORMAT, "TrueHD");
        row.put(VideoColumns.ARCHOS_GUESSED_VIDEO_FORMAT, "x264");
        row.put(VideoColumns.ARCHOS_GUESSED_AUDIO_FORMAT, "AC3");
        row.put(MediaStore.Video.VideoColumns.WIDTH, "3840");
        row.put(MediaStore.Video.VideoColumns.HEIGHT, "1600");
    }

    private static void measured(Video video)
    {
        assertEquals("what was measured, not what the name says", "HEVC", video.getCalculatedVideoFormat());
        assertEquals("TrueHD", video.getCalculatedBestAudioFormat());
        assertEquals(3840, video.getMeasuredWidth());
        assertEquals(1600, video.getMeasuredHeight());
        assertEquals("past two thousand million bytes", SIZE, video.getSize());
        assertEquals(5_400_000, video.getDurationMs());
        assertEquals(60_000, video.getResumeMs());
        assertFalse(video.isUserHidden());
        assertFalse(video.isWatched());
    }

    @Test
    public void aFilm()
    {
        aFile(BaseTags.MOVIE);
        Movie film = (Movie) read();
        measured(film);
        assertEquals("Blue Harbour", film.getName());
        assertEquals(2024, film.getYear());
        assertEquals(42, film.getOnlineId());
        assertEquals("file:///fixture/harbour.jpg", film.getPosterUri().toString());
    }

    @Test
    public void anEpisode()
    {
        aFile(BaseTags.TV_SHOW);
        Episode episode = (Episode) read();
        measured(episode);
        assertEquals("The Lamp", episode.getName());
        assertEquals("Quiet Shore", episode.getShowName());
        assertEquals(2, episode.getSeasonNumber());
        assertEquals(3, episode.getEpisodeNumber());
    }

    @Test
    public void aFileNotMatchedYet()
    {
        aFile(0);
        Video video = (Video) read();
        assertSame(Video.class, video.getClass());
        measured(video);
    }

    @Test
    public void whatIsNotKnownStaysUnknown()
    {
        aFile(BaseTags.MOVIE);
        row.put(MediaStore.Video.VideoColumns.WIDTH, null);
        row.put(MediaStore.Video.VideoColumns.HEIGHT, "not a number");
        row.put(VideoColumns.ARCHOS_CALCULATED_VIDEO_FORMAT, null);
        row.put(LibraryRows.COLUMN_COVER_PATH, "");
        row.put(VideoColumns.ARCHOS_HIDDEN_BY_USER, 1);
        Movie film = (Movie) read();
        assertNull("the name's guess doesn't pass for a measure", film.getCalculatedVideoFormat());
        assertNull(film.getPosterUri());
        assertTrue(film.isUserHidden());
        assertEquals("nothing measured", 0, Math.max(0, film.getMeasuredWidth()));
        assertEquals("nothing measured", 0, Math.max(0, film.getMeasuredHeight()));
    }
}
