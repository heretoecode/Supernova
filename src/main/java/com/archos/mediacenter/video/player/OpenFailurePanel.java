package com.archos.mediacenter.video.player;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.SupernovaStyle;

/**
 * P57 (owner, 4 Dec 2026): a failed open never leaves a silent black screen. Within moments of the failure the player
 * says so in place, "Couldn't open this video · <the reason in plain words>", with Try again and Back, on the shared
 * glass panel (RULES §11). Every key is answered here while it shows: Left and Right move between the two buttons, OK
 * presses the focused one, Back leaves. Before 0.158.19 every error but one opened no message at all.
 */
final class OpenFailurePanel extends FrameLayout
{
    static final String UNREADABLE = "The file couldn't be read";
    static final String NOT_THERE = "The file isn't where the library expects it on the server";
    static final String SERVER_LOST = "The connection to the server was lost";
    /** R212: the first button's words when the connection's login is missing. */
    static final String LOG_IN = "Log in";
    private final TextView title;
    private final TextView reason;
    private final TextView second;
    private final TextView tryAgain;
    private final TextView back;
    private Runnable onTryAgain;
    private final Runnable onBack;

    OpenFailurePanel(Context context, String why, Runnable onTryAgain, Runnable onBack)
    {
        super(context);
        this.onTryAgain = onTryAgain;
        this.onBack = onBack;
        setBackgroundColor(0x99000000);
        setClickable(true);
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(SupernovaStyle.glass(context));
        int side = SupernovaStyle.dp(context, 24);
        panel.setPadding(side, SupernovaStyle.dp(context, 20), side, SupernovaStyle.dp(context, 20));
        title = text(context, "Couldn't open this video", 20, Color.WHITE);
        title.setTypeface(SupernovaStyle.LABEL);
        panel.addView(title);
        reason = text(context, why, 15, SupernovaStyle.TEXT_SECONDARY);
        reason.setPadding(0, SupernovaStyle.dp(context, 8), 0, 0);
        panel.addView(reason);
        second = text(context, "", 14, SupernovaStyle.TEXT_SECONDARY);
        second.setPadding(0, SupernovaStyle.dp(context, 4), 0, 0);
        second.setVisibility(GONE);
        panel.addView(second);
        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, SupernovaStyle.dp(context, 18), 0, 0);
        tryAgain = button(context, "Try again");
        back = button(context, "Back");
        buttons.addView(tryAgain);
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = SupernovaStyle.dp(context, 12);
        buttons.addView(back, gap);
        panel.addView(buttons);
        LayoutParams centre = new LayoutParams(-2, -2, Gravity.CENTER);
        addView(panel, centre);
        tryAgain.setOnClickListener(view -> this.onTryAgain.run());
        back.setOnClickListener(view -> onBack.run());
    }

    private static TextView text(Context context, String words, float sp, int colour)
    {
        TextView view = new TextView(context);
        view.setText(words);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(colour);
        view.setMaxWidth(SupernovaStyle.dp(context, 520));
        return view;
    }

    private static TextView button(Context context, String words)
    {
        TextView view = new TextView(context);
        view.setText(words);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        SupernovaStyle.styleButton(view, SupernovaStyle.Surface.PANEL, true);
        return view;
    }

    /** Focus on Try again, the first button. */
    void focusFirst()
    {
        tryAgain.requestFocus();
    }

    /** A second line under the reason, e.g. while Supernova looks for the file in the connection's other folders. */
    void note(String words)
    {
        second.setText(words == null ? "" : words);
        second.setVisibility(words == null || words.isEmpty() ? GONE : VISIBLE);
    }

    /**
     * R212 (owner, 17 Dec 2026): the connection's login is missing, so the message says "Log in again to Seedbox" and
     * the first button, "Log in", opens the connection's login in place of Try again.
     */
    void login(String words, Runnable openLogin)
    {
        reason.setText(words);
        tryAgain.setText(LOG_IN);
        onTryAgain = openLogin;
        note(null);
    }

    /** The server has answered, or can't be reached: what is known now (R422). */
    void because(String words)
    {
        reason.setText(words);
    }

    String reasonText()
    {
        return reason.getText().toString();
    }

    String titleText()
    {
        return title.getText().toString();
    }

    TextView tryAgainButton()
    {
        return tryAgain;
    }

    TextView backButton()
    {
        return back;
    }

    /** Every key while the message shows is answered here; nothing reaches the player behind it. */
    boolean handleKey(KeyEvent event)
    {
        int code = event.getKeyCode();
        boolean up = event.getAction() == KeyEvent.ACTION_UP;
        switch (code)
        {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (!up)
                    tryAgain.requestFocus();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (!up)
                    back.requestFocus();
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (up)
                {
                    if (back.isFocused())
                        onBack.run();
                    else
                        onTryAgain.run();
                }
                return true;
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE:
                if (up)
                    onBack.run();
                return true;
            default:
                if (!tryAgain.isFocused() && !back.isFocused())
                    tryAgain.requestFocus();
                return true;
        }
    }

    /** The reason in plain words, from the engine's code (never a bare number). Pure. */
    static String reason(int code, int qualifier, boolean network)
    {
        switch (code)
        {
            case 1001:
                // Over a network the server is asked next, and only its own "no such file" says the file isn't there
                return UNREADABLE;
            case 1002:
                return "The player stopped with an error while opening it";
            case 1003:
                return SERVER_LOST;
            case 1006:
                return "Its sound format isn't supported";
            case 1007:
                return "This video isn't allowed to play here";
            case 100:
                return "The player stopped unexpectedly";
            case 1:
                return network ? "The server didn't answer in time" : "It took too long to start";
            default:
                return "Something went wrong (code " + code + (qualifier != 0 ? ", " + qualifier : "") + ")";
        }
    }
}
