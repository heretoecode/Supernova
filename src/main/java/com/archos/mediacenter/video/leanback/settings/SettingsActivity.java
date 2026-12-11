package com.archos.mediacenter.video.leanback.settings;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

/**
 * Supernova's own Settings host (0.158.21). Settings used to open in NOVA's VideoSettingsActivity with its
 * PrefsFragment, which the diagnostics list as old NOVA pieces still running. Every way into Settings now opens this
 * host with {@link SettingsPrefsFragment}; the NOVA classes remain only as the code these extend, until the 0.159
 * clean-out folds them in.
 *
 * R48 and R52 (11 Dec report): the diagnostics are told while Settings is on the screen, so only the owner's own
 * changes count as "changed back" and the time here is labelled Settings.
 */
public class SettingsActivity extends VideoSettingsActivity
{
    @Override
    protected void onResume()
    {
        super.onResume();
        Diagnostics.settingsShown(true);
    }

    @Override
    protected void onPause()
    {
        Diagnostics.settingsShown(false);
        super.onPause();
    }
}
