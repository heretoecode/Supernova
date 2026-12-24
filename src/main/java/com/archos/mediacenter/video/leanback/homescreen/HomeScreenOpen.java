package com.archos.mediacenter.video.leanback.homescreen;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.BaseColumns;

import com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.MainActivityLeanback;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.details.PreviewShowActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsFragment;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.utils.PlayUtils;

/**
 * OK on a title of Supernova's on the Shield's home screen (HOME_SCREEN_ROWS.md, `04`): Play Next plays from where you
 * left off, any other row opens Details, and one that has gone opens Home and says so. Whoever the row was for is who
 * is watching then. It draws nothing itself; a question the player asks first ("Watch without Alex?") shows over it.
 */
public final class HomeScreenOpen extends Activity
{
    /** On what is opened from here: Back leads to the home screen ({@link HomeScreen#closing}). */
    static final String FROM_HERE = "supernova_from_home_screen";
    static final String GONE = "supernova_home_screen_gone";
    static final String GONE_WORDS = "That title isn’t in your library any more";
    private static final String VIDEO = "video";
    private static final String KEY = "key";
    private static final String USER = "user";
    private static final String SECRET = "secret";
    /** After a question is closed with Back: nothing was opened, so this goes too. */
    private static final long NOTHING_MS = 600;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable nothing = this::nothingOpened;
    private long askedAt;
    private boolean opened;
    private boolean asking;

    static Intent play(Context context, long video, long user)
    {
        return ours(context, user, "play/" + video).putExtra(VIDEO, video);
    }

    /** {@code key} is the library's own: "v" and a file's number, or "s" and a show's. */
    public static Intent details(Context context, String key, long user)
    {
        return ours(context, user, "details/" + key).putExtra(KEY, key);
    }

    /**
     * Android tells two cards apart by their flags and address only, never by what else they carry: without these the
     * second card brought back the first one's page as it was left (R423).
     */
    private static Intent ours(Context context, long user, String what)
    {
        return new Intent(context, HomeScreenOpen.class)
            .setData(Uri.parse("supernova://home-screen/" + what))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(USER, user)
            .putExtra(SECRET, HomeScreen.secret(context));
    }

    @Override
    protected void onCreate(Bundle saved)
    {
        super.onCreate(saved);
        askedAt = SystemClock.elapsedRealtime();
        if (saved != null)
        {
            // Android closed Supernova meanwhile: what was opened is there again by itself.
            finish();
            return;
        }
        if (!HomeScreen.secret(this).equals(getIntent().getStringExtra(SECRET)))
        {
            open(new Intent(this, MainActivityLeanback.class));
            return;
        }
        // After this page has started, so Supernova's own "back after a long while" comes before the row's user.
        main.post(this::asRowsUser);
    }

    private void asRowsUser()
    {
        long user = getIntent().getLongExtra(USER, 0);
        if (People.of(this).user(user) == null)
        {
            find();
            return;
        }
        UserSwitch.to(this, user, this::find);
    }

    private void find()
    {
        long video = getIntent().getLongExtra(VIDEO, 0);
        String key = getIntent().getStringExtra(KEY);
        new Thread(() -> {
            Video playable = video > 0 ? video(this, video) : null;
            Intent details = playable == null && key != null ? page(this, key) : null;
            main.post(() -> {
                if (!isFinishing() && !isDestroyed())
                {
                    show(playable, details);
                }
            });
        }, "SupernovaHomeScreenOpen").start();
    }

    private void show(Video playable, Intent details)
    {
        Diagnostics.event("home_screen_opened", "how", getIntent().hasExtra(VIDEO) ? "play" : "details", "found",
                          playable != null || details != null, "elapsed_ms",
                          SystemClock.elapsedRealtime() - askedAt);
        if (playable != null)
        {
            asking = true;
            PlayUtils.startVideo(this, playable, PlayerActivity.RESUME_FROM_LAST_POS, false, -1, null, -1);
        }
        else if (details != null)
        {
            open(details);
        }
        else
        {
            open(new Intent(this, MainActivityLeanback.class).putExtra("preview_tab", 0).putExtra(GONE, true));
        }
    }

    private void open(Intent page)
    {
        startActivity(page);
    }

    /** Everything opened from here, the player included, knows where Back leads. */
    @Override
    public void startActivityForResult(Intent intent, int request, Bundle options)
    {
        opened = true;
        super.startActivityForResult(intent.putExtra(FROM_HERE, true), request, options);
        if (request < 0)
        {
            finish();
        }
    }

    /** Another player of the owner's has closed. */
    @Override
    protected void onActivityResult(int request, int result, Intent data)
    {
        super.onActivityResult(request, result, data);
        leave();
    }

    @Override
    public void onWindowFocusChanged(boolean focused)
    {
        super.onWindowFocusChanged(focused);
        main.removeCallbacks(nothing);
        if (focused && asking)
        {
            main.postDelayed(nothing, NOTHING_MS);
        }
    }

    private void nothingOpened()
    {
        if (!opened && hasWindowFocus())
        {
            leave();
        }
    }

    private void leave()
    {
        moveTaskToBack(true);
        finish();
    }

    /** The file with this number; null when it isn't in the library any more. */
    static Video video(Context context, long id)
    {
        try (Cursor rows = LibraryRows.copies(id).read(context))
        {
            if (rows == null)
            {
                return null;
            }
            VideoCursorMapper mapper = new VideoCursorMapper();
            mapper.bindColumns(rows);
            while (rows.moveToNext())
            {
                Video one = (Video) mapper.bind(rows);
                if (one.getId() == id)
                {
                    return one;
                }
            }
        }
        return null;
    }

    private static Intent page(Context context, String key)
    {
        if (!key.matches("[vs][0-9]{1,18}"))
        {
            return null;
        }
        long id = Long.parseLong(key.substring(1));
        if (key.charAt(0) == 'v')
        {
            // Whole, as from every page of Supernova's: Details doesn't look titles up by their number (R377).
            Video title = video(context, id);
            return title == null ? null
                : new Intent(context, VideoDetailsActivity.class).putExtra(VideoDetailsFragment.EXTRA_VIDEO, title);
        }
        try (Cursor show = LibraryRows.show(id).read(context))
        {
            // Its counts are one line even when there is nothing to count.
            boolean there = show != null && show.moveToFirst()
                && show.getLong(show.getColumnIndexOrThrow(BaseColumns._ID)) == id;
            return there ? PreviewShowActivity.intent(context, id) : null;
        }
    }

    /** Home, opened because a title had gone, says so once. */
    public static void sayGone(Activity home)
    {
        Intent intent = home.getIntent();
        if (intent != null && intent.hasExtra(GONE))
        {
            intent.removeExtra(GONE);
            home.getWindow().getDecorView().post(() -> PreviewNotice.show(home, GONE_WORDS, false));
        }
    }
}
