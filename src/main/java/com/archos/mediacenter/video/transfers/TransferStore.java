package com.archos.mediacenter.video.transfers;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The queue on the device's own private storage, written whole each time something changes and swapped in at once, so
 * a power cut leaves the last good one. How far each copy has got is kept apart ({@link BlockLog}).
 */
final class TransferStore
{
    private static final int VERSION = 1;

    /** What is kept. */
    static final class Kept
    {
        final List<Transfer> transfers = new ArrayList<>();
        final List<FollowedSeries> series = new ArrayList<>();
        /** Unfinished copies of cancelled transfers, still to be cleared away, each with the folder it was sent to. */
        final Map<String, String> leftovers = new LinkedHashMap<>();
        /** The folders already looked through for unfinished copies nothing knows of. */
        final Set<String> lookedThrough = new LinkedHashSet<>();
        boolean boostAll;
    }

    private final File folder;

    TransferStore(File folder)
    {
        this.folder = folder;
    }

    private File file()
    {
        return new File(folder, "queue.json");
    }

    boolean exists()
    {
        return file().isFile();
    }

    /** Where the pieces of one copy are written down. */
    File log(String id)
    {
        return new File(folder, id + ".blocks");
    }

    Kept load() throws IOException
    {
        Kept kept = new Kept();
        if (!exists())
        {
            return kept;
        }
        try
        {
            JSONObject all = new JSONObject(new String(Files.readAllBytes(file().toPath()), StandardCharsets.UTF_8));
            JSONArray transfers = all.getJSONArray("transfers");
            for (int index = 0; index < transfers.length(); index++)
            {
                kept.transfers.add(Transfer.read(transfers.getJSONObject(index)));
            }
            JSONArray series = all.getJSONArray("series");
            for (int index = 0; index < series.length(); index++)
            {
                kept.series.add(FollowedSeries.read(series.getJSONObject(index)));
            }
            JSONObject leftovers = all.getJSONObject("leftovers");
            for (Iterator<String> paths = leftovers.keys(); paths.hasNext();)
            {
                String path = paths.next();
                kept.leftovers.put(path, leftovers.getString(path));
            }
            JSONArray lookedThrough = all.getJSONArray("lookedThrough");
            for (int index = 0; index < lookedThrough.length(); index++)
            {
                kept.lookedThrough.add(lookedThrough.getString(index));
            }
            kept.boostAll = all.optBoolean("boostAll");
        }
        catch (JSONException damaged)
        {
            throw new IOException("The kept queue can't be read", damaged);
        }
        return kept;
    }

    void save(Kept kept) throws IOException
    {
        JSONObject all = new JSONObject();
        try
        {
            JSONArray transfers = new JSONArray();
            for (Transfer transfer : kept.transfers)
            {
                transfers.put(transfer.write());
            }
            JSONArray series = new JSONArray();
            for (FollowedSeries one : kept.series)
            {
                series.put(one.write());
            }
            all.put("version", VERSION);
            all.put("transfers", transfers);
            all.put("series", series);
            all.put("leftovers", new JSONObject(kept.leftovers));
            all.put("lookedThrough", new JSONArray(kept.lookedThrough));
            all.put("boostAll", kept.boostAll);
        }
        catch (JSONException impossible)
        {
            throw new IOException(impossible);
        }
        if (!folder.isDirectory() && !folder.mkdirs())
        {
            throw new IOException("No room for the queue");
        }
        File next = new File(folder, "queue.next");
        try (FileOutputStream out = new FileOutputStream(next))
        {
            out.write(all.toString().getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        if (!next.renameTo(file()))
        {
            throw new IOException("The queue couldn't be kept");
        }
    }
}
