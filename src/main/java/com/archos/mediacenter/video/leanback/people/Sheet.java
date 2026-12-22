package com.archos.mediacenter.video.leanback.people;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import java.util.function.Consumer;

/**
 * One of the side panels of users and tags (USERS_TAGS.md): all in one place, one width, the page behind them dark.
 * Going on to the next closes this one ({@link #go}); Back closes it too and leads to the one before.
 */
final class Sheet
{
    /** 760 px at 1080p (`users-tags-v8/tv/23`). */
    static final int WIDTH_DP = 380;
    static final int LONGEST_NAME = 30;

    final Context context;
    final FloatingPanel panel;
    private boolean leaving;

    /** @param back what Back leads to; null for the page itself */
    Sheet(Context context, String name, Runnable back)
    {
        this.context = context;
        panel = new FloatingPanel(context, name);
        panel.fixedWidth(WIDTH_DP);
        panel.dimPage();
        panel.onClosed(() -> {
            if (!leaving && back != null)
            {
                back.run();
            }
        });
    }

    /** A line of words among the rows, lined up with their icons. */
    static TextView text(FloatingPanel panel, String tag, String words, float size, int colour, int above)
    {
        return panel.words(tag, words, size, colour, above);
    }

    /** "Delete Christmas?": what goes, Keep with the remote on it, and Delete ("tv/04"); Back keeps it too. */
    static void delete(Context context, String name, String line, Runnable kept, Runnable delete)
    {
        Sheet sheet = new Sheet(context, "Delete " + name, kept);
        text(sheet.panel, "people.delete.title", "Delete " + name + "?", 18, Color.WHITE, 9);
        text(sheet.panel, "people.delete.line", line, 14, Color.WHITE, 9);
        sheet.panel.show(sheet.panel.foot("people.delete.choice", new String[] {"Keep " + name, "Delete " + name},
                                          new String[] {null, "delete"}, which -> {
                                              if (which == 0)
                                              {
                                                  sheet.panel.dismiss();
                                              }
                                              else
                                              {
                                                  sheet.go(delete);
                                              }
                                          }));
    }

    /** To another panel (or the page's own next thing), in this one's place. */
    void go(Runnable next)
    {
        leaving = true;
        panel.dismiss();
        next.run();
    }

    /** Once the panel is on the screen and its rows have their places: what opens by itself opens beside its row. */
    void then(Runnable next)
    {
        panel.body.post(() -> {
            if (panel.body.isAttachedToWindow())
            {
                next.run();
            }
        });
    }

    /** Opens with the remote on the row with this tag, or on the first. */
    void show(String focus)
    {
        View row = focus == null ? null : panel.body.findViewWithTag(focus);
        panel.show(row);
    }

    /** What was typed, no longer than a name may be; never half of an emoji at the end. */
    static String fit(String typed)
    {
        if (typed.length() <= LONGEST_NAME)
        {
            return typed;
        }
        boolean half = Character.isHighSurrogate(typed.charAt(LONGEST_NAME - 1));
        return typed.substring(0, half ? LONGEST_NAME - 1 : LONGEST_NAME);
    }

    /** The Name row: its value at the right, no chevron; OK types over it with the one keyboard under the row. */
    TextView name(String tag, String name, Consumer<String> typed, Runnable done)
    {
        TextView[] value = {null};
        value[0] = panel.opener(tag, "letter-t", "Name", name, () -> type(value[0], typed, done));
        ViewGroup row = (ViewGroup) value[0].getParent();
        row.removeView(row.findViewWithTag("chevron"));
        return value[0];
    }

    /** The keyboard under the Name row; what is typed shows in the row and at the top as it is typed. */
    Dialog type(TextView value, Consumer<String> typed, Runnable done)
    {
        View row = (View) value.getParent();
        Dialog keyboard = PreviewTextInput.showLiveOver(context, "Name", value.getText().toString(), row, text -> {
            String name = fit(text);
            value.setText(name);
            row.setContentDescription("Name, " + name);
            typed.accept(name);
        });
        keyboard.setOnDismissListener(closed -> done.run());
        return keyboard;
    }
}
