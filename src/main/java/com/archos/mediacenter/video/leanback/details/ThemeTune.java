package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileUtils;
import com.archos.mediacenter.filecoreextension.upnp2.FileEditorFactoryWithUpnp;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.regex.Pattern;

/**
 * Settings › Audio › Theme music (#367, F12; off): the tune in the show's own folder (theme.mp3, as other players
 * keep it), once and softly, while the show's page is open. It stops as the page is left or something else plays.
 */
public final class ThemeTune
{
    public static final String KEY = "supernova_theme_music";
    public static final String OFF = "off";
    public static final String QUIET = "quiet";
    public static final String NORMAL = "normal";

    private static final String[] NAMES = {"theme.mp3", "theme.m4a", "theme.ogg", "theme.flac"};
    private static final Pattern SEASON =
        Pattern.compile("(?i)(season|series|staffel|saison|temporada|stagione|specials|extras|s)[ ._-]*\\d*");
    private static final long LARGEST = 20L * 1024 * 1024;
    private static final int STEP_MS = 50;
    private static final int STEPS = 20;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final AudioManager.OnAudioFocusChangeListener focus = change -> {
        if (change < 0)
        {
            stop();
        }
    };
    private boolean asked;
    private boolean open;
    private MediaPlayer player;
    private float volume;
    private Runnable released;

    static float loudness(Context context)
    {
        String choice = PreferenceManager.getDefaultSharedPreferences(context).getString(KEY, OFF);
        return NORMAL.equals(choice) ? .4f : QUIET.equals(choice) ? .15f : 0;
    }

    /** The page is in front, and {@code file} is one of the show's; the tune plays once each time a page is opened. */
    void begin(Context context, Uri file)
    {
        open = true;
        if (asked || file == null || loudness(context) == 0)
        {
            return;
        }
        asked = true;
        Context app = context.getApplicationContext();
        BackgroundWork.run(() -> {
            File tune = fetch(app, file);
            if (tune != null)
            {
                main.post(() -> play(app, tune));
            }
        });
    }

    void stop()
    {
        open = false;
        MediaPlayer playing = player;
        player = null;
        if (playing != null)
        {
            fade(playing, 1, STEPS);
        }
    }

    /** In the folder of the file, or the one above where that is a season's. */
    static File fetch(Context context, Uri file)
    {
        Uri folder = FileUtils.getParentUrl(file);
        File found = folder == null ? null : copied(context, folder);
        String name = folder == null ? null : FileUtils.getName(folder);
        if (found != null || name == null || !SEASON.matcher(name).matches())
        {
            return found;
        }
        Uri above = FileUtils.getParentUrl(folder);
        return above == null ? null : copied(context, above);
    }

    private static File copied(Context context, Uri folder)
    {
        for (String name : NAMES)
        {
            FileEditor tune = FileEditorFactoryWithUpnp.getFileEditorForUrl(FileUtils.buildChildUri(folder, name),
                                                                            context);
            if (!tune.exists())
            {
                continue;
            }
            File copy = new File(context.getCacheDir(), "theme-tune" + name.substring(name.lastIndexOf('.')));
            try (InputStream in = tune.getInputStream(); OutputStream out = new FileOutputStream(copy))
            {
                byte[] buffer = new byte[16384];
                long total = 0;
                for (int read = in.read(buffer); read != -1 && total < LARGEST; read = in.read(buffer))
                {
                    out.write(buffer, 0, read);
                    total += read;
                }
                return copy;
            }
            catch (Exception unreadable)
            {
                Diagnostics.error("theme_tune_unreadable", unreadable);
                return null;
            }
        }
        return null;
    }

    @SuppressWarnings("deprecation") // the newer way of asking for the sound needs Android 8
    private void play(Context app, File tune)
    {
        AudioManager sound = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        float loud = loudness(app);
        if (!open || player != null || loud == 0 || sound == null || sound.isMusicActive() ||
            sound.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT) !=
                AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        {
            return;
        }
        MediaPlayer made = new MediaPlayer();
        try
        {
            made.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            made.setDataSource(tune.getPath());
            made.setVolume(loud, loud);
            made.setOnCompletionListener(done -> stop());
            made.setOnErrorListener((failed, what, extra) -> {
                stop();
                return true;
            });
            made.setOnPreparedListener(MediaPlayer::start);
            made.prepareAsync();
            player = made;
            released = () -> sound.abandonAudioFocus(focus);
            volume = loud;
        }
        catch (IOException | RuntimeException unplayable)
        {
            Diagnostics.error("theme_tune_unplayable", unplayable);
            made.release();
            sound.abandonAudioFocus(focus);
        }
    }

    /** Down over a second, then gone; a page left for the player is silent well before the film starts. */
    private void fade(MediaPlayer playing, int step, int steps)
    {
        float left = volume * (steps - step) / steps;
        try
        {
            playing.setVolume(left, left);
        }
        catch (IllegalStateException over)
        {
            step = steps;
        }
        if (step >= steps)
        {
            playing.release();
            released.run();
            return;
        }
        int next = step + 1;
        main.postDelayed(() -> fade(playing, next, steps), STEP_MS);
    }
}
