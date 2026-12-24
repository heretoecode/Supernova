package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.net.Uri;
import com.archos.filecorelibrary.ExtStorageManager;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Where a file is, in the words every page, warning and notice uses: a server by the name it was given on the
 * connection's form, else its address; a drive by its own name; else this device. Pages that name the places of many
 * files keep one of these for all of them: the drives are asked for once.
 */
public final class PlaceName
{
    /** What a place without a name is called: by itself, and inside a sentence. */
    private static final String[] HERE = {"This device", "this device"};
    private static final String[] DRIVE = {"USB drive", "the USB drive"};
    private static final String[] MEDIA_SERVER = {"UPnP server", "the media server"};
    private static final String[] NOWHERE = {"Unknown", "the server"};

    private final Context context;
    private Map<String, String> drives;

    public PlaceName(Context context)
    {
        this.context = context;
    }

    /** By itself, in a list of facts: "Seedbox", "Holiday films", "This device". */
    public static String of(Context context, Uri file)
    {
        return new PlaceName(context).of(file);
    }

    /** Inside a sentence: "this device" and "the server" there. */
    public static String within(Context context, Uri file)
    {
        return new PlaceName(context).within(file);
    }

    public String of(Uri file)
    {
        String name = name(file);
        return name != null ? name : nameless(file)[0];
    }

    public String within(Uri file)
    {
        String name = name(file);
        return name != null ? name : nameless(file)[1];
    }

    /** As the first words of a sentence: a name stays as it was given, even in small letters. */
    public String opening(Uri file)
    {
        String name = name(file);
        if (name != null)
        {
            return name;
        }
        String words = nameless(file)[1];
        return words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
    }

    /** The name this place has, or null. */
    private String name(Uri file)
    {
        if (file == null)
        {
            return null;
        }
        if (local(file))
        {
            return driveName(file);
        }
        String given = null;
        try
        {
            given = FilesPageData.givenName(context, file);
        }
        catch (RuntimeException unavailable)
        {
            // Its address will do
        }
        return given != null && !given.trim().isEmpty() ? given.trim() : server(file);
    }

    /** A server without a given name: its address, or null when it has none worth reading. */
    static String server(Uri file)
    {
        String host = file.getHost();
        if (host == null || host.isEmpty() || "upnp".equalsIgnoreCase(file.getScheme()))
        {
            return null;
        }
        String lower = host.toLowerCase(Locale.ROOT);
        return lower.equals("put.io") || lower.endsWith(".put.io") ? "Put.io" : host;
    }

    private static String[] nameless(Uri file)
    {
        if (file == null)
        {
            return NOWHERE;
        }
        if (local(file))
        {
            return onDrive(file) ? DRIVE : HERE;
        }
        return "upnp".equalsIgnoreCase(file.getScheme()) ? MEDIA_SERVER : NOWHERE;
    }

    private static boolean local(Uri file)
    {
        String scheme = file.getScheme();
        return scheme == null || scheme.equalsIgnoreCase("file") || scheme.equalsIgnoreCase("content");
    }

    /** Whether it is on a drive that can be pulled out, not on this device itself. */
    public static boolean onDrive(Uri file)
    {
        return drive(file) != null;
    }

    /** "/storage/1234-ABCD" of a file on that drive; null for everything else. */
    public static String drive(Uri file)
    {
        if (file == null || !local(file) || "content".equalsIgnoreCase(file.getScheme()))
        {
            return null;
        }
        List<String> folders = file.getPathSegments();
        boolean mounted = folders.size() > 1 && folders.get(0).equals("storage");
        boolean built = mounted && (folders.get(1).equals("emulated") || folders.get(1).equals("self"));
        return mounted && !built ? "/storage/" + folders.get(1) : null;
    }

    private String driveName(Uri file)
    {
        String drive = drive(file);
        if (drive == null)
        {
            return null;
        }
        if (drives == null)
        {
            drives = drives();
        }
        String name = drives.get(drive);
        return DRIVE[0].equals(name) ? null : name;
    }

    /** The drives plugged in: "/storage/1234-ABCD" to "Holiday films", or to "USB drive" when it has no name. */
    static Map<String, String> drives()
    {
        Map<String, String> drives = new LinkedHashMap<>();
        ExtStorageManager storage = ExtStorageManager.getExtStorageManager();
        for (List<String> some : Arrays.asList(storage.getExtSdcards(), storage.getExtUsbStorages(),
                                               storage.getExtOtherStorages()))
        {
            for (String path : some)
            {
                String label = storage.getVolumeLabel(path);
                drives.put(path.replaceAll("/+$", ""), label == null || label.isEmpty() ? DRIVE[0] : label);
            }
        }
        return drives;
    }
}
