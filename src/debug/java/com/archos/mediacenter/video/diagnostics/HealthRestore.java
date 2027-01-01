package com.archos.mediacenter.video.diagnostics;

import android.content.Context;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediacenter.video.utils.backup.BackupImportPreparation;
import com.archos.mediacenter.video.utils.backup.CanonicalMatchMaterial;
import com.archos.mediacenter.video.utils.backup.LogicalBackupCatalog;
import com.archos.mediacenter.video.utils.backup.PortablePhysicalReferences;
import com.archos.mediacenter.video.utils.backup.PreferenceRestoreTransaction;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;

/**
 * A backup put back by the steps that Settings takes, and why it couldn't be (the test expansion, check 36): the row in
 * Settings only says "Didn't finish". Each part of the backup is prepared by itself too, so that the guilty one shows.
 */
final class HealthRestore
{
    private HealthRestore()
    {
    }

    static JSONObject tried(Context context, String path) throws JSONException
    {
        JSONObject told = new JSONObject();
        try (var source = new FileInputStream(new File(path));
             var imported = BackupImportPreparation.prepare(context, source, () -> false))
        {
            Map<BackupCategory, JSONObject> payloads = imported.payloads(() -> false);
            told.put("parts", payloads.keySet().toString());
            JSONObject parts = new JSONObject();
            for (Map.Entry<BackupCategory, JSONObject> part : payloads.entrySet())
            {
                try
                {
                    prepared(context, Map.of(part.getKey(), part.getValue()));
                }
                catch (Exception | LinkageError failure)
                {
                    parts.put(part.getKey().name(), trace(failure));
                }
            }
            told.put("parts that can't be prepared", parts);
            told.put("step", "prepare");
            PreferenceRestoreTransaction.Plan plan = prepared(context, payloads);
            told.put("step", "apply");
            StringBuilder reached = new StringBuilder();
            new PreferenceRestoreTransaction(context).apply(plan, () -> false, at -> reached.append(at).append(' '));
            told.put("reached", reached.toString());
            told.put("step", "done");
        }
        catch (Exception | LinkageError failure)
        {
            told.put("failed", trace(failure));
        }
        return told;
    }

    private static PreferenceRestoreTransaction.Plan prepared(Context context, Map<BackupCategory, JSONObject> parts)
        throws Exception
    {
        LogicalBackupCatalog catalog = LogicalBackupCatalog.capture(context, () -> false);
        return new PreferenceRestoreTransaction(context).prepareCanonicalMatches(
            parts, catalog.snapshot, new PortablePhysicalReferences(context, catalog.physical),
            CanonicalMatchMaterial.PROVIDER, () -> false);
    }

    private static String trace(Throwable failure)
    {
        StringWriter words = new StringWriter();
        failure.printStackTrace(new PrintWriter(words));
        return words.toString().substring(0, Math.min(2500, words.toString().length()));
    }
}
