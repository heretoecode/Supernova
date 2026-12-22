package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.function.Consumer;

/**
 * The warning before something other than a file is lost for good (SETTINGS.md, round 3; `settings-v3/tv/08`): what
 * goes and what stays, a switch for each place it goes from, then **Keep it** (focused first) and the action.
 * "This can't be undone." shows only while the action is focused, as on the delete warning.
 */
public final class LossWarning
{
    static final int WIDTH_DP = 431;
    private static final int PAD_DP = 18;

    /** One place it goes from: a switch with a line under its name. */
    public static final class Place
    {
        final String tag;
        final String name;
        final String words;
        boolean on;

        public Place(String tag, String name, String words, boolean on)
        {
            this.tag = tag;
            this.name = name;
            this.words = words;
            this.on = on;
        }
    }

    private final Context context;
    private final List<Place> places;
    private TextView action;

    private LossWarning(Context context, List<Place> places)
    {
        this.context = context;
        this.places = places;
    }

    /** {@code lose} is told which places were left on, in the order given; with no places it is told nothing. */
    public static Dialog show(Context context, String title, String words, List<Place> places, String verb,
                              Consumer<boolean[]> lose)
    {
        return new LossWarning(context, places).build(title, words, verb, lose);
    }

    private Dialog build(String title, String words, String verb, Consumer<boolean[]> lose)
    {
        Dialog dialog = PreviewDialog.create(context, "dialog");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("loss.warning");
        panel.setPadding(dp(PAD_DP), dp(PAD_DP), dp(PAD_DP), dp(16));
        panel.setBackground(SupernovaStyle.glass(context));
        TextView heading = text(title, 16, Color.WHITE);
        heading.setTag("loss.heading");
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(heading);
        TextView told = text(words, 12, SupernovaStyle.TEXT_SECONDARY);
        told.setTag("loss.words");
        told.setLineSpacing(dp(4), 1f);
        panel.addView(told, under(7));
        for (int i = 0; i < places.size(); i++)
        {
            panel.addView(placeRow(places.get(i)), under(i == 0 ? 14 : 0));
        }
        panel.addView(buttons(dialog, verb, lose), under(places.isEmpty() ? 18 : 12));
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        if (window != null)
        {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setGravity(Gravity.CENTER);
            window.setLayout(dp(WIDTH_DP), -2);
        }
        dialog.show();
        panel.findViewWithTag("loss.keep").requestFocus();
        return dialog;
    }

    private View placeRow(Place place)
    {
        LinearLayout row = new LinearLayout(context);
        row.setTag(place.tag);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setClickable(true);
        row.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout both = new LinearLayout(context);
        both.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(place.name, 16, Color.WHITE);
        TextView words = text(place.words, 11, SupernovaStyle.TEXT_SECONDARY);
        both.addView(name);
        both.addView(words, under(3));
        row.addView(both, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView knob = new ImageView(context);
        row.addView(knob, new LinearLayout.LayoutParams(dp(32), dp(18)));
        Runnable paint = () -> {
            boolean focused = row.isFocused();
            row.setBackground(focused ? SupernovaStyle.rounded(context, SupernovaStyle.FOCUS_FILL,
                                                               SupernovaStyle.SMALL_BOX_RADIUS_DP) : null);
            name.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            words.setTextColor(focused ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS : SupernovaStyle.TEXT_SECONDARY);
            knob.setImageDrawable(StandardSwitchDrawable.snapshot(context, place.on, focused));
            row.setContentDescription(place.name + ", " + (place.on ? "On" : "Off"));
        };
        row.setOnFocusChangeListener((v, has) -> paint.run());
        row.setOnClickListener(v -> {
            place.on = !place.on;
            paint.run();
            refreshAction();
        });
        paint.run();
        return row;
    }

    /** With every switch off there is nothing to lose, so the action rests. */
    private void refreshAction()
    {
        boolean any = places.isEmpty();
        for (Place place : places)
        {
            any |= place.on;
        }
        action.setEnabled(any);
        action.setFocusable(any);
        action.setAlpha(any ? 1f : .4f);
    }

    private View buttons(Dialog dialog, String verb, Consumer<boolean[]> lose)
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView keep = button("Keep it", "resume-arrow", dialog::dismiss);
        keep.setTag("loss.keep");
        row.addView(keep);
        action = button(verb, "delete", () -> {
            boolean[] from = new boolean[places.size()];
            for (int i = 0; i < from.length; i++)
            {
                from[i] = places.get(i).on;
            }
            dialog.dismiss();
            lose.accept(from);
        });
        action.setTag("loss.confirm");
        action.setTextColor(SupernovaStyle.destructiveContent());
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = dp(5);
        row.addView(action, gap);
        TextView undone = text("This can't be undone.", 12, Color.WHITE);
        undone.setTag("loss.undone");
        undone.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams undoneAt = new LinearLayout.LayoutParams(-2, -2);
        undoneAt.leftMargin = dp(14);
        row.addView(undone, undoneAt);
        View.OnFocusChangeListener look = action.getOnFocusChangeListener();
        action.setOnFocusChangeListener((v, has) -> {
            if (look != null)
            {
                look.onFocusChange(v, has);
            }
            undone.setVisibility(has ? View.VISIBLE : View.INVISIBLE);
        });
        refreshAction();
        return row;
    }

    /** 52 px high with the icon at the words' size (`tv/08`), in the panels' button look. */
    private TextView button(String label, String icon, Runnable run)
    {
        TextView button = text(label, 12, Color.WHITE);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(dp(26));
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setCompoundDrawablePadding(dp(6));
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        PreviewIcon.apply(button, icon, 12);
        button.setOnClickListener(v -> run.run());
        return button;
    }

    private TextView text(CharSequence words, int size, int colour)
    {
        TextView text = new TextView(context);
        text.setText(words);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        return text;
    }

    private LinearLayout.LayoutParams under(int topDp)
    {
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = dp(topDp);
        return at;
    }

    private int dp(float value)
    {
        return SupernovaStyle.dp(context, value);
    }
}
