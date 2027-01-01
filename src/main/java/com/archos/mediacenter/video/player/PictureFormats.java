package com.archos.mediacenter.video.player;

import android.content.Context;
import android.content.SharedPreferences;

import com.archos.mediacenter.utils.videodb.VideoDbInfo;

/** #367, F7: the picture format changed in the player, kept for that film or show and for no other. */
final class PictureFormats
{
    static final String FILE = "supernova_picture_formats";

    private PictureFormats()
    {
    }

    /** What the format is kept under: the show, the film, or the file nobody has recognised. */
    static String title(VideoDbInfo video)
    {
        if (video == null)
        {
            return null;
        }
        if (video.isShow && video.scraperShowId != null)
        {
            return "show:" + video.scraperShowId;
        }
        if (video.scraperMovieId != null)
        {
            return "film:" + video.scraperMovieId;
        }
        return video.id > 0 ? "video:" + video.id : null;
    }

    private static SharedPreferences kept(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** The title's own format, or the one every title starts in. */
    static int of(Context context, VideoDbInfo video, int otherwise)
    {
        String title = title(video);
        return title == null ? otherwise : kept(context).getInt(title, otherwise);
    }

    static void keep(Context context, VideoDbInfo video, int format)
    {
        String title = title(video);
        if (title != null && !PrivateMode.isActive())
        {
            kept(context).edit().putInt(title, format).apply();
        }
    }
}
