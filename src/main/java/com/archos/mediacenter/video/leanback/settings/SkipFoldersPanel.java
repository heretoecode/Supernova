package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import com.archos.mediaprovider.video.ScanRules;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Settings › Library › Finding Videos › Skip folders named (owner, approved 4 Dec; `scanning-rules/tv/02` v2, `03`):
 * a list floating on the right: Add a name, then Common Names and Your Names, a tick on each skipped name; OK ticks
 * and unticks and the list stays open; Add a name opens the one keyboard and the new name arrives ticked.
 */
public final class SkipFoldersPanel
{
    static final String ADD = "Add a name";
    static final String HELP = PreviewDialog.NOTE + "Ticked names are skipped. Capital letters don't matter.";

    private SkipFoldersPanel()
    {
    }

    /** Your Names, in alphabetical order, without any Common Name. */
    static List<String> ownNames(SharedPreferences prefs)
    {
        Set<String> common = new HashSet<>();
        for (String name : ScanRules.COMMON_NAMES)
        {
            common.add(name.toLowerCase(Locale.ROOT));
        }
        TreeSet<String> own = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String name : prefs.getStringSet(ScanRules.OWN_NAMES, new HashSet<>()))
        {
            if (name != null && !name.trim().isEmpty() && !common.contains(name.trim().toLowerCase(Locale.ROOT)))
            {
                own.add(name.trim());
            }
        }
        return new ArrayList<>(own);
    }

    /** The rows in order: Add a name, Common Names heading and names, Your Names heading and names, the help line. */
    static List<String> labels(SharedPreferences prefs)
    {
        List<String> labels = new ArrayList<>();
        labels.add(ADD);
        labels.add("— Common Names");
        for (String name : ScanRules.COMMON_NAMES)
        {
            labels.add(name);
        }
        List<String> own = ownNames(prefs);
        if (!own.isEmpty())
        {
            labels.add("— Your Names");
            labels.addAll(own);
        }
        labels.add(HELP);
        return labels;
    }

    /** The row's value: the ticked names, joined, or "None". */
    static String summary(SharedPreferences prefs)
    {
        List<String> ticked = new ArrayList<>();
        for (String label : labels(prefs))
        {
            if (isName(label) && ticked(prefs, label))
            {
                ticked.add(label);
            }
        }
        return ticked.isEmpty() ? "None" : String.join(", ", ticked);
    }

    static boolean isName(String label)
    {
        return !label.equals(ADD) && !label.startsWith("— ") && !label.startsWith(PreviewDialog.NOTE);
    }

    static boolean ticked(SharedPreferences prefs, String name)
    {
        return ScanRules.skippedNames(prefs).contains(name.toLowerCase(Locale.ROOT));
    }

    /** Ticks or unticks one name (saved at once). */
    static void toggle(SharedPreferences prefs, String name)
    {
        Set<String> stored = new LinkedHashSet<>();
        boolean was = false;
        for (String kept : prefs.getStringSet(ScanRules.SKIP_FOLDERS, new HashSet<>()))
        {
            if (kept.equalsIgnoreCase(name))
            {
                was = true;
            }
            else
            {
                stored.add(kept);
            }
        }
        if (!was)
        {
            stored.add(name);
        }
        prefs.edit().putStringSet(ScanRules.SKIP_FOLDERS, stored).apply();
    }

    /** Adds one of Your Names, ticked. A Common Name is ticked instead of added twice. */
    static void add(SharedPreferences prefs, String typed)
    {
        String name = typed == null ? "" : typed.trim();
        if (name.isEmpty() || name.contains("/"))
        {
            return;
        }
        boolean common = false;
        for (String known : ScanRules.COMMON_NAMES)
        {
            common |= known.equalsIgnoreCase(name);
        }
        if (!common)
        {
            Set<String> own = new LinkedHashSet<>(prefs.getStringSet(ScanRules.OWN_NAMES, new HashSet<>()));
            own.add(name);
            prefs.edit().putStringSet(ScanRules.OWN_NAMES, own).apply();
        }
        if (!ticked(prefs, name))
        {
            toggle(prefs, name);
        }
    }

    public static Dialog show(Context context, Runnable changed)
    {
        return show(context, changed, null);
    }

    /**
     * As above; {@code addName}, when given, opens the Add a name page (`scanning-rules/tv/03`) in place of the
     * keyboard pop-up.
     */
    public static Dialog show(Context context, Runnable changed, Runnable addName)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        List<String> labels = labels(prefs);
        String[] icons = new String[labels.size()];
        Set<Integer> checked = new HashSet<>();
        for (int i = 0; i < labels.size(); i++)
        {
            String label = labels.get(i);
            icons[i] = label.equals(ADD) ? "plus" : "folder";
            if (isName(label) && ticked(prefs, label))
            {
                checked.add(i);
            }
        }
        Dialog[] shown = {null};
        shown[0] = PreviewDialog.chooseMany(context, "Skip folders named", labels.toArray(new String[0]), icons,
                                            checked, index -> {
            String label = labels.get(index);
            if (label.equals(ADD))
            {
                shown[0].dismiss();
                if (addName != null)
                {
                    addName.run();
                    return;
                }
                PreviewTextInput.showFoundation(context, "Add a name", "", 60, typed -> {
                    add(prefs, typed);
                    changed.run();
                    show(context, changed);
                });
                return;
            }
            if (!isName(label))
            {
                return;
            }
            toggle(prefs, label);
            View check = shown[0].getWindow().getDecorView().findViewWithTag("preview-check:" + index);
            if (check != null)
            {
                check.setVisibility(ticked(prefs, label) ? View.VISIBLE : View.INVISIBLE);
            }
            changed.run();
        });
        return shown[0];
    }
}
