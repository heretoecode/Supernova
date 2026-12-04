package com.archos.mediacenter.video.leanback;

import android.content.Context;
import com.archos.mediacenter.video.scanning.AutomaticScanChoices;
import com.archos.mediacenter.video.scanning.LookForNewVideos;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.archos.mediaprovider.video.NetworkAutoRefresh;
import com.archos.mediaprovider.video.NetworkScannerUtil;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

/** Initialise defaults and migrate the cadence choices without changing the separate on-open switch. */
public final class PreviewAutoScanPolicy
{
    public static void initialise(Context c)
    {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(c);
        if (!SupernovaLibraryPolicy.configured(c))
            return;
        SharedPreferences.Editor e = p.edit();
        if (!p.contains("auto_rescan_on_app_restart"))
            e.putBoolean("auto_rescan_on_app_restart", true);
        // An absent period previously meant no foreground polling and no scheduled job.
        if (!p.contains(NetworkAutoRefresh.AUTO_RESCAN_PERIOD))
            e.putInt(NetworkAutoRefresh.AUTO_RESCAN_PERIOD, SCHEDULED_PERIOD);
        e.apply();
        int previous = p.getInt(NetworkAutoRefresh.AUTO_RESCAN_PERIOD, 0);
        int period = p.contains(LookForNewVideos.KEY)
            ? LookForNewVideos.period(p.getString(LookForNewVideos.KEY, LookForNewVideos.DEFAULT))
            : scheduledPeriod(previous);
        if (previous != period)
            p.edit().putInt(NetworkAutoRefresh.AUTO_RESCAN_PERIOD, period).apply();
        int start = p.getInt(NetworkAutoRefresh.AUTO_RESCAN_STARTING_TIME_PREF, 0);
        NetworkScannerUtil.scheduleNewRescan(c, start < 0 ? 0 : start, period, true);
    }
    /** Settings › Library › Look for new videos changed: the scheduler follows the new choice at once. */
    public static void choose(Context c, String value)
    {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(c);
        int period = LookForNewVideos.period(value);
        p.edit().putInt(NetworkAutoRefresh.AUTO_RESCAN_PERIOD, period).apply();
        int start = p.getInt(NetworkAutoRefresh.AUTO_RESCAN_STARTING_TIME_PREF, 0);
        NetworkScannerUtil.scheduleNewRescan(c, start < 0 ? 0 : start, period, true);
    }

    /**
     * D23 (0.158.12 report: SFTP scanned 66 times in five days, 47 by the scheduler) and D14's rule: one scheduled
     * scan every 6 hours. The old default asked the scheduler for one every hour.
     */
    static final int SCHEDULED_PERIOD = 6 * AutomaticScanChoices.HOUR;

    /** The scheduler's period: off stays off; anything more often than every 6 hours becomes every 6 hours. */
    static int scheduledPeriod(int stored)
    {
        if (stored <= 0)
            return 0;
        return Math.max(SCHEDULED_PERIOD, AutomaticScanChoices.nearest(stored));
    }

    private PreviewAutoScanPolicy()
    {
    }
}
