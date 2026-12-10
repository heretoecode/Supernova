package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;

import com.archos.mediacenter.video.leanback.adapter.object.Box;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P115 (owner, 10 Dec 2026, screenshot of Files › This Device on 0.158.21): rows read "External drive: <label>
 * (<maker> USB drive)" and the two drives came #2 before #1. Now "<label> · <model>", "USB drive" on the second line
 * only, sorted by name ignoring case; Internal storage's second line starts "This device". Made-up drive names.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class P115DriveNamesTest
{
    @Test
    public void aDriveReadsLabelThenModel()
    {
        assertEquals("Backup #1 · SanDisk", DeviceLine.driveName("External drive: Backup #1 (SanDisk USB drive)"));
        assertEquals("Films · Seagate Expansion", DeviceLine.driveName("External drive: Films (Seagate Expansion)"));
        assertEquals("Films", DeviceLine.driveName("USB storage: Films"));
        assertEquals("SanDisk", DeviceLine.driveName("External drive: (SanDisk USB drive)"));
        assertEquals("USB drive", DeviceLine.driveName(null));
    }

    @Test
    public void internalStorageFirstThenDrivesByNameIgnoringCase()
    {
        List<Box> boxes = Arrays.asList(
            new Box(Box.ID.USB, "External drive: BackUp #2 (Seagate Expansion USB drive)", 0, "/not-mounted-2"),
            new Box(Box.ID.FOLDERS, "Internal storage", 0),
            new Box(Box.ID.USB, "External drive: Backup #1 (SanDisk USB drive)", 0, "/not-mounted-1"));
        List<FilesPage.Device> devices = FilesPageData.devices(boxes, new ArrayList<>());
        assertEquals(3, devices.size());
        assertEquals("Internal storage", devices.get(0).name);
        assertEquals("This device", devices.get(0).kind);
        assertEquals("Backup #1 · SanDisk", devices.get(1).name);
        assertEquals("BackUp #2 · Seagate Expansion", devices.get(2).name);
        assertEquals("USB drive", devices.get(1).kind);
        assertEquals("This device · 0 videos", DeviceLine.second(devices.get(0).kind, 0, 0, 0));
    }
}
