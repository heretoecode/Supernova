package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.KeyboardInput;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewKeyboard;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

/**
 * Library › Skip folders named › Add a name (scanning rules, owner, approved 4 Dec; mock-up `scanning-rules/tv/03`):
 * a page like OpenSubtitles' sign-in, the breadcrumb, the Folder name box (outlined while typing) and Add on the left,
 * the one shared keyboard beside them with its help line. Done or Add puts the name in Your Names, ticked; Cancel or
 * Back leaves without adding. Either way the page hands back to Skip folders named.
 */
final class AddNamePage extends LinearLayout
{
    private final EditText box;
    private final PreviewKeyboard keys;
    private final View field;
    private final Runnable finished;
    private final TextView information;

    AddNamePage(Context context, Runnable finished)
    {
        super(context);
        this.finished = finished;
        setOrientation(VERTICAL);
        setPadding(dp(8), dp(4), dp(8), dp(8));
        addView(breadcrumb(), new LayoutParams(-1, -2));
        LinearLayout columns = new LinearLayout(context);
        LinearLayout left = new LinearLayout(context);
        left.setOrientation(VERTICAL);
        LayoutParams leftSize = new LayoutParams(0, -2, 1);
        leftSize.rightMargin = dp(32);
        columns.addView(left, leftSize);
        LinearLayout right = new LinearLayout(context);
        right.setOrientation(VERTICAL);
        columns.addView(right, new LayoutParams(0, -2, 1));
        LayoutParams columnsAt = new LayoutParams(-1, -2);
        columnsAt.topMargin = dp(18);
        addView(columns, columnsAt);
        box = new KeyboardInput(context);
        box.setTextColor(Color.WHITE);
        box.setTextSize(14);
        box.setBackground(null);
        box.setFocusable(false);
        box.setPadding(0, 0, 0, 0);
        field = field(context);
        left.addView(field, new LayoutParams(-1, dp(44)));
        TextView add = text("Add", 13, Color.WHITE);
        add.setTag("addname.add");
        add.setFocusable(true);
        add.setFocusableInTouchMode(true);
        add.setGravity(Gravity.CENTER_VERTICAL);
        add.setPadding(dp(12), dp(8), dp(14), dp(8));
        PreviewIcon.apply(add, "check", 14);
        SupernovaStyle.applyButton(add, SupernovaStyle.Surface.STANDARD);
        add.setOnClickListener(v -> add());
        LayoutParams addAt = new LayoutParams(-2, -2);
        addAt.topMargin = dp(20);
        addAt.leftMargin = dp(12);
        left.addView(add, addAt);
        information = text("", 12, SupernovaStyle.TEXT_SECONDARY);
        information.setTag("addname.information");
        information.setPadding(dp(12), dp(8), 0, 0);
        left.addView(information, new LayoutParams(-1, -2));
        keys = new PreviewKeyboard(context, box, null);
        keys.setTag("addname.keyboard");
        keys.useMenuFoundation();
        keys.setActions(this::add, this::leave);
        // R211 (owner, 17 Dec): Back closes the keyboard and keeps the name, on the Add button.
        keys.setBack(add::requestFocus);
        right.addView(keys, new LayoutParams(-1, -2));
        TextView help = help();
        help.setPadding(0, dp(18), 0, 0);
        right.addView(help, new LayoutParams(-1, -2));
        paint();
    }

    /** The name as typed, trimmed. */
    String typed()
    {
        return box.getText().toString().trim();
    }

    void type(String value)
    {
        box.setText(value);
    }

    /** Down from the tabs lands on the keyboard, ready to type (`03`: the keyboard is focused). */
    boolean enter()
    {
        return keys.focusLastKey();
    }

    /** Left from the keyboard's first column stays on the page; the workspace leaves this to the keys. */
    boolean handleLeft()
    {
        View focused = findFocus();
        for (View at = focused; at != null && at != this; at = (View)at.getParent())
        {
            if (at == keys)
            {
                return true;
            }
        }
        return false;
    }

    private void add()
    {
        String name = typed();
        if (name.isEmpty())
        {
            information.setText("Type a folder name first.");
            return;
        }
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getContext());
        SkipFoldersPanel.add(prefs, name);
        finished.run();
    }

    private void leave()
    {
        finished.run();
    }

    private TextView breadcrumb()
    {
        SpannableStringBuilder words = new SpannableStringBuilder("Library › Skip folders named › ");
        words.setSpan(new ForegroundColorSpan(SupernovaStyle.TEXT_SECONDARY), 0, words.length(),
                      Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int start = words.length();
        words.append("Add a name");
        words.setSpan(new StyleSpan(Typeface.BOLD), start, words.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView crumb = text("", 16, Color.WHITE);
        crumb.setText(words);
        crumb.setTag("addname.breadcrumb");
        return crumb;
    }

    private TextView help()
    {
        SpannableStringBuilder words = new SpannableStringBuilder("Skip folders named:");
        words.setSpan(new StyleSpan(Typeface.BOLD), 0, words.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.setSpan(new ForegroundColorSpan(Color.WHITE), 0, words.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.append(" any folder with this name, on every drive and connection.\nDone adds it to the list. Back "
                     + "leaves without adding.");
        TextView help = text("", 12, SupernovaStyle.TEXT_SECONDARY);
        help.setText(words);
        help.setLineSpacing(dp(4), 1f);
        help.setTag("addname.help");
        return help;
    }

    private View field(Context context)
    {
        LinearLayout row = new LinearLayout(context);
        row.setTag("addname.field");
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setPadding(dp(12), 0, dp(10), 0);
        TextView label = text("Folder name", 14, SupernovaStyle.TEXT_SECONDARY);
        label.setTag("addname.field.label");
        PreviewIcon.apply(label, "folder", 14);
        row.addView(label, new LayoutParams(dp(150), -2));
        row.addView(box, new LayoutParams(0, -2, 1));
        row.setOnClickListener(v -> keys.focusLastKey());
        row.setOnFocusChangeListener((v, focused) -> paint());
        return row;
    }

    /** The box is outlined white while the keyboard types into it (`03`); the focused row is filled white. */
    private void paint()
    {
        boolean focused = field.hasFocus();
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(SupernovaStyle.dp(getContext(), SupernovaStyle.SMALL_BOX_RADIUS_DP));
        shape.setColor(focused ? SupernovaStyle.FOCUS_FILL : 0);
        if (!focused)
        {
            shape.setStroke(Math.max(1, dp(1)), 0xB3FFFFFF);
        }
        field.setBackground(shape);
        box.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
    }

    private TextView text(String value, int size, int colour)
    {
        TextView text = new TextView(getContext());
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        return text;
    }

    private int dp(int value)
    {
        return SupernovaStyle.dp(getContext(), value);
    }
}
