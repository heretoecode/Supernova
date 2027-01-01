package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SharedThreePanel;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

/**
 * A standard Settings row for what isn't a preference of its own (R130: its icon, a second line without a full
 * stop): a value with ‹ ›, a switch, or something OK opens. Left and Right step the value; OK steps it forward.
 */
class StyleRow extends LinearLayout
{
    interface Next
    {
        int value(int direction);
    }

    interface Name
    {
        String text();
    }

    private static final int ICON_AT_REST = 0xFFE1E9EF;
    private static final int VALUE_AT_REST = 0xFFDFE5F1;

    private final ImageView icon;
    private final TextView title;
    private final TextView about;
    private final TextView value;
    private final SwitchCompat toggle;
    private final String detail;
    private final Name current;
    private final BooleanSupplier on;

    /**
     * {@code step} is told 1 or -1, and 0 when the row is only pressed; a row with no {@code on} isn't a value but
     * an action: {@code current} says what stands at its end, and only OK does anything.
     */
    StyleRow(Context context, String iconName, String name, String detail, IntConsumer step, Name current,
             BooleanSupplier on)
    {
        super(context);
        this.detail = detail;
        this.current = current;
        this.on = on;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setBackground(SupernovaStyle.focusFill(context, SupernovaStyle.SMALL_BOX_RADIUS_DP));
        setPadding(dp(11), dp(8), dp(11), dp(8));
        setMinimumHeight(dp(52));
        SharedThreePanel.rowSeparator(this);
        icon = new ImageView(context);
        icon.setTag("settings.row.icon");
        icon.setImageDrawable(new PreviewIcon(iconName));
        LayoutParams iconSize = new LayoutParams(dp(16), dp(16));
        iconSize.rightMargin = dp(12);
        addView(icon, iconSize);
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        title = SharedThreePanel.text(context, name, 13);
        title.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        title.setTag("settings.row.name");
        words.addView(title);
        about = SharedThreePanel.text(context, detail, 11);
        about.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        about.setTag("settings.row.about");
        about.setVisibility(detail.isEmpty() ? GONE : VISIBLE);
        words.addView(about);
        addView(words, new LayoutParams(0, -2, 1));
        value = SharedThreePanel.text(context, "", 12);
        value.setTag("settings.value");
        value.setTypeface(SupernovaStyle.LABEL);
        value.setGravity(Gravity.CENTER_VERTICAL);
        toggle = new SwitchCompat(context);
        toggle.setTag("settings.switch");
        toggle.setFocusable(false);
        toggle.setClickable(false);
        PreviewSettings.styleSwitch(toggle);
        if (isSwitch())
        {
            addView(toggle, new LayoutParams(-2, dp(30)));
        }
        else
        {
            addView(value, new LayoutParams(-2, -2));
        }
        setOnFocusChangeListener((v, focused) -> paint());
        setOnClickListener(v -> step.accept(isAction() ? 0 : 1));
        setOnKeyListener((v, code, event) -> stepped(step, code, event));
    }

    private boolean stepped(IntConsumer step, int code, KeyEvent event)
    {
        boolean right = code == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (isAction() || event.getAction() != KeyEvent.ACTION_DOWN || !right && code != KeyEvent.KEYCODE_DPAD_LEFT)
        {
            return false;
        }
        step.accept(right ? 1 : -1);
        return true;
    }

    private boolean isAction()
    {
        return on == null;
    }

    private boolean isSwitch()
    {
        return current == null;
    }

    /** The value and the colours as they are now. */
    void paint()
    {
        boolean focused = hasFocus();
        String text = isSwitch() ? (on.getAsBoolean() ? "On" : "Off") : current.text();
        if (isSwitch())
        {
            toggle.setChecked(on.getAsBoolean());
        }
        else
        {
            value.setText(isAction() ? text : "‹  " + text + "  ›");
        }
        String said = isAction() ? title.getText().toString() : title.getText() + ", " + text;
        setContentDescription(detail.isEmpty() ? said : said + ". " + detail);
        title.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TEXT);
        SupernovaStyle.fullInk(title, focused);
        SupernovaStyle.secondLine(about, focused);
        value.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : VALUE_AT_REST);
        icon.setColorFilter(focused ? SupernovaStyle.FOCUS_TEXT : ICON_AT_REST, PorterDuff.Mode.SRC_IN);
        PreviewSettings.focusSwitch(toggle, focused);
    }

    /** At its end, in place of the value. */
    void endsWith(View end)
    {
        removeView(value);
        addView(end, new LayoutParams(-2, -2));
    }

    final int dp(int size)
    {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}
