package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.BlurBehind;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * R133 (owner, 12 Dec; `settings-0158-25/tv/01`): Trakt's sign-in as a pop-up over the blurred page, not a whole
 * page: a heading, one line, the code, a QR code, a status line and **New code** (focused, and it works). A code that
 * runs out says so and dims. On sign-in it closes by itself with "Signed in to Trakt as …"; Back closes it.
 */
final class TraktSignIn
{
    static final String HEADING = "Sign in to Trakt";
    static final String LINE = "Go to trakt.tv/activate and enter this code";
    static final String RAN_OUT = "The code ran out · New code gives you another";
    static final float DIMMED = .3f;

    private final Context context;
    private final SharedPreferences prefs;
    private final Runnable signedIn;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Dialog dialog;
    private final TextView code;
    private final ImageView qr;
    private final TextView status;
    private final TextView again;
    private Trakt.deviceCode current;
    private long expires;
    private boolean polling;
    /** Each new code bumps this, so an older code's answers are ignored. */
    private int generation;

    private TraktSignIn(Context context, Runnable signedIn)
    {
        this.context = context;
        this.signedIn = signedIn;
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        dialog = PreviewDialog.create(context, "trakt");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setTag("trakt.signin");
        int pad = dp(22);
        panel.setPadding(pad, pad, pad, pad);
        panel.setBackground(SupernovaStyle.glass(context));
        TextView heading = text(HEADING, 20, Color.WHITE, true);
        panel.addView(heading);
        TextView line = text(LINE, 14, SupernovaStyle.TEXT_SECONDARY, false);
        panel.addView(line, below(6));
        code = text("········", 40, Color.WHITE, true);
        code.setTag("trakt.code");
        code.setLetterSpacing(.12f);
        panel.addView(code, below(14));
        qr = new ImageView(context);
        qr.setTag("trakt.qr");
        qr.setContentDescription("QR code to Trakt's activate page with the code filled in");
        qr.setBackgroundColor(Color.WHITE);
        int side = SettingsAboutPage.codeSide(context.getResources().getDisplayMetrics().heightPixels);
        LinearLayout.LayoutParams qrAt = new LinearLayout.LayoutParams(side, side);
        qrAt.topMargin = dp(12);
        panel.addView(qr, qrAt);
        status = text("Getting a code…", 13, SupernovaStyle.TEXT_SECONDARY, false);
        status.setTag("trakt.status");
        panel.addView(status, below(12));
        again = text("New code", 15, Color.WHITE, false);
        again.setTag("trakt.newcode");
        again.setFocusable(true);
        again.setFocusableInTouchMode(true);
        again.setPadding(dp(16), dp(7), dp(16), dp(7));
        again.setBackground(PreviewDialog.focus(context));
        again.setOnClickListener(view -> newCode());
        panel.addView(again, below(16));
        dialog.setContentView(panel);
        dialog.setOnDismissListener(gone -> {
            polling = false;
            generation++;
        });
    }

    /** Opens the pop-up; {@code signedIn} runs on the main thread once Trakt says yes. */
    static TraktSignIn show(Context context, Runnable signedIn)
    {
        TraktSignIn popUp = new TraktSignIn(context, signedIn);
        popUp.dialog.show();
        Window window = popUp.dialog.getWindow();
        if (window != null)
        {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        BlurBehind.under(popUp.dialog);
        popUp.again.requestFocus();
        popUp.newCode();
        return popUp;
    }

    Dialog dialog()
    {
        return dialog;
    }

    private void newCode()
    {
        polling = false;
        int asked = ++generation;
        status.setText("Getting a code…");
        Diagnostics.event("trakt_code_asked");
        worker.execute(() -> {
            Trakt.deviceCode made = null;
            String problem = null;
            try
            {
                made = Trakt.generateDeviceCode();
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
            String failure = problem;
            main.post(() -> {
                if (asked == generation)
                {
                    showCode(result, failure, asked);
                }
            });
        });
    }

    private void showCode(Trakt.deviceCode made, String failure, int asked)
    {
        if (made == null)
        {
            status.setText(failure == null ? "No code came back · New code tries again" : failure);
            return;
        }
        current = made;
        code.setText(made.user_code);
        code.setAlpha(1f);
        qr.setAlpha(1f);
        Bitmap image = SettingsAboutPage.qr(SettingsTraktPage.activateLink(made.user_code));
        if (image != null)
        {
            qr.setImageBitmap(image);
        }
        status.setText("Waiting for you to sign in…");
        expires = System.currentTimeMillis() + made.expires_in * 1000L;
        polling = true;
        poll(asked);
    }

    /** R133: a code that runs out says so, and the old code and QR dim. */
    void ranOut()
    {
        polling = false;
        status.setText(RAN_OUT);
        code.setAlpha(DIMMED);
        qr.setAlpha(DIMMED);
    }

    private void poll(int asked)
    {
        main.postDelayed(() -> {
            if (!polling || asked != generation || current == null)
            {
                return;
            }
            if (System.currentTimeMillis() >= expires)
            {
                ranOut();
                return;
            }
            String device = current.device_code;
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

    /** As Trakt's own sign-in did: keep the tokens, turn no switch on (RULES §18b), sync once, then close. */
    private void finish(Trakt.accessToken token)
    {
        polling = false;
        // Step 5 (NOVA 8576e38): tokens, a fresh playback account and collection sync off, in one call. A new
        // account replacing an old one starts its own fresh sync; otherwise sync once here.
        boolean replacing = Trakt.getAccessTokenFromPreferences(prefs) != null;
        Trakt.completeSignIn(context, token);
        if (!replacing)
        {
            new TraktService.Client(context, null, false).sync(0);
        }
        dialog.dismiss();
        String user = Trakt.getUserFromPreferences(prefs);
        PreviewNotice.show(context, signedInLine(user), false);
        Diagnostics.event("trakt_signed_in");
        if (signedIn != null)
        {
            signedIn.run();
        }
    }

    /** "Signed in to Trakt as mara", or "Signed in to Trakt" when the name isn't known yet. Pure. */
    static String signedInLine(String user)
    {
        return user == null || user.isEmpty() ? "Signed in to Trakt" : "Signed in to Trakt as " + user;
    }

    private LinearLayout.LayoutParams below(int topDp)
    {
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-2, -2);
        at.topMargin = dp(topDp);
        return at;
    }

    private TextView text(String value, int size, int colour, boolean bold)
    {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setGravity(Gravity.CENTER_HORIZONTAL);
        if (bold)
        {
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return text;
    }

    private int dp(int value)
    {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
