package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.people.TraktAccounts;
import com.archos.mediacenter.video.people.Viewer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Signing in to Trakt with a code: asks for one, waits while you confirm it on your phone, and keeps the sign-in. The
 * pop-up in Settings and the Add a Trakt list window each show it in their own way. Signing in turns no switch on
 * (RULES §18b).
 */
public final class TraktCode
{
    /** What shows the code. Every call comes on the main thread, and none after {@link #stop}. */
    public interface Face
    {
        void asking();

        void code(String code, Bitmap qr);

        void failed(String why);

        void ranOut();

        void signedIn(String user);
    }

    /** Trakt's side of it; a test puts its own in its place. */
    interface Service
    {
        Trakt.deviceCode code() throws Exception;

        /** Null while it hasn't been confirmed yet. */
        Trakt.accessToken confirmed(String device) throws Exception;
    }

    static volatile Service service = new Service()
    {
        @Override
        public Trakt.deviceCode code() throws Exception
        {
            return Trakt.generateDeviceCode();
        }

        @Override
        public Trakt.accessToken confirmed(String device) throws Exception
        {
            return Trakt.exchangeDeviceCodeForAccessToken(device);
        }
    };

    private final Context context;
    /** Whose account it will be (USERS_TAGS.md): usually whoever is watching. */
    private final long user;
    private final SharedPreferences prefs;
    private final Face face;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
        task -> new Thread(task, "SupernovaTraktCode"));
    private Trakt.deviceCode current;
    /** On the device's own running clock: setting the time doesn't end a code early, nor keep it for ever. */
    private long expires;
    private boolean polling;
    /** Each new code bumps this, so an older code's answers are ignored. */
    private int generation;

    public TraktCode(Context context, Face face)
    {
        this(context, Viewer.id(context), face);
    }

    public TraktCode(Context context, long user, Face face)
    {
        this.user = user;
        this.context = context;
        this.face = face;
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static boolean signedIn(Context context)
    {
        return Trakt.isSignedIn(PreferenceManager.getDefaultSharedPreferences(context));
    }

    public void newCode()
    {
        polling = false;
        int asked = ++generation;
        face.asking();
        Diagnostics.event("trakt_code_asked");
        worker.execute(() -> {
            Trakt.deviceCode made = null;
            String problem = null;
            try
            {
                made = service.code();
            }
            catch (Trakt.AccountLockedError locked)
            {
                problem = "This Trakt account is locked";
            }
            catch (Exception unavailable)
            {
                problem = "Trakt couldn't be reached · New code tries again";
            }
            Trakt.deviceCode result = made;
            Bitmap qr = made == null ? null : SettingsAboutPage.qr(SettingsTraktPage.activateLink(made.user_code));
            String failure = problem;
            main.post(() -> {
                if (asked == generation)
                {
                    show(result, qr, failure, asked);
                }
            });
        });
    }

    private void show(Trakt.deviceCode made, Bitmap qr, String failure, int asked)
    {
        if (made == null)
        {
            face.failed(failure == null ? "No code came back · New code tries again" : failure);
            return;
        }
        current = made;
        face.code(made.user_code, qr);
        expires = SystemClock.elapsedRealtime() + made.expires_in * 1000L;
        polling = true;
        poll(asked);
    }

    private void poll(int asked)
    {
        main.postDelayed(() -> {
            if (!polling || asked != generation || current == null)
            {
                return;
            }
            if (SystemClock.elapsedRealtime() >= expires)
            {
                polling = false;
                face.ranOut();
                return;
            }
            String device = current.device_code;
            worker.execute(() -> {
                Trakt.accessToken token = null;
                try
                {
                    token = service.confirmed(device);
                }
                catch (Exception notYet)
                {
                    // Not signed in yet, or Trakt busy: ask again at the next interval.
                }
                Trakt.accessToken done = token;
                main.post(() -> {
                    if (asked != generation)
                    {
                        return;
                    }
                    if (done != null && done.access_token != null)
                    {
                        finish(done);
                    }
                    else
                    {
                        poll(asked);
                    }
                });
            });
        }, Math.max(1, current.interval) * 1000L);
    }

    /** As Trakt's own sign-in did: keep the tokens, turn no switch on (RULES §18b), sync once. */
    private void finish(Trakt.accessToken token)
    {
        stop();
        if (user != Viewer.id(context))
        {
            TraktAccounts.keep(context, user, token);
            Diagnostics.event("trakt_signed_in");
            face.signedIn(null);
            return;
        }
        // Step 5 (NOVA 8576e38): tokens, a fresh playback account and collection sync off, in one call. A new
        // account replacing an old one starts its own fresh sync; otherwise sync once here.
        boolean replacing = Trakt.isSignedIn(prefs);
        Trakt.completeSignIn(context, token);
        if (!replacing)
        {
            new TraktService.Client(context, null, false).sync(0);
        }
        Diagnostics.event("trakt_signed_in");
        face.signedIn(Trakt.getUserFromPreferences(prefs));
    }

    /** No more answers, and no more codes: the code's own window has gone. */
    public void stop()
    {
        polling = false;
        generation++;
        worker.shutdown();
    }
}
