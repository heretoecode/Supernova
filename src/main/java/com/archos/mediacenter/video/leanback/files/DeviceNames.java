package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * P114 (owner, approved 7 Dec; mock-up network-names/01; FILES.md): devices found on the network announce long
 * technical names ("192.168.1.31 - Sonos Ray Media Server - RINCON_…", "BRW1A2B3C4D5E6F"). Line 1 is the plain name,
 * line 2 the kind, model and address, and each kind has its own icon. The full original name stays in the details.
 */
public final class DeviceNames
{
    private static final Pattern ADDRESS = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?");
    private static final Pattern SERIAL = Pattern.compile("(?i)(rincon_[0-9a-f]+|uuid:.*|[0-9a-f]{12,}.*)");
    private static final String[][] PRINTERS = {
        {"BRW", "Brother"}, {"BRN", "Brother"}, {"NPI", "HP"}, {"HP", "HP"}, {"EPSON", "Epson"},
        {"CANON", "Canon"}, {"KM", "Konica Minolta"}, {"XRX", "Xerox"}};

    /** What a found device shows: line 1, line 2 and its icon. */
    public record Shown(String name, String line, String icon)
    {
    }

    private DeviceNames()
    {
    }

    /** {@code smb} says whether it answered as shared folders (SMB) or as a media server (UPnP). */
    public static Shown shown(String raw, boolean smb, Uri uri)
    {
        String original = raw == null ? "" : raw.trim();
        String address = null;
        List<String> parts = new ArrayList<>();
        for (String part : original.split("\\s+-\\s+"))
        {
            String piece = part.trim();
            if (piece.isEmpty())
                continue;
            if (ADDRESS.matcher(piece).matches())
            {
                address = piece;
                continue;
            }
            if (SERIAL.matcher(piece).matches())
                continue;
            parts.add(piece);
        }
        if (address == null && uri != null && uri.getHost() != null && ADDRESS.matcher(uri.getHost()).matches())
            address = uri.getHost();
        String printer = printer(original);
        if (printer != null)
            return new Shown(printer + " printer", join(smb ? "SMB" : null, smb ? "Shared folders" : "Media server",
                                                        original), "printer");
        String model = parts.isEmpty() ? null : parts.get(parts.size() - 1).replaceAll("(?i)\\s*media server$", "");
        boolean speaker = original.toLowerCase(Locale.ROOT).contains("sonos");
        if (speaker)
        {
            String room = parts.size() > 1 ? parts.get(0) : null;
            String sonos = model == null || model.isEmpty() ? "Sonos speaker" : model;
            if (!sonos.toLowerCase(Locale.ROOT).startsWith("sonos"))
                sonos = "Sonos " + sonos;
            if (room != null && !room.equalsIgnoreCase(sonos))
                return new Shown(room, join(sonos, "Speaker", address), "speaker");
            return new Shown(sonos, join("Speaker", address), "speaker");
        }
        if (smb)
        {
            String name = parts.isEmpty() ? "Unnamed computer" : String.join(" - ", parts);
            return new Shown(name, join("SMB", "Shared folders", address), "tv");
        }
        if (parts.isEmpty())
            return new Shown("Unnamed media server", join("Media server", address), "tv");
        String name = parts.get(0);
        String detail = parts.size() > 1 ? model : null;
        return new Shown(name, join(detail, "Media server", address), "tv");
    }

    /** "Brother" for a printer's raw network name (BRW + its hardware address, NPI…, EPSON…), else null. */
    static String printer(String raw)
    {
        String upper = raw.toUpperCase(Locale.ROOT);
        if (upper.contains("PRINTER"))
            return raw.replaceAll("(?i)\\s*printer.*$", "").trim().isEmpty() ? "Network"
                : raw.replaceAll("(?i)\\s*printer.*$", "").trim();
        for (String[] maker : PRINTERS)
            if (upper.startsWith(maker[0]) && upper.substring(maker[0].length()).matches("[0-9A-F]{6,12}"))
                return maker[1];
        return null;
    }

    private static String join(String... pieces)
    {
        StringBuilder line = new StringBuilder();
        for (String piece : pieces)
        {
            if (piece == null || piece.isEmpty())
                continue;
            if (line.length() > 0)
                line.append(" · ");
            line.append(piece);
        }
        return line.toString();
    }
}
