package com.archos.mediacenter.video.health;

import android.net.Uri;

import com.archos.mediaprovider.video.MissingMediaActions.StoredFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Tests elsewhere publish a missing-files inventory built from markers, as the count worker does. */
public final class InventoryFixture
{
    private InventoryFixture()
    {
    }

    /**
     * @param paths   each title's stored path, by id
     * @param markers the health markers ("media:<id>" → the path found missing)
     */
    public static MissingFilesRepository.Inventory publish(Map<Long, String> paths, Map<String, Object> markers)
    {
        List<StoredFile> rows = new ArrayList<>();
        Map<Long, String> titles = new HashMap<>();
        for (Map.Entry<Long, String> path : paths.entrySet())
        {
            rows.add(new StoredFile(path.getKey(), path.getValue(), 1000));
            titles.put(path.getKey(), "Made-up title " + path.getKey());
        }
        MissingFilesRepository.Inventory inventory = MissingFilesRepository.build(
            rows, titles, Set.of(), markers,
            List.of(new MissingFilesRepository.Source(Uri.parse("sftp://box.example/media"), "Seedbox")));
        MissingFilesRepository.publish(inventory);
        return inventory;
    }

    public static void clear()
    {
        MissingFilesRepository.publish(null);
    }
}
