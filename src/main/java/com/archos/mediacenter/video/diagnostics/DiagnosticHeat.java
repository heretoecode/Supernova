package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/**
 * 0.160.6 item 3 (owner, 22 Dec 2026): how warm the Shield gets while something plays or a scan runs, and whether it
 * slows itself down for the heat. One reading a minute. Android keeps the temperature itself from most apps; what it
 * does not let Supernova read is "not available" in the report, never guessed.
 */
final class DiagnosticHeat
{
    /** A figure this device or this Android does not give. */
    static final int NOT_AVAILABLE = -1;
    /** Android's "moderate" and above: the device is slowing down for the heat ("light" is felt by nobody). */
    static final int SLOWING = 2;
    /** Android's headroom at which it starts slowing down hard is 1.00. */
    static final int TIGHT_PERCENT = 100;
    /**
     * The processor held under this share of the best speed it was allowed in the same report is a slowdown whatever
     * Android calls it. (A limit that never moves is how the device is set up, not heat.)
     */
    static final int HELD_PERCENT = 90;

    private static final File THERMAL = new File("/sys/class/thermal");
    private static final File PROCESSORS = new File("/sys/devices/system/cpu");

    private DiagnosticHeat()
    {
    }

    /** This minute's reading. Runs on the diagnostics thread. */
    static Object[] reading(Context context, String during)
    {
        int status = NOT_AVAILABLE;
        int headroom = NOT_AVAILABLE;
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (power != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            status = power.getCurrentThermalStatus();
        if (power != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        {
            float used = power.getThermalHeadroom(0);
            headroom = Float.isNaN(used) || used < 0 ? NOT_AVAILABLE : Math.round(used * 100);
        }
        return new Object[] {"during", during, "thermal_status", status, "headroom_percent", headroom, "degrees",
                             degrees(THERMAL), "speed_percent", speed(PROCESSORS)};
    }

    /** The hottest of the device's own sensors in whole degrees, where Android lets an app read them. */
    static int degrees(File thermal)
    {
        int hottest = NOT_AVAILABLE;
        File[] zones = thermal.listFiles((folder, name) -> name.startsWith("thermal_zone"));
        if (zones == null)
            return NOT_AVAILABLE;
        for (File zone : zones)
        {
            long value = number(new File(zone, "temp"));
            // Most kernels write thousandths of a degree, a few whole degrees; a sensor that is off says 0 or less.
            long degrees = value > 1000 ? Math.round(value / 1000.0) : value;
            if (degrees > 0 && degrees < 150)
                hottest = Math.max(hottest, (int) degrees);
        }
        return hottest;
    }

    /** How fast the processor is allowed to go, as a share of its full speed: the most any core is held back. */
    static int speed(File processors)
    {
        int lowest = NOT_AVAILABLE;
        File[] cores = processors.listFiles((folder, name) -> name.matches("cpu[0-9]+"));
        if (cores == null)
            return NOT_AVAILABLE;
        for (File core : cores)
        {
            long full = number(new File(core, "cpufreq/cpuinfo_max_freq"));
            long allowed = number(new File(core, "cpufreq/scaling_max_freq"));
            if (full <= 0 || allowed <= 0)
                continue;
            int percent = (int) Math.min(100, allowed * 100 / full);
            lowest = lowest == NOT_AVAILABLE ? percent : Math.min(lowest, percent);
        }
        return lowest;
    }

    private static long number(File file)
    {
        try (BufferedReader reader = new BufferedReader(new FileReader(file)))
        {
            String line = reader.readLine();
            return line == null ? NOT_AVAILABLE : Long.parseLong(line.trim());
        }
        catch (IOException | RuntimeException kept)
        {
            return NOT_AVAILABLE;
        }
    }

    /** What the readings of one report add up to. */
    static final class Total
    {
        int minutes;
        int hottest = NOT_AVAILABLE;
        long degrees;
        int warm;
        int slowed;
        int worstStatus = NOT_AVAILABLE;
        int headroom = NOT_AVAILABLE;
        int speed = NOT_AVAILABLE;
        long firstSlowedUtc;
        String slowedDuring = "";
    }

    static Total total(List<JSONObject> window)
    {
        Total total = new Total();
        int best = 0;
        for (JSONObject record : window)
            if (record.optString("event").equals("heat_reading"))
                best = Math.max(best, record.optInt("speed_percent", NOT_AVAILABLE));
        for (JSONObject record : window)
        {
            if (!record.optString("event").equals("heat_reading"))
                continue;
            total.minutes++;
            int degrees = record.optInt("degrees", NOT_AVAILABLE);
            int status = record.optInt("thermal_status", NOT_AVAILABLE);
            int speed = record.optInt("speed_percent", NOT_AVAILABLE);
            if (degrees > 0)
            {
                total.hottest = Math.max(total.hottest, degrees);
                total.degrees += degrees;
                total.warm++;
            }
            total.worstStatus = Math.max(total.worstStatus, status);
            total.headroom = Math.max(total.headroom, record.optInt("headroom_percent", NOT_AVAILABLE));
            if (speed > 0)
                total.speed = total.speed == NOT_AVAILABLE ? speed : Math.min(total.speed, speed);
            boolean held = speed > 0 && speed * 100 < best * HELD_PERCENT;
            if (status < SLOWING && !held)
                continue;
            total.slowed++;
            if (total.firstSlowedUtc == 0)
            {
                total.firstSlowedUtc = record.optLong("utc_ms");
                total.slowedDuring = record.optString("during");
            }
        }
        return total;
    }

    /** "Temperature and slowing down": always there, saying what could not be read. Pure. */
    static String report(List<JSONObject> window)
    {
        Total total = total(window);
        if (total.minutes == 0)
            return "Temperature and slowing down: nothing played or was scanned for a whole minute in this report\n\n";
        StringBuilder text = new StringBuilder("Temperature and slowing down (").append(total.minutes)
            .append(total.minutes == 1 ? " minute" : " minutes").append(" of playing and scanning)\n  Temperature: ");
        if (total.warm == 0)
            text.append("not available (Android does not let Supernova read it here)");
        else
            text.append(total.hottest).append(" °C at the hottest, ").append(total.degrees / total.warm)
                .append(" °C on average");
        text.append("\n  Slowing down for heat: ");
        boolean known = total.worstStatus >= 0 || total.speed > 0;
        if (!known)
            text.append("not available");
        else if (total.slowed == 0)
            text.append("never").append(total.worstStatus > 0 ? " (warm at times)" : "");
        else
            text.append("FINDING: ").append(slowed(total));
        text.append("\n  Processor: ").append(total.speed <= 0 ? "not available"
                                              : total.speed >= 100 ? "allowed its full speed throughout"
                                              : "allowed " + total.speed + " % of its full speed at the lowest");
        text.append("\n  Room left before Android slows it: ")
            .append(total.headroom < 0 ? "not available"
                    : String.format(Locale.UK, "%d %% used at the most", total.headroom));
        if (total.headroom >= TIGHT_PERCENT)
            text.append(" · FINDING: none left");
        return text.append("\n\n").toString();
    }

    /** "6 of 40 minutes (moderate), first on 22 Dec 20:14 while playing". */
    static String slowed(Total total)
    {
        return total.slowed + " of " + total.minutes + " minutes (" + level(total.worstStatus) + "), first on "
            + DiagnosticReportWindow.when(total.firstSlowedUtc) + " during " + total.slowedDuring;
    }

    /** Android's own words for its thermal levels. */
    static String level(int status)
    {
        String[] words = {"processor held back", "processor held back", "moderate", "severe", "critical",
                          "emergency", "shutting down"};
        return status >= 0 && status < words.length ? words[status] : "level not given";
    }
}
