package com.archos.mediacenter.video.scanning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class ScanHistoryStoreTest
{
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    private ScanProgress row(int index, ScanProgress.Failure failure)
    {
        return new ScanProgress("job-" + index, "source", "USB drive Backup #1", 50, -1, 3, 1, 2, 1000 + index, 420,
                                false, false, failure);
    }

    @Test public void keepsTenNewestFinishedSourcesAcrossProcessRestart() throws Exception
    {
        File location = new File(temporary.getRoot(), "scans");
        ScanHistoryStore store = new ScanHistoryStore(location);
        store.load();
        assertTrue(store.recent().isEmpty());
        for (int i = 0; i < 14; i++)
            store.append(row(i, i == 13 ? ScanProgress.Failure.CANCELLED : ScanProgress.Failure.NONE));
        List<ScanProgress> published = store.recent();
        ScanHistoryStore restarted = new ScanHistoryStore(location);
        restarted.load();
        assertEquals(10, restarted.recent().size());
        assertEquals("job-13", restarted.recent().get(0).batchId);
        assertEquals("job-4", restarted.recent().get(9).batchId);
        ScanProgress item = restarted.recent().get(0);
        assertEquals(1013, item.startedUtcMs);
        assertEquals(420, item.durationMs);
        assertEquals(3, item.added);
        assertEquals(1, item.removed);
        assertEquals(2, item.updated);
        assertEquals(-1, item.total);
        assertEquals("Scan stopped", item.failureReason());
        assertThrows(UnsupportedOperationException.class, () -> published.clear());
        store.append(row(14, ScanProgress.Failure.NONE));
        assertEquals("job-13", published.get(0).batchId);
    }

    /** R167: the app and its helper process both record a finished scan; it is kept once. */
    @Test public void aScanRecordedTwiceIsKeptOnce() throws Exception
    {
        ScanHistoryStore store = new ScanHistoryStore(new File(temporary.getRoot(), "twice"));
        store.load();
        store.append(row(1, ScanProgress.Failure.NONE));
        store.append(row(2, ScanProgress.Failure.NONE));
        store.append(row(2, ScanProgress.Failure.NONE));
        assertEquals(2, store.recent().size());
        assertEquals("job-2", store.recent().get(0).batchId);
        assertEquals("job-1", store.recent().get(1).batchId);
    }

    @Test public void corruptHistoryIsReportedAndDoesNotPublishPartialData() throws Exception
    {
        File location = temporary.newFile();
        ScanHistoryStore store = new ScanHistoryStore(location);
        store.append(row(1, ScanProgress.Failure.NONE));
        try (FileOutputStream corrupt = new FileOutputStream(location))
        {
            corrupt.write(new byte[] {0, 0, 0, 99});
        }
        assertThrows(IOException.class, store::load);
        assertEquals("job-1", store.recent().get(0).batchId);
    }

    @Test public void unreadableHistoryIsSetAsideSoTheNextScanStartsClean() throws Exception
    {
        File location = temporary.newFile();
        try (FileOutputStream corrupt = new FileOutputStream(location))
        {
            corrupt.write(new byte[] {0, 0, 0, 1, 0, 0, 0, 1, 0, 9});
        }
        ScanHistoryStore store = new ScanHistoryStore(location);
        assertThrows(IOException.class, store::load);
        store.append(row(2, ScanProgress.Failure.NONE));
        ScanHistoryStore restarted = new ScanHistoryStore(location);
        restarted.load();
        assertEquals(1, restarted.recent().size());
        assertEquals("job-2", restarted.recent().get(0).batchId);
    }

    @Test public void scansFinishedInTwoProcessesAreBothKept() throws Exception
    {
        File location = temporary.newFile();
        assertTrue(location.delete());
        ScanHistoryStore first = new ScanHistoryStore(location);
        ScanHistoryStore second = new ScanHistoryStore(location);
        first.append(row(1, ScanProgress.Failure.NONE));
        second.append(row(2, ScanProgress.Failure.NONE));
        ScanHistoryStore restarted = new ScanHistoryStore(location);
        restarted.load();
        assertEquals(2, restarted.recent().size());
        assertEquals("job-2", restarted.recent().get(0).batchId);
        assertEquals("job-1", restarted.recent().get(1).batchId);
    }
}
