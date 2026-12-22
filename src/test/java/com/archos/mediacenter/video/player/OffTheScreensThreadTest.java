package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.FrameLayout;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.utils.SubtitleDiscovery;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Executor;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** The health check (0.160.3) listed the files read on the screen's own thread; these are the ones that could wait. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class OffTheScreensThreadTest
{
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    /** R292: the player asks the app for its settings; asked for through itself, Android looked on the disk again. */
    @Test public void thePlayerTakesItsSettingsFromTheApp()
    {
        Application app = RuntimeEnvironment.getApplication();
        AtomicInteger looked = new AtomicInteger();
        Context own = new ContextWrapper(app) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode)
            {
                looked.incrementAndGet();
                return super.getSharedPreferences(name, mode);
            }
        };
        PlayerService service = new PlayerService();
        ReflectionHelpers.callInstanceMethod(ContextWrapper.class, service, "attachBaseContext",
                                             ReflectionHelpers.ClassParameter.from(Context.class, own));
        assertSame(app.getSharedPreferences("player", 0), service.getSharedPreferences("player", 0));
        assertEquals(0, looked.get());
    }

    /** R292: where the chapters are kept is looked up when they are read, not as the player opens. */
    @Test public void openingThePlayerDoesNotLookForItsChapters()
    {
        AtomicInteger looked = new AtomicInteger();
        new ChaptersDbClient.HttpSource(new ContextWrapper(RuntimeEnvironment.getApplication()) {
            @Override public File getCacheDir()
            {
                looked.incrementAndGet();
                return super.getCacheDir();
            }
        }, new okhttp3.OkHttpClient());
        assertEquals(0, looked.get());
    }

    /** Home's hero asked the drive about the file each time it turned: a sleeping USB drive held the page up. */
    @Test public void aVideosSubtitleFactsAreFoundWithoutAskingItsDrive() throws Exception
    {
        File file = folder.newFile("Fixture Film (2026).mkv");
        Video video = mock(Video.class);
        when(video.getFilePath()).thenReturn(file.getPath());
        when(video.getFileUri()).thenReturn(Uri.fromFile(file));
        when(video.getSize()).thenReturn(1000L);
        String first = SubtitleDiscovery.fileKey(video);
        assertTrue(file.setLastModified(1_000_000_000_000L));
        assertEquals("the key needs nothing from the drive", first, SubtitleDiscovery.fileKey(video));
        assertTrue(file.delete());
        assertEquals(first, SubtitleDiscovery.fileKey(video));
    }

    @Test public void theForeignPartsFileIsReadOnAWorkerAndShownAfterwards() throws Exception
    {
        FrameLayout root = new FrameLayout(RuntimeEnvironment.getApplication());
        AtomicReference<ForeignPartsOverlay> shown = new AtomicReference<>();
        ForeignPartsOverlay.start(root, Uri.fromFile(foreignParts()), null, () -> 1500, () -> true, shown::set);
        assertNull("nothing is read while the first picture is on its way", shown.get());
        settle(ForeignPartsOverlay.class, "WORKER");
        assertNotNull(shown.get());
        assertEquals(1, root.getChildCount());
        shown.get().stop();
    }

    @Test public void aForeignPartsFileReadTooLateIsNotShownOverTheNextVideo() throws Exception
    {
        FrameLayout root = new FrameLayout(RuntimeEnvironment.getApplication());
        AtomicReference<ForeignPartsOverlay> shown = new AtomicReference<>();
        ForeignPartsOverlay.start(root, Uri.fromFile(foreignParts()), null, () -> 1500, () -> false, shown::set);
        settle(ForeignPartsOverlay.class, "WORKER");
        assertNull(shown.get());
        assertEquals(0, root.getChildCount());
    }

    @Test public void theNowPlayingPictureFollowsTheWords() throws Exception
    {
        File poster = folder.newFile("poster.png");
        try (FileOutputStream out = new FileOutputStream(poster))
        {
            Bitmap.createBitmap(4, 6, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        PlayerService service = Robolectric.buildService(PlayerService.class).get();
        MediaSession session = mock(MediaSession.class);
        ArgumentCaptor<MediaMetadata> told = ArgumentCaptor.forClass(MediaMetadata.class);
        VideoDbInfo film = new VideoDbInfo(Uri.parse("file:///fixture.mkv"));
        film.scraperTitle = "Fixture Film";
        film.scraperCover = poster.getPath();
        ReflectionHelpers.setField(service, "mHandler", new Handler(Looper.getMainLooper()));
        ReflectionHelpers.setField(service, "mSession", session);
        ReflectionHelpers.setField(service, "mVideoInfo", film);
        ReflectionHelpers.callInstanceMethod(service, "updateNowPlayingMetadata");
        verify(session).setMetadata(told.capture());
        MediaMetadata words = told.getValue();
        assertEquals("Fixture Film", words.getString(MediaMetadata.METADATA_KEY_TITLE));
        assertNull("the poster is not read on the screen's thread", words.getBitmap(MediaMetadata.METADATA_KEY_ART));
        settle(NowPlayingCard.class, "ASIDE");
        verify(session, times(2)).setMetadata(told.capture());
        assertNotNull(told.getValue().getBitmap(MediaMetadata.METADATA_KEY_ART));
    }

    private File foreignParts() throws Exception
    {
        File video = folder.newFile("Fixture Film (2026).mkv");
        File forced = folder.newFile("Fixture Film (2026).en.forced.srt");
        String words = "1\n00:00:01,000 --> 00:00:02,000\nWhere is the station?\n";
        Files.write(forced.toPath(), words.getBytes(StandardCharsets.UTF_8));
        return video;
    }

    /** Until everything asked of that worker is done, and what it posted has been shown. */
    private static void settle(Class<?> owner, String name) throws Exception
    {
        Executor worker = ReflectionHelpers.getStaticField(owner, name);
        CountDownLatch done = new CountDownLatch(1);
        worker.execute(done::countDown);
        assertTrue(done.await(60, TimeUnit.SECONDS));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
}
