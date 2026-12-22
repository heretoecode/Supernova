package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Restore › a backup › In This Backup (SETTINGS.md; mock-up `settings-v3/tv/14b`): a panel beside the Restore row with
 * the backup's date, what it is, its size and the version that made it; then one line per part (Settings, Home rows and
 * library pages, Viewing history, Fixed matches and hidden titles, Connections, Subtitle fonts), saying what it holds or
 * "Not in this backup"; then Restore this backup. That asks first (Keep it focused, "This can't be undone." beside
 * the focused Restore), and only then does the restore start, its progress in the Restore row (`15`).
 */
public final class InThisBackupPanel
{
    private InThisBackupPanel()
    {
    }

    /** "Today 21:10", "Yesterday 21:10" or "Mon 24 Nov 21:10". Pure. */
    static String heading(long when, long now)
    {
        Calendar day = Calendar.getInstance(Locale.UK);
        day.setTimeInMillis(now);
        int today = day.get(Calendar.YEAR) * 400 + day.get(Calendar.DAY_OF_YEAR);
        day.setTimeInMillis(when);
        int then = day.get(Calendar.YEAR) * 400 + day.get(Calendar.DAY_OF_YEAR);
        String time = new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(when));
        if (then == today)
        {
            return "Today " + time;
        }
        if (then == today - 1)
        {
            return "Yesterday " + time;
        }
        return new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date(when)) + " " + time;
    }


    /**
     * Restore's list line ("0.158.19 · Everything · 124 KB", P98) as the panel says it: "Everything · 124 KB · made
     * on Supernova 0.158.19". Pure.
     */
    static String made(String listLine)
    {
        List<String> parts = new ArrayList<>(java.util.Arrays.asList(listLine.split(" · ")));
        if (parts.size() > 1 && parts.get(0).matches("\\d+(\\.\\d+)+.*"))
        {
            String version = parts.remove(0);
            parts.add("made on Supernova " + version);
        }
        return String.join(" · ", parts);
    }

    /** The parts and what the backup holds of each ({name, value}), in the mock-up's order. Pure. */
    public static List<String[]> parts(Set<BackupCategory> held)
    {
        int settings = 0;
        int settingsAll = 0;
        boolean[] groups = new boolean[BackupFolder.GROUP_NAMES.length];
        for (BackupCategory category : BackupCategory.values())
        {
            if (category.settings() != null)
            {
                settingsAll++;
            }
        }
        for (BackupCategory category : held)
        {
            if (category.settings() != null)
            {
                settings++;
            }
            groups[BackupFolder.group(category)] = true;
        }
        List<String[]> rows = new ArrayList<>();
        String tabs = settings == 0 ? "Not in this backup" : settings >= settingsAll ? "All tabs" : "Some tabs";
        rows.add(new String[] {BackupFolder.GROUP_NAMES[0], tabs});
        for (int group = 1; group < 4; group++)
        {
            rows.add(new String[] {BackupFolder.GROUP_NAMES[group], groups[group] ? "In this backup"
                                                                                  : "Not in this backup"});
        }
        rows.add(new String[] {BackupFolder.GROUP_NAMES[4], groups[4] ? "Yes, without passwords"
                                                                      : "Not in this backup"});
        // Font files are never backed up (only the choice of font, with Settings).
        rows.add(new String[] {"Subtitle fonts", "Not in this backup"});
        return rows;
    }

    /** The panel on its own window beside the row; Back closes it without restoring. */
    static Dialog show(Context c, View anchor, String heading, String line, List<String[]> parts, Runnable restore,
                       Runnable closed)
    {
        Dialog dialog = PreviewDialog.create(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        boolean[] restoring = {false};
        LinearLayout panel = panel(c, heading, line, parts, () -> {
            restoring[0] = true;
            dialog.dismiss();
            restore.run();
        }, dialog::dismiss);
        dialog.setContentView(panel);
        dialog.setOnDismissListener(gone -> {
            if (!restoring[0] && closed != null)
            {
                closed.run();
            }
        });
        int width = dp(c, 380);
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null)
        {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setDimAmount(0f);
            WindowManager.LayoutParams at = window.getAttributes();
            at.gravity = Gravity.TOP | Gravity.RIGHT;
            at.x = dp(c, 26);
            int screen = c.getResources().getDisplayMetrics().heightPixels;
            int[] where = new int[2];
            if (anchor != null)
            {
                anchor.getLocationOnScreen(where);
            }
            int rowMiddle = where[1] + (anchor == null ? 0 : anchor.getHeight() / 2);
            int top = rowMiddle - panel.getMeasuredHeight() / 2;
            at.y = Math.max(dp(c, 20), Math.min(top, screen - panel.getMeasuredHeight() - dp(c, 16)));
            window.setAttributes(at);
            window.setLayout(width, panel.getMeasuredHeight());
        }
        View first = panel.findViewWithTag("backup.review.restore");
        if (first != null)
        {
            first.requestFocus();
        }
        return dialog;
    }

    /** The panel's content (`14b`); Restore this backup turns it into the warning in place. */
    static LinearLayout panel(Context c, String heading, String line, List<String[]> parts, Runnable restore,
                              Runnable keep)
    {
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("backup.review");
        panel.setBackground(PreviewDialog.menuSurface(c));
        panel.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 16));
        TextView title = text(c, heading, 17, Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTag("backup.review.heading");
        panel.addView(title);
        TextView about = text(c, line, 12, SupernovaStyle.TEXT_SECONDARY);
        about.setTag("backup.review.line");
        about.setPadding(0, dp(c, 8), 0, dp(c, 8));
        panel.addView(about);
        for (int i = 0; i < parts.size(); i++)
        {
            panel.addView(part(c, parts.get(i)[0], parts.get(i)[1], i < parts.size() - 1));
        }
        TextView note = text(c, "Restoring replaces what is here now with what is in this backup.", 12,
                             SupernovaStyle.TEXT_SECONDARY);
        note.setLineSpacing(dp(c, 3), 1f);
        note.setPadding(0, dp(c, 14), 0, dp(c, 14));
        panel.addView(note);
        LinearLayout actions = new LinearLayout(c);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView go = button(c, "Restore this backup", "backup.review.restore", null);
        go.setOnClickListener(v -> warn(c, panel, restore, keep));
        actions.addView(go);
        panel.addView(actions);
        return panel;
    }

    /** "Restore this backup?": Keep it (focused first) · Restore, "This can't be undone." beside the focused Restore. */
    static void warn(Context c, LinearLayout panel, Runnable restore, Runnable keep)
    {
        View old = panel.findViewWithTag("backup.review.restore");
        if (old != null)
        {
            ((LinearLayout) old.getParent()).setVisibility(View.GONE);
        }
        TextView ask = text(c, "Restore this backup?", 14, Color.WHITE);
        ask.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        ask.setTag("backup.review.ask");
        panel.addView(ask);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 10), 0, 0);
        TextView kept = button(c, "Keep it", "backup.review.keep", null);
        kept.setOnClickListener(v -> keep.run());
        row.addView(kept);
        TextView yes = button(c, "Restore", "backup.review.confirm", null);
        yes.setTextColor(SupernovaStyle.destructiveContent());
        yes.setOnClickListener(v -> restore.run());
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = dp(c, 10);
        row.addView(yes, gap);
        TextView undone = text(c, "This can't be undone.", 12, Color.WHITE);
        undone.setTag("backup.review.undone");
        undone.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams undoneAt = new LinearLayout.LayoutParams(-2, -2);
        undoneAt.leftMargin = dp(c, 12);
        row.addView(undone, undoneAt);
        View.OnFocusChangeListener look = yes.getOnFocusChangeListener();
        yes.setOnFocusChangeListener((v, has) -> {
            if (look != null)
            {
                look.onFocusChange(v, has);
            }
            undone.setVisibility(has ? View.VISIBLE : View.INVISIBLE);
        });
        panel.addView(row);
        kept.requestFocus();
    }

    /** A part and what the backup holds of it; a line between parts, none under the last (RULES §5). */
    private static View part(Context c, String name, String value, boolean lineBelow)
    {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setTag("backup.review.part." + name);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 10), 0, dp(c, 10));
        row.addView(text(c, name, 13, SupernovaStyle.TEXT_SECONDARY), new LinearLayout.LayoutParams(0, -2, 1));
        TextView shown = text(c, value, 13, Color.WHITE);
        shown.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(shown);
        box.addView(row);
        if (lineBelow)
        {
            View rule = new View(c);
            rule.setBackgroundColor(0x24FFFFFF);
            box.addView(rule, new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1) / 2)));
        }
        return box;
    }

    private static TextView button(Context c, String label, String tag, Runnable run)
    {
        TextView button = text(c, label, 13, Color.WHITE);
        button.setTag(tag);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setPadding(dp(c, 12), dp(c, 6), dp(c, 14), dp(c, 6));
        if (tag.endsWith("restore"))
        {
            PreviewIcon.apply(button, "history", 13);
        }
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        if (run != null)
        {
            button.setOnClickListener(v -> run.run());
        }
        return button;
    }

    private static TextView text(Context c, String value, int size, int colour)
    {
        TextView text = new TextView(c);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        return text;
    }

    private static int dp(Context c, int value)
    {
        return SupernovaStyle.dp(c, value);
    }
}
