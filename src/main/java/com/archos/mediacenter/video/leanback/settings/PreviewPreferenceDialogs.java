package com.archos.mediacenter.video.leanback.settings;
import android.app.Dialog;
import android.view.*;
import android.widget.*;
import androidx.preference.*;
import com.archos.mediacenter.video.leanback.PreviewLanguageIcon;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import com.archos.mediacenter.video.metadata.OmdbSupplement;
import com.archos.mediacenter.video.streaming.PreviewProviderIcons;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import java.util.*;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import java.util.function.Function;

/** Displays Settings dialogs for list, multiple-choice and text preferences. */
final class PreviewPreferenceDialogs {
    static boolean show(PreferenceFragmentCompat f, Preference p) {
        if (p instanceof ListPreference) {
            SettingsChoiceDialog.show(f.requireContext(), (ListPreference) p);
            return true;
        }
        if (p instanceof MultiSelectListPreference) {
            if (p.getKey() != null && p.getKey().startsWith("streaming_providers_")) {
                providers(f, (MultiSelectListPreference) p);
                return true;
            }
            multi(f, (MultiSelectListPreference) p, new HashSet<>(((MultiSelectListPreference) p).getValues()), 0);
            return true;
        }
        if (p instanceof EditTextPreference) {
            edit(f, (EditTextPreference) p);
            return true;
        }
        return false;
    }

    private static void providers(PreferenceFragmentCompat f, MultiSelectListPreference p) {
        CharSequence[] values = p.getEntryValues(), entries = p.getEntries();
        if (values == null || entries == null)
            return;
        Set<String> selected = new HashSet<>(p.getValues());
        List<String> labels = new ArrayList<>(), ids = new ArrayList<>();
        Set<Integer> checked = new HashSet<>();
        for (boolean chosen : new boolean[] {
            true, false
        }) {
            labels.add(chosen ? "— Selected Providers" : "— Other Providers");
            ids.add(null);
            List<Integer> group = new ArrayList<>();
            for (int i = 0; i < values.length; i++)
                if (selected.contains(values[i].toString()) == chosen)
                    group.add(i);
            group.sort(Comparator.comparing(i -> entries[i].toString().toLowerCase(Locale.ROOT)));
            for (int i : group) {
                if (chosen)
                    checked.add(labels.size());
                labels.add(entries[i].toString());
                ids.add(values[i].toString());
            }
        }
        labels.add("Done");
        ids.add(null);
        Dialog[] dialog = {
            null
        };
        dialog[0] = PreviewDialog.choose(
            f.requireContext(), String.valueOf(p.getTitle()), labels.toArray(new String[0]), -1, checked, false, i -> {
                String id = ids.get(i);
                if (id == null) {
                    if (i == ids.size() - 1)
                        dialog[0].dismiss();
                    return;
                }
                Set<String> next = new HashSet<>(selected);
                if (!next.remove(id))
                    next.add(id);
                if (p.callChangeListener(next)) {
                    p.setValues(next);
                    selected.clear();
                    selected.addAll(next);
                    checked.clear();
                    for (int j = 0; j < ids.size(); j++)
                        if (selected.contains(ids.get(j)))
                            checked.add(j);
                    PreviewDialog.updateChecks(dialog[0], checked);
                }
            });
        Map<String, String> logos =
            PreviewProviderIcons.catalogue(f.requireContext());
        for (int i = 0; i < ids.size(); i++)
            if (ids.get(i) != null)
                PreviewProviderIcons.bindProvider(dialog[0], i,
                    new StreamingRepository.Provider(
                        Integer.parseInt(ids.get(i)), labels.get(i), logos.get(ids.get(i))),
                    "settings.providers");
    }

    private static void multi(
        PreferenceFragmentCompat f, MultiSelectListPreference p, Set<String> selected, int focus) {
        CharSequence[] values = p.getEntryValues(), entries = p.getEntries();
        if (values == null || entries == null)
            return;
        // No Done row: Back closes and each tick takes effect at once (RULES §9).
        String[] labels = new String[entries.length];
        Set<Integer> checked = new HashSet<>();
        for (int i = 0; i < entries.length; i++) {
            labels[i] = entries[i].toString();
            if (selected.contains(values[i].toString()))
                checked.add(i);
        }
        Dialog[] d = {
            null
        };
        d[0] =
            PreviewDialog.choose(f.requireContext(), String.valueOf(p.getTitle()), labels, focus, checked, false, i -> {
                Set<String> next = new HashSet<>(selected);
                String value = values[i].toString();
                if (!next.remove(value))
                    next.add(value);
                if (p.callChangeListener(next)) {
                    p.setValues(next);
                    selected.clear();
                    selected.addAll(next);
                    checked.clear();
                    for (int j = 0; j < values.length; j++)
                        if (selected.contains(values[j].toString()))
                            checked.add(j);
                    PreviewDialog.updateChecksSelectedFirst(d[0], checked, labels);
                }
            });
        PreviewDialog.updateChecksSelectedFirst(d[0], checked, labels);
        languageIcons(d[0], p, values);
    }

    private static void languageIcons(Dialog dialog, Preference preference, CharSequence[] values) {
        String key = preference.getKey();
        if (com.archos.mediacenter.video.streaming.StreamingRepository.COUNTRY.equals(key)) {
            // R131: the country list shows each country's own flag.
            for (int i = 0; i < values.length; i++)
                PreviewLanguageIcon.bind(dialog, i,
                    values[i] == null ? null : PreviewLanguageIcon.countryCode(values[i].toString()));
            return;
        }
        if (!"ui_lang".equals(key) && !"favSubLang".equals(key) && !"favAudioLang".equals(key)
            && !VideoPreferencesCommon.KEY_SCRAPER_FAV_LANG.equals(key)
            && !"languages_list".equals(key))
            return;
        for (int i = 0; i < values.length; i++) {
            if (values[i] != null && VideoPreferencesCommon.KEY_UI_LANG_SYSTEM.contentEquals(values[i])) {
                // R136: "Same as the TV" has a TV icon, not a flag.
                tvIcon(dialog, i);
                continue;
            }
            PreviewLanguageIcon.bind(dialog, i,
                values[i] == null
                    ? null
                    : PreviewLanguageIcon.providerCode(values[i].toString()));
        }
    }

    private static void tvIcon(Dialog dialog, int index) {
        if (dialog.getWindow() == null)
            return;
        android.view.View label = dialog.getWindow().getDecorView().findViewWithTag("preview-label:" + index);
        if (label == null || !(label.getParent() instanceof android.view.ViewGroup))
            return;
        android.view.ViewGroup row = (android.view.ViewGroup)label.getParent();
        if (row.getChildCount() > 0 && row.getChildAt(0) instanceof android.widget.ImageView)
            ((android.widget.ImageView)row.getChildAt(0)).setImageDrawable(
                new com.archos.mediacenter.video.leanback.PreviewIcon("tv"));
    }

    private static void edit(PreferenceFragmentCompat f, EditTextPreference p) {
        boolean omdb = OmdbSupplement.PREF_API_KEY.equals(p.getKey());
        Function<String, String> validate =
            omdb ? OmdbSupplement::keyProblem : value -> null;
        PreviewTextInput.showValidated(f.requireContext(),
            String.valueOf(p.getTitle()), p.getText() == null ? "" : p.getText(), 512, validate, value -> {
                String stored = omdb ? value.trim() : value;
                if (p.callChangeListener(stored))
                    p.setText(stored);
            });
    }
}
