package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.leanback.BlurBehind;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.people.Viewer;

/**
 * R133 (owner, 12 Dec; `settings-0158-25/tv/01`): Trakt's sign-in as a pop-up over the blurred page, not a whole
 * page: a heading, one line, the code, a QR code, a status line and **New code** (focused, and it works). A code that
 * runs out says so and dims. On sign-in it closes by itself with "Signed in to Trakt as …"; Back closes it.
 */
public final class TraktSignIn
{
    static final String HEADING = "Sign in to Trakt";
    static final String LINE = "Go to trakt.tv/activate and enter this code";
    static final String RAN_OUT = "The code ran out · New code gives you another";
    static final float DIMMED = .3f;

    private final Context context;
    private final Runnable signedIn;
    private final Dialog dialog;
    private final TextView code;
    private final ImageView qr;
    private final TextView status;
    private final TextView again;
    private final TraktCode asked;

    private TraktSignIn(Context context, long user, Runnable signedIn)
    {
        this.context = context;
        this.signedIn = signedIn;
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
        asked = new TraktCode(context, user, new Shown());
        dialog.setOnDismissListener(gone -> asked.stop());
    }

    /** Opens the pop-up; {@code signedIn} runs on the main thread once Trakt says yes. */
    static TraktSignIn show(Context context, Runnable signedIn)
    {
        return show(context, Viewer.id(context), signedIn);
    }

    /** For a user of Supernova other than whoever is watching: their account, put away until they watch. */
    public static TraktSignIn show(Context context, long user, Runnable signedIn)
    {
        TraktSignIn popUp = new TraktSignIn(context, user, signedIn);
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
        asked.newCode();
    }

    /** What the pop-up shows as the code is asked for, given, confirmed or runs out. */
    private final class Shown implements TraktCode.Face
    {
        @Override
        public void asking()
        {
            status.setText("Getting a code…");
        }

        @Override
        public void code(String made, Bitmap image)
        {
            code.setText(made);
            code.setAlpha(1f);
            qr.setAlpha(1f);
            if (image != null)
            {
                qr.setImageBitmap(image);
            }
            status.setText("Waiting for you to sign in…");
        }

        @Override
        public void failed(String why)
        {
            status.setText(why);
        }

        /** R133: a code that runs out says so, and the old code and QR dim. */
        @Override
        public void ranOut()
        {
            status.setText(RAN_OUT);
            code.setAlpha(DIMMED);
            qr.setAlpha(DIMMED);
        }

        @Override
        public void signedIn(String user)
        {
            dialog.dismiss();
            PreviewNotice.show(context, signedInLine(user), false);
            if (signedIn != null)
            {
                signedIn.run();
            }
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
