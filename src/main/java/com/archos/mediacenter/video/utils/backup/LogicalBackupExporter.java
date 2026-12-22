package com.archos.mediacenter.video.utils.backup;

import android.content.Context;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.HomeIntentCodec;
import com.archos.mediacenter.video.leanback.LegacyViewingSnapshot;
import com.archos.mediacenter.video.leanback.PortablePreferredVersions;
import com.archos.mediacenter.video.leanback.PortableReviewNotes;
import com.archos.mediacenter.video.leanback.PortableViewingChoices;
import com.archos.mediacenter.video.leanback.PortableViewingState;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.people.PeopleBackup;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.json.JSONException;
import org.json.JSONObject;

/** Real source-to-archive export. No legacy DB snapshot writer or content/account payload is reachable. */
public final class LogicalBackupExporter
{
    private static final Set<BackupCategory> INVENTORY = EnumSet.of(
        BackupCategory.HOME, BackupCategory.WATCH_NEXT, BackupCategory.CONTINUE_CHOICES, BackupCategory.PREFERRED,
        BackupCategory.REVIEW, BackupCategory.PINNED, BackupCategory.HIDDEN, BackupCategory.PLAYLISTS,
        BackupCategory.TITLE_PLAYBACK, BackupCategory.MATCHES, BackupCategory.HISTORY, BackupCategory.POSITIONS);

    /**
     * P62/R3 (owner, 4 Dec 2026): Back up now failed with "Configuration changed during backup" because the streaming
     * sweep, scans and diagnostics write their caches and status values into settings all the time. Those are not
     * settings and never go in a backup, so the consistency check leaves them out; a real change mid-backup is retried
     * by itself, up to three tries in all, before the backup says it failed.
     */
    static final int TRIES = 3;

    /** True for a value that is a cache or a status, never a setting (and never in a backup's settings). Pure. */
    static boolean volatileKey(String key)
    {
        if (key == null || PortableSettingsRegistry.rule(key) != null)
            return false;
        return key.startsWith("streaming_") || key.startsWith("diagnostics") || key.startsWith("supernova_diag")
            || key.contains("scan") || key.startsWith("backup_") || key.startsWith("supernova_backup_last")
            || key.startsWith("auto_backup_") || key.startsWith("last_") || key.startsWith("provider_until")
            || key.startsWith("preview_search_") || key.startsWith("self_repair") || key.endsWith("_at")
            || key.contains("cache") || key.startsWith("metadata_");
    }

    /** The settings without their caches and status values: what a backup must see unchanged. Pure. */
    static Map<String, Object> steady(Map<String, ?> all)
    {
        Map<String, Object> kept = new java.util.TreeMap<>();
        for (Map.Entry<String, ?> entry : all.entrySet())
            if (!volatileKey(entry.getKey()))
                kept.put(entry.getKey(), entry.getValue());
        return kept;
    }

    /** Unsupported selected categories fail before reading source or allocating a backup file; none is silently omitted. */
    public static Map<BackupCategory, JSONObject> collect(Context context, Set<BackupCategory> selected,
                                                          BooleanSupplier cancel) throws IOException
    {
        IOException last = null;
        for (int attempt = 1; attempt <= TRIES; attempt++)
        {
            try
            {
                return collectOnce(context, selected, cancel);
            }
            catch (IOException changed)
            {
                if (!retryable(changed))
                    throw changed;
                last = changed;
                com.archos.mediacenter.video.diagnostics.Diagnostics.event("backup_retry", "attempt", attempt, "of",
                                                                          TRIES);
            }
        }
        throw last;
    }

    /** Only "changed during backup" is tried again; a real fault fails at once. Pure. */
    static boolean retryable(IOException failure)
    {
        String message = failure.getMessage();
        return message != null && message.contains("changed during backup");
    }

    private static Map<BackupCategory, JSONObject> collectOnce(Context context, Set<BackupCategory> selected,
                                                               BooleanSupplier cancel) throws IOException
    {
        if (!Thread.holdsLock(ViewingHistory.LOCK))
            ViewingHistory.awaitWrites();
        synchronized (ViewingHistory.LOCK)
        {
            synchronized (PreferenceRestoreTransaction.LOCK)
            {
                return collectStable(context, selected, cancel);
            }
        }
    }

    private static Map<BackupCategory, JSONObject> collectStable(Context context, Set<BackupCategory> selected,
                                                                 BooleanSupplier cancel) throws IOException
    {
        LogicalBackupCatalog.cancelled(cancel);
        if (selected == null || selected.isEmpty())
            throw new IOException("Choose at least one backup category");
        EnumSet<BackupCategory> categories = EnumSet.copyOf(selected);
        if (!LogicalBackupArchive.registered().containsAll(categories))
            throw new IOException("Selected backup category is not implemented yet; no backup was created");
        // R169 (15 Dec report: 9.4 s of 11 s went on gathering): each stage of the gathering is timed.
        com.archos.mediacenter.video.diagnostics.DiagnosticJobs.Job job =
            com.archos.mediacenter.video.diagnostics.DiagnosticJobs.begin("Backup gathering");
        try
        {
            LogicalBackupCatalog catalog =
                Collections.disjoint(categories, INVENTORY)
                    ? null
                    : LogicalBackupCatalog.capture(context, cancel, categories.contains(BackupCategory.PLAYLISTS),
                                                   categories.contains(BackupCategory.TITLE_PLAYBACK),
                                                   categories.contains(BackupCategory.MATCHES));
            // Allocate the private opaque origin before the consistency snapshot; this is never an archive setting.
            job.step("library catalogue");
            if (catalog != null || categories.contains(BackupCategory.BOOKMARKS))
                new PortableTitleReferences(context, catalog == null ? null : catalog.snapshot);
            job.step("title references");
            var preferences = PreferenceManager.getDefaultSharedPreferences(context);
            Map<String, Object> before = steady(preferences.getAll());
            var health = context.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0);
            Map<String, Object> healthBefore = steady(health.getAll());
            PortablePhysicalReferences physical =
                catalog == null ? null : new PortablePhysicalReferences(context, catalog.physical);
            job.step("file references");
            MediaMatchInventory matchInventory =
                categories.contains(BackupCategory.MATCHES) ? MediaMatchInventory.capture(context) : null;
            job.step("match inventory");
            if (matchInventory != null)
            {
                matchInventory.validatePhysical(physical);
                Map<Long, PortableMediaMatches.Match> owned = new LinkedHashMap<>();
                for (var owner : matchInventory.owners.values())
                    if (owner.match != null)
                        owned.put(owner.videoId, owner.match);
                if (owned.size() != catalog.matches.size())
                    throw new IOException("Identification changed during backup; retry");
                for (var entry : owned.entrySet())
                {
                    var captured = catalog.matches.get(entry.getKey());
                    if (captured == null || !captured.identity.equals(entry.getValue().identity) ||
                        !Objects.equals(captured.episodeProvider, entry.getValue().episodeProvider))
                        throw new IOException("Identification changed during backup; retry");
                }
            }
            job.step("match check");
            Map<String, ViewingHistory.Record> viewing = Collections.emptyMap();
            if (categories.contains(BackupCategory.HISTORY) || categories.contains(BackupCategory.POSITIONS))
            {
                viewing = LegacyViewingSnapshot.merge(
                    context, PortableViewingState.validateRecoverySnapshot(ViewingHistory.captureRecovery(context)),
                    catalog.snapshot);
            }
            JSONObject bookmarks =
                categories.contains(BackupCategory.BOOKMARKS) ? BookmarkStoreRecovery.capture(context) : null;
            JSONObject sources =
                categories.contains(BackupCategory.SOURCES) ? IndexedSourceStoreRecovery.capture(context) : null;
            job.step("viewing, bookmarks and sources");
            Set<String> locations = new TreeSet<>();
            if (categories.contains(BackupCategory.LOCATIONS))
            {
                if (sources != null)
                {
                    locations.addAll(PortableLibrarySources.locations(context));
                    locations.addAll(PortableIndexedSources.locations(sources));
                }
                if (bookmarks != null)
                    locations.addAll(PortableBookmarks.locations(bookmarks));
            }
            Map<BackupCategory, JSONObject> payloads = new EnumMap<>(BackupCategory.class);
            for (BackupCategory category : categories)
            {
                LogicalBackupCatalog.cancelled(cancel);
                BackupDiagnostics.payload("collect", category, null);
                JSONObject payload;
                if (category.settings() != null)
                    payload = PortableSettingsRegistry.export(preferences, category.settings());
                else
                    switch (category)
                    {
                    case HOME:
                        payload = HomeIntentCodec.export(context, catalog.snapshot);
                        break;
                    case CUSTOM_PAGES:
                        payload = PortableCustomPage.export(context);
                        break;
                    case WATCH_NEXT:
                    case CONTINUE_CHOICES:
                        payload = PortableViewingChoices.export(context, catalog.snapshot,
                                                                PortableViewingChoices.Kind.valueOf(category.name()));
                        break;
                    case PREFERRED:
                        payload = PortablePreferredVersions.export(context, physical);
                        break;
                    case REVIEW:
                        payload = PortableReviewNotes.export(context, physical);
                        break;
                    case PINNED:
                        payload = PortablePinnedTitles.export(context, catalog.pins);
                        break;
                    case HIDDEN:
                        payload = PortableHiddenItems.export(context, catalog.hidden, physical, catalog.personal);
                        break;
                    case HISTORY:
                    case POSITIONS:
                        payload =
                            PortableViewingState.export(viewing, PortableViewingState.Kind.valueOf(category.name()));
                        break;
                    case SOURCES:
                        payload = PortableLibrarySources.export(context, sources);
                        break;
                    case BOOKMARKS:
                        payload = PortableBookmarks.export(context, bookmarks);
                        break;
                    case PLAYLISTS:
                        payload = PortableSavedPlaylists.export(context, catalog.playlists);
                        break;
                    case MATCHES:
                        payload = MediaMatchIntents.export(context, catalog.matches, matchInventory, physical);
                        break;
                    case TITLE_PLAYBACK:
                        payload = TitlePlaybackOverrides.export(context, catalog.titlePlayback, physical);
                        break;
                    case LOCATIONS:
                        payload = PortableLocations.export(locations);
                        break;
                    case PEOPLE:
                        payload = PeopleBackup.export(context, categories);
                        break;
                    default:
                        throw new IOException("Selected category has no source exporter");
                    }
                BackupDiagnostics.payload("collect", category, payload);
                payloads.put(category, payload);
                job.step(category.name().toLowerCase(java.util.Locale.ROOT));
            }
            if (!before.equals(steady(preferences.getAll())) || !healthBefore.equals(steady(health.getAll())))
                throw new IOException("Configuration changed during backup; retry to capture a consistent selection");
            if (bookmarks != null && !bookmarks.toString().equals(BookmarkStoreRecovery.capture(context).toString()))
                throw new IOException("Bookmarks changed during backup; retry to capture a consistent selection");
            if (sources != null && !sources.toString().equals(IndexedSourceStoreRecovery.capture(context).toString()))
                throw new IOException("Indexed sources changed during backup; retry to capture a consistent selection");
            if (matchInventory != null &&
                !matchInventory.signature.equals(MediaMatchInventory.capture(context).signature))
                throw new IOException("Identification changed during backup; retry");
            job.step("unchanged check");
            LogicalBackupCatalog.cancelled(cancel);
            return Collections.unmodifiableMap(payloads);
        }
        catch (JSONException | RuntimeException invalid)
        {
            throw new IOException("Selected configuration failed logical backup validation; no backup was created",
                                  invalid);
        }
        finally
        {
            job.end();
        }
    }

    public static File preparePrivate(Context context, Set<BackupCategory> selected, BooleanSupplier cancel)
        throws IOException
    {
        return BackupDiagnostics.run("export", "collect", () -> preparePrivateInternal(context, selected, cancel));
    }

    private static File preparePrivateInternal(Context context, Set<BackupCategory> selected, BooleanSupplier cancel)
        throws IOException
    {
        Map<BackupCategory, JSONObject> payloads = collect(context, selected, cancel);
        File folder = new File(context.getCacheDir(), "supernova-logical-backups");
        if (!folder.isDirectory() && !folder.mkdirs())
            throw new IOException("Cannot prepare private logical backup folder");
        File archive = new File(folder, "Supernova-" + UUID.randomUUID() + ".zip");
        boolean complete = false;
        try
        {
            LogicalBackupArchive.writeCategories(archive, payloads, cancel);
            LogicalBackupCatalog.cancelled(cancel);
            complete = true;
            return archive;
        }
        finally
        {
            if (!complete && archive.exists() && !archive.delete())
                archive.deleteOnExit();
        }
    }

    private LogicalBackupExporter()
    {
    }
}
