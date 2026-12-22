package com.archos.mediacenter.video.player;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.net.Uri;
import android.os.Handler;
import com.archos.filecorelibrary.FileUtils;
import com.archos.mediacenter.utils.BitmapUtils;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.R;
import com.archos.mediaprovider.video.ScanRest;
import com.archos.mediaprovider.video.VideoStore;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * What Android's now-playing card says about the video: its words at once, its picture a moment later. Small files are
 * read and written beside playback here, in the order asked, never on the screen's own thread (0.160.3).
 */
final class NowPlayingCard
{
    static final Executor ASIDE = Executors.newSingleThreadExecutor();

    private NowPlayingCard()
    {
    }

    /** `playing` answers with the video that plays when asked, so a late picture never lands on the next video. */
    static void tell(Context context, Handler screen, MediaSession session, Uri uri, Supplier<VideoDbInfo> playing)
    {
        VideoDbInfo shown = playing.get();
        if (session == null || shown == null)
            return;
        String title = shown.scraperTitle != null ? shown.scraperTitle : shown.title;
        if (title == null)
            title = FileUtils.getFileNameWithoutExtension(uri);
        MediaMetadata.Builder card = new MediaMetadata.Builder();
        card.putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, title);
        card.putString(MediaMetadata.METADATA_KEY_TITLE, title);
        card.putString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI, shown.scraperCover);
        session.setMetadata(card.build());
        Context app = context.getApplicationContext();
        ASIDE.execute(() -> {
            Bitmap picture = picture(app, shown);
            screen.post(() -> {
                if (playing.get() != shown)
                    return;
                card.putBitmap(MediaMetadata.METADATA_KEY_ART, picture);
                session.setMetadata(card.build());
            });
        });
    }

    /** The video's poster, or a picture from the video itself, or the plain one. */
    private static Bitmap picture(Context app, VideoDbInfo video)
    {
        boolean poster = video.scraperCover != null && !video.scraperCover.isEmpty();
        Bitmap found = null;
        if (poster)
        {
            found = BitmapUtils.decodeSampledBitmapFromFile(video.scraperCover, 512, 512);
        }
        else if (video.id >= 0)
        {
            BitmapFactory.Options half = new BitmapFactory.Options();
            half.inSampleSize = 2;
            found = VideoStore.Video.Thumbnails.getThumbnail(app.getContentResolver(), video.id,
                                                             VideoStore.Video.Thumbnails.MINI_KIND, half);
        }
        return found != null ? found : BitmapFactory.decodeResource(app.getResources(), R.drawable.widget_default_video);
    }

    /** P96's mark, "a video plays", which keeps automatic scans away: it is a file. */
    static void markPlaying(Context context, boolean playing)
    {
        Context app = context.getApplicationContext();
        ASIDE.execute(() -> ScanRest.playing(app, playing));
    }
}
