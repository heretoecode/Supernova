package com.archos.mediacenter.video.leanback.files;

import android.text.TextUtils;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.diagnostics.ConnectionFigures.Did;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Files › Your Library › How Your Connections Did (FILES.md; network-stats-v1/tv/01; #121): each connection's speed,
 * reliability and a plain verdict over the last 7 days. Read only. Every figure comes from the diagnostics (0.160.4),
 * so nothing is shown that the report doesn't measure.
 */
final class ConnectionWeek
{
    static final String HEADING = "How Your Connections Did";
    static final String NOTE =
        "The last 7 days, measured while playing and scanning. A 4K film needs about 10 MB/s.";
    static final String NOT_MEASURING = "Nothing new is measured while Diagnostic logging is off (Settings).";
    /** What a 4K film needs, and what copes with anything there is, in megabytes a second. */
    private static final double FOR_4K = 10;
    private static final double FOR_ANYTHING = 100;
    /** A connection that drops now and then is nothing to mend; more often than this it is. */
    private static final int DROPS_FORGIVEN = 2;

    /** One row: a connection, or the USB drives together. */
    static final class Line
    {
        final String icon;
        final String name;
        /** "SMB", or the drives' names; it opens the second line. */
        final String kind;
        final boolean drives;
        final Did did;

        Line(String icon, String name, String kind, boolean drives, Did did)
        {
            this.icon = icon;
            this.name = name;
            this.kind = kind;
            this.drives = drives;
            this.did = did;
        }

        /** The line and the reliability label turn the soft red: something here is worth a look. */
        boolean worthALook()
        {
            return did.pauses() > 0 || did.drops() > (drives ? 0 : DROPS_FORGIVEN);
        }

        /** "SMB · Fine for 4K · 6 plays · 3 scans". */
        String second()
        {
            List<String> parts = new ArrayList<>();
            parts.add(kind);
            parts.add(verdict());
            if (did.plays() > 0)
            {
                parts.add(counted(did.plays(), "play"));
            }
            if (did.scans() > 0)
            {
                parts.add(counted(did.scans(), "scan"));
            }
            return TextUtils.join(" · ", parts);
        }

        String verdict()
        {
            if (!did.used())
            {
                return "Not used this week";
            }
            if (did.pauses() > 0)
            {
                return "Too slow for 4K at times: " + counted(did.pauses(), "pause") + " to fill up";
            }
            double speed = did.speed();
            if (speed < 0)
            {
                return did.plays() > 0 ? "Played without a pause" : "Too little read to say";
            }
            return speed >= FOR_ANYTHING ? "Fine for everything" : speed >= FOR_4K ? "Fine for 4K" : "Too slow for 4K";
        }

        String reliability()
        {
            if (!did.used())
            {
                return "Unknown";
            }
            if (drives)
            {
                return did.drops() == 0 ? "No errors" : counted(did.drops(), "error");
            }
            return did.drops() == 0 ? "No drops" : "Dropped " + did.drops() + "×";
        }
    }

    private ConnectionWeek()
    {
    }

    /** Your connections as Files lists them, then the drives together; a server listed twice is one row. */
    static List<Line> lines(List<FilesPage.Connection> connections, List<FilesPage.Device> devices)
    {
        Map<String, Did> week = Diagnostics.connectionWeek();
        List<Line> lines = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (FilesPage.Connection connection : connections)
        {
            String place = Diagnostics.placeOf(connection.root);
            if (place.isEmpty() || !seen.add(place))
            {
                continue;
            }
            String kind = ConnectionLine.kind(connection.root.getScheme());
            lines.add(new Line(FilesPage.connectionIcon(kind), connection.name, kind, false, did(week, place)));
        }
        List<String> names = new ArrayList<>();
        Did drives = new Did();
        for (FilesPage.Device device : devices)
        {
            if (!device.removable || device.path == null)
            {
                continue;
            }
            names.add(device.name);
            drives = drives.plus(did(week, Diagnostics.placeOf(android.net.Uri.parse("file://" + device.path))));
        }
        if (!names.isEmpty())
        {
            lines.add(new Line("usbdrive", names.size() == 1 ? "USB drive" : "USB drives",
                               TextUtils.join(" · ", names), true, drives));
        }
        return lines;
    }

    private static Did did(Map<String, Did> week, String place)
    {
        Did did = week.get(place);
        return did == null ? new Did() : did;
    }

    /** "SMB 92 MB/s · SFTP 38 MB/s", each type's connections together; empty when none has a speed yet. */
    static String byType(List<Line> lines)
    {
        Map<String, Did> types = new LinkedHashMap<>();
        for (Line line : lines)
        {
            types.merge(line.drives ? "USB" : line.kind, line.did, Did::plus);
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Did> type : types.entrySet())
        {
            if (type.getValue().speed() >= 0)
            {
                parts.add(type.getKey() + " " + speed(type.getValue()));
            }
        }
        return TextUtils.join(" · ", parts);
    }

    /** "92 MB/s", "9.4 MB/s"; "Unknown" when too little was read. */
    static String speed(Did did)
    {
        double speed = did.speed();
        if (speed < 0)
        {
            return "Unknown";
        }
        // Under the 4K line a tenth tells: 9.6 must not read as 10.
        double tenth = Math.floor(speed * 10) / 10;
        boolean whole = speed >= FOR_4K || tenth == Math.rint(tenth);
        return String.format(Locale.UK, whole ? "%.0f MB/s" : "%.1f MB/s", speed >= FOR_4K ? Math.floor(speed) : tenth);
    }

    private static String counted(long n, String one)
    {
        return n + " " + one + (n == 1 ? "" : "s");
    }

    /** Draws the section, or nothing at all when there is neither a connection nor a drive. */
    static void draw(FileRows rows, LinearLayout column, List<Line> lines)
    {
        if (lines.isEmpty())
        {
            return;
        }
        rows.heading(column, HEADING, "gauge", true);
        rows.note(column, Diagnostics.enabled() ? NOTE : NOTE + " " + NOT_MEASURING);
        for (Line line : lines)
        {
            int second = line.worthALook() ? FileRows.WORTH_A_LOOK : FilesPage.SECOND_LINE;
            rows.statRow(column, line.icon, line.name, line.second(), second,
                         new FileRows.Figure(speed(line.did), "average speed", FilesPage.SECOND_LINE),
                         new FileRows.Figure(line.reliability(), "reliability", second));
        }
        String types = byType(lines);
        if (!types.isEmpty())
        {
            rows.statRow(column, "layers", "By connection type", types, "", false);
        }
    }
}
