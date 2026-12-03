package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Services › Trakt (owner, 27 Nov 2026; SETTINGS.md, mock-ups `settings-v3/tv/11a` signed out, `11b` signed in): a page,
 * not a panel. Signed out: Trakt's own TV sign-in, "Go to trakt.tv/activate and enter" with the code large and one QR
 * code that opens that page with the code filled in; the page turns into the signed-in page by itself. Signed in: the
 * account, when it last synced, Sync now, Change account and Sign out. Signing in turns no switch on (RULES §18b).
 */
final class SettingsTraktPage extends LinearLayout
{
    static final String ACTIVATE = "https://trakt.tv/activate";
    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Trakt.deviceCode code;
    private long expires;
    private boolean polling;

    SettingsTraktPage(Context context)
    {
        super(context);
        setOrientation(VERTICAL);
        setPadding(dp(8), dp(4), dp(8), dp(8));
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        render();
    }

    static boolean signedIn(SharedPreferences prefs)
    {
        return Trakt.getAccessTokenFromPreferences(prefs) != null;
    }

    /** The QR code's link: Trakt's activate page with the code filled in. Pure. */
    static String activateLink(String userCode)
    {
        return ACTIVATE + "/" + userCode;
    }

    /** "Last synced 3 Dec 2026 · 12:40", or "Not synced yet". Pure. */
    static String lastSynced(long seconds)
    {
        if (seconds <= 0)
        {
            return "Not synced yet";
        }
        return "Last synced " + new SimpleDateFormat("d MMM yyyy · HH:mm", Locale.UK).format(new Date(seconds * 1000L));
    }

    private void render()
    {
        removeAllViews();
        if (signedIn(prefs))
        {
            signedInPage();
        }
        else
        {
            signedOutPage();
        }
    }

    /** `11b`: the account, last synced, what is kept in step, and the three actions. */
    private void signedInPage()
    {
        polling = false;
        String user = Trakt.getUserFromPreferences(prefs);
        add(text("Trakt", 24, Color.WHITE, true), 0);
        add(text(user == null || user.isEmpty() ? "Signed in" : "Signed in as " + user, 18, Color.WHITE, true), 16);
        TextView synced = text(lastSynced(prefs.getLong("trakt_last_sync", 0)), 15, 0xFFC9D3E6, false);
        synced.setTag("trakt.synced");
        add(synced, 6);
        add(text("Kept in step when its switch is on: what you watched, where you stopped, and your library. Lists "
                     + "and ratings will show here once there is real data to tune them with.",
                 14, 0xFFC9D3E6, false), 12);
        LinearLayout actions = new LinearLayout(getContext());
        actions.setOrientation(HORIZONTAL);
        actions.addView(button("Sync now", "trakt.sync", this::syncNow));
        actions.addView(button("Change account", "trakt.change", this::changeAccount), gap());
        actions.addView(button("Sign out", "trakt.signout", this::askSignOut), gap());
        add(actions, 24);
    }

    /** `11a`: the activate address, the code large, one QR code, and what happens next. */
    private void signedOutPage()
    {
        add(text("Trakt", 24, Color.WHITE, true), 0);
        add(text("Go to trakt.tv/activate and enter", 18, Color.WHITE, false), 16);
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView userCode = text("········", 44, Color.WHITE, true);
        userCode.setTag("trakt.code");
        userCode.setLetterSpacing(.12f);
        row.addView(userCode, new LayoutParams(0, -2, 1));
        ImageView qr = new ImageView(getContext());
        qr.setTag("trakt.qr");
        qr.setContentDescription("QR code to Trakt's activate page with the code filled in");
        qr.setBackgroundColor(Color.WHITE);
        int side = SettingsAboutPage.codeSide(getResources().getDisplayMetrics().heightPixels);
        row.addView(qr, new LayoutParams(side, side));
        add(row, 12);
        TextView status = text("Getting a code…", 15, 0xFFC9D3E6, false);
        status.setTag("trakt.status");
        add(status, 12);
        add(text("The QR code opens the page with the code filled in; it also lets you join Trakt. This page "
                     + "changes by itself once you have signed in.", 14, 0xFFC9D3E6, false), 6);
        LinearLayout actions = new LinearLayout(getContext());
        actions.addView(button("Get a new code", "trakt.newcode", this::newCode));
        add(actions, 24);
        newCode();
    }

    private void newCode()
    {
        polling = false;
        status("Getting a code…");
        worker.execute(() -> {
            Trakt.deviceCode made = null;
            String problem = null;
            try
            {
                made = Trakt.generateDeviceCode();
            }
            catch (Trakt.AccountLockedError locked)
            {
                problem = "This Trakt account is locked.";
            }
            catch (Exception unavailable)
            {
                problem = "Trakt couldn't be reached. Get a new code to try again.";
            }
            Trakt.deviceCode result = made;
            String failure = problem;
            main.post(() -> showCode(result, failure));
        });
    }

    private void showCode(Trakt.deviceCode made, String failure)
    {
        if (!isAttachedToWindow() && getParent() == null)
        {
            return;
        }
        TextView userCode = findViewWithTag("trakt.code");
        ImageView qr = findViewWithTag("trakt.qr");
        if (made == null || userCode == null)
        {
            status(failure == null ? "No code came back. Get a new code to try again." : failure);
            return;
        }
        code = made;
        userCode.setText(made.user_code);
        Bitmap image = SettingsAboutPage.qr(activateLink(made.user_code));
        if (qr != null && image != null)
        {
            qr.setImageBitmap(image);
        }
        status("Waiting for you to sign in…");
        expires = System.currentTimeMillis() + made.expires_in * 1000L;
        polling = true;
        poll();
    }

    private void poll()
    {
        if (!polling || code == null)
        {
            return;
        }
        main.postDelayed(() -> {
            if (!polling || code == null)
            {
                return;
            }
            if (System.currentTimeMillis() >= expires)
            {
                polling = false;
                status("The code ran out. Get a new code to try again.");
                return;
            }
            String device = code.device_code;
            worker.execute(() -> {
                Trakt.accessToken token = null;
                try
                {
                    token = Trakt.exchangeDeviceCodeForAccessToken(device);
                }
                catch (Exception notYet)
                {
                    // Not signed in yet, or Trakt busy: ask again at the next interval.
                }
                Trakt.accessToken done = token;
                main.post(() -> {
                    if (done != null && done.access_token != null)
                    {
                        signedIn(done);
                    }
                    else
                    {
                        poll();
                    }
                });
            });
        }, Math.max(1, code.interval) * 1000L);
    }

    /** As Trakt's own sign-in screen did: keep the tokens, turn no switch on (RULES §18b), then sync once. */
    private void signedIn(Trakt.accessToken token)
    {
        polling = false;
        Trakt.setAccessToken(prefs, token.access_token);
        Trakt.setRefreshToken(prefs, token.refresh_token);
        Trakt.setAccountLocked(prefs, false);
        prefs.edit().putBoolean(VideoPreferencesCommon.KEY_TRAKT_SYNC_COLLECTION, false).apply();
        new TraktService.Client(getContext(), null, false).sync(0);
        render();
        View first = findViewWithTag("trakt.sync");
        if (first != null)
        {
            first.requestFocus();
        }
    }

    private void syncNow()
    {
        new TraktService.Client(getContext(), null, false).sync(0);
        TextView synced = findViewWithTag("trakt.synced");
        if (synced != null)
        {
            synced.setText("Syncing… · " + lastSynced(prefs.getLong("trakt_last_sync", 0)));
        }
    }

    private void changeAccount()
    {
        signOut();
    }

    private void askSignOut()
    {
        PreviewDialog.message(getContext(), "Sign out of Trakt",
                              "Supernova stops keeping your watching in step with Trakt. What is on Trakt stays there.",
                              false, new String[] {"Stay signed in", "Sign out"}, 0, index -> {
                                  if (index == 1)
                                  {
                                      signOut();
                                  }
                              });
    }

    private void signOut()
    {
        Trakt.wipePreferences(prefs, false);
        Trakt.setAccessToken(prefs, null);
        new TraktService.Client(getContext(), null, false).wipe();
        render();
        View again = findViewWithTag("trakt.newcode");
        if (again != null)
        {
            again.requestFocus();
        }
    }

    /** Down from the tabs lands on the first action. */
    boolean enter()
    {
        View first = findViewWithTag(signedIn(prefs) ? "trakt.sync" : "trakt.newcode");
        return first != null && first.requestFocus();
    }

    @Override
    protected void onDetachedFromWindow()
    {
        polling = false;
        super.onDetachedFromWindow();
    }

    private void status(String line)
    {
        TextView status = findViewWithTag("trakt.status");
        if (status != null)
        {
            status.setText(line);
        }
    }

    private void add(View view, int topDp)
    {
        LayoutParams at = new LayoutParams(-1, -2);
        at.topMargin = dp(topDp);
        addView(view, at);
    }

    private LayoutParams gap()
    {
        LayoutParams at = new LayoutParams(-2, -2);
        at.leftMargin = dp(12);
        return at;
    }

    private TextView button(String label, String tag, Runnable action)
    {
        TextView button = text(label, 16, Color.WHITE, false);
        button.setTag(tag);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setPadding(dp(14), dp(6), dp(14), dp(6));
        button.setBackground(PreviewDialog.focus(getContext()));
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private TextView text(String value, int size, int colour, boolean bold)
    {
        TextView text = new TextView(getContext());
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(colour);
        if (bold)
        {
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return text;
    }

    private int dp(int value)
    {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
