package com.archos.mediacenter.video.leanback.files;

import java.text.NumberFormat;
import java.util.Locale;

/** Wording for Files › This Device rows (mock-up network-files-tabs/01). */
public final class DeviceLine
{
    private DeviceLine()
    {
    }

    /** "14.2 GB", "1.1 TB", "512 MB": one decimal below 100, whole numbers above; decimal units as drives use. */
    public static String size(long bytes)
    {
        double value = Math.max(0, bytes);
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unit = 0;
        while (value >= 1000 && unit < units.length - 1)
        {
            value /= 1000;
            unit++;
        }
        String number = value >= 100 || unit == 0 ? String.valueOf(Math.round(value))
            : String.format(Locale.UK, "%.1f", value).replace(".0", "");
        return number + " " + units[unit];
    }

    /** "SanDisk USB drive · 1,203 videos · 1.1 TB free of 2 TB" (the kind is left out for this device itself). */
    public static String second(String kind, long videos, long freeBytes, long totalBytes)
    {
        StringBuilder line = new StringBuilder();
        if (kind != null && !kind.isEmpty())
        {
            line.append(kind).append(" · ");
        }
        line.append(NumberFormat.getIntegerInstance(Locale.UK).format(videos));
        line.append(videos == 1 ? " video" : " videos");
        if (totalBytes > 0)
        {
            line.append(" · ").append(size(freeBytes)).append(" free of ").append(size(totalBytes));
        }
        return line.toString();
    }

    /** P115: what Android calls a drive before its own label. */
    private static final java.util.regex.Pattern PREFIX =
        java.util.regex.Pattern.compile("^(?i)(External drive|External storage|USB storage|USB drive)\\s*:\\s*");
    /** P115: "(SanDisk USB drive)", "(Seagate Expansion)": the maker and model after the label. */
    private static final java.util.regex.Pattern MODEL = java.util.regex.Pattern.compile("^(.*?)\\s*\\(([^()]*)\\)\\s*$");

    /**
     * P115 (owner, 10 Dec; as P114 tidies network names): "External drive: Films (SanDisk USB drive)" reads "Films ·
     * SanDisk": the label, then the maker or model; "USB drive" stays on the second line only. Pure.
     */
    public static String driveName(String raw)
    {
        String name = raw == null ? "" : PREFIX.matcher(raw.trim()).replaceFirst("");
        String label = name;
        String model = "";
        java.util.regex.Matcher parts = MODEL.matcher(name);
        if (parts.matches())
        {
            label = parts.group(1).trim();
            model = parts.group(2).replaceAll("(?i)\\s*\\b(USB (drive|device|storage)|drive)\\s*$", "").trim();
        }
        if (label.isEmpty())
            return model.isEmpty() ? "USB drive" : model;
        if (model.isEmpty() || model.equalsIgnoreCase(label))
            return label;
        return label + " · " + model;
    }

    /** P115: drives listed by name, ignoring case ("Backup #1" before "BackUp #2"); the device's own storage first. */
    public static final java.util.Comparator<FilesPage.Device> ORDER = (a, b) -> {
        if (a.removable != b.removable)
            return a.removable ? 1 : -1;
        int byName = String.CASE_INSENSITIVE_ORDER.compare(a.name, b.name);
        return byName != 0 ? byName : a.name.compareTo(b.name);
    };

    /** The drives that can be unplugged, folder to name: "/storage/1234-ABCD" to "Holiday films". */
    static java.util.Map<String, String> removable(java.util.List<FilesPage.Device> devices)
    {
        java.util.Map<String, String> drives = new java.util.LinkedHashMap<>();
        for (FilesPage.Device device : devices)
        {
            if (device.removable && device.path != null && !device.path.isEmpty())
            {
                drives.put(device.path.replaceAll("/+$", ""), device.name.split(" · ")[0]);
            }
        }
        return drives;
    }

    /** R274: whether two readings of the drives would draw the same rows. */
    static boolean same(java.util.List<FilesPage.Device> one, java.util.List<FilesPage.Device> other)
    {
        boolean same = one.size() == other.size();
        for (int i = 0; same && i < one.size(); i++)
        {
            FilesPage.Device a = one.get(i);
            FilesPage.Device b = other.get(i);
            same = a.name.equals(b.name) && a.videos == b.videos && a.freeBytes == b.freeBytes
                   && a.totalBytes == b.totalBytes;
        }
        return same;
    }

    /** Share of the drive in use, 0–1000 for a progress bar. */
    public static int used(long freeBytes, long totalBytes)
    {
        if (totalBytes <= 0)
        {
            return 0;
        }
        long used = Math.max(0, totalBytes - Math.max(0, freeBytes));
        return (int) Math.min(1000, used * 1000 / totalBytes);
    }
}
