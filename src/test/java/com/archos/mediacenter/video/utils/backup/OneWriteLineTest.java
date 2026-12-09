package com.archos.mediacenter.video.utils.backup;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.os.SystemClock;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * Step 2 item 17 (7 Dec report: "the backup's write stage ran twice in the same second"): it was one diagnostics line
 * per category inside one write. One backup now writes one "write" line, with the rows and bytes of all of it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class OneWriteLineTest
{
    @Test
    public void oneBackupWritesOneWriteLine() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        Diagnostics.clearAll(app);
        File folder = Files.createTempDirectory("one-write").toFile();
        File archive = new File(folder, "archive.zip");
        try
        {
            JSONObject audio = new JSONObject().put("schema", 1).put("category", "AUDIO").put("values",
                                                                                              new JSONObject());
            JSONObject locations = new JSONObject().put("schema", 1).put("rows", new JSONArray());
            BackupDiagnostics.run("export", "collect", () -> {
                LogicalBackupArchive.writeCategories(archive, Map.of(BackupCategory.AUDIO, audio,
                                                                     BackupCategory.LOCATIONS, locations), () -> false);
                return null;
            });
            Object flight = ReflectionHelpers.getStaticField(Diagnostics.class, "FLIGHT");
            Method snapshot = flight.getClass().getDeclaredMethod("snapshot", long.class);
            snapshot.setAccessible(true);
            int writes = 0;
            for (String line : ((String) snapshot.invoke(flight, SystemClock.elapsedRealtime())).split("\n"))
            {
                if (line.isEmpty())
                    continue;
                JSONObject record = new JSONObject(line);
                if (record.optString("event").equals("backup_stage") && record.optString("stage").equals("write"))
                    writes++;
            }
            assertEquals("one write line for one backup of two categories", 1, writes);
        }
        finally
        {
            archive.delete();
            folder.delete();
            Diagnostics.setEnabled(app, false);
        }
    }
}
