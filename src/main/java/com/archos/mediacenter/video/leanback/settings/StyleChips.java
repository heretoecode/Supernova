package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.SharedThreePanel;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import java.util.function.IntConsumer;

/** A Settings row whose choices all stand at its end as chips, the one in use filled (`ideas-v1/tv/10`). */
final class StyleChips extends StyleRow
{
    private final LinearLayout chips;
    private final String[] names;
    private int shown;

    StyleChips(Context context, String icon, String name, String detail, String[] names)
    {
        super(context, icon, name, detail, direction -> {
        }, () -> "", null);
        this.names = names;
        chips = new LinearLayout(context);
        for (String choice : names)
        {
            TextView chip = SharedThreePanel.text(context, choice, 10);
            chip.setTypeface(SupernovaStyle.LABEL);
            chip.setSingleLine(true);
            chip.setPadding(dp(9), dp(5), dp(9), dp(5));
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-2, -2);
            at.leftMargin = chips.getChildCount() == 0 ? 0 : dp(6);
            chips.addView(chip, at);
        }
        endsWith(chips);
    }

    void onStep(IntConsumer step)
    {
        setOnClickListener(v -> step.accept(1));
        setOnKeyListener((v, code, event) -> {
            boolean right = code == KeyEvent.KEYCODE_DPAD_RIGHT;
            if (event.getAction() != KeyEvent.ACTION_DOWN || !right && code != KeyEvent.KEYCODE_DPAD_LEFT)
            {
                return false;
            }
            step.accept(right ? 1 : -1);
            return true;
        });
    }

    void show(int choice)
    {
        shown = choice;
        paint();
    }

    @Override
    void paint()
    {
        super.paint();
        boolean focused = hasFocus();
        for (int i = 0; i < chips.getChildCount(); i++)
        {
            TextView chip = (TextView) chips.getChildAt(i);
            boolean on = i == shown;
            chip.setTag(on ? "settings.segment.on" : "settings.segment");
            GradientDrawable box = new GradientDrawable();
            box.setCornerRadius(dp(14));
            int filled = focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TAB_OPEN;
            box.setColor(on ? filled : 0);
            box.setStroke(1, focused ? SupernovaStyle.FOCUS_TEXT : 0x66FFFFFF);
            chip.setBackground(box);
            chip.setTextColor(on || !focused ? SupernovaStyle.TEXT : SupernovaStyle.FOCUS_TEXT);
        }
        setContentDescription("Style, " + names[shown]);
    }
}
