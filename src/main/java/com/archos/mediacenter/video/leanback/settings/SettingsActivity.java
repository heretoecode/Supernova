package com.archos.mediacenter.video.leanback.settings;

/**
 * Supernova's own Settings host (0.158.21). Settings used to open in NOVA's VideoSettingsActivity with its
 * PrefsFragment, which the diagnostics list as old NOVA pieces still running. Every way into Settings now opens this
 * host with {@link SettingsPrefsFragment}; the NOVA classes remain only as the code these extend, until the 0.159
 * clean-out folds them in.
 */
public class SettingsActivity extends VideoSettingsActivity
{
}
