package com.archos.mediacenter.video.transfers;

import android.content.Context;
import android.net.Uri;
import android.os.PowerManager;
import android.os.StatFs;
import com.archos.mediacenter.video.browser.DeleteRun;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.leanback.files.LibraryChanges;
import com.archos.mediacenter.video.player.PlayerService;
import com.archos.mediacenter.video.scanning.ScanActivitySignal;

import androidx.preference.PreferenceManager;

import java.io.File;
import java.util.Calendar;
import java.util.Collections;
import java.util.Set;

/** The real world round a copy: the TV, its drives, its library and its connections. */
final class DeviceSurroundings implements Surroundings
{
    private final Context context;

    DeviceSurroundings(Context context)
    {
        this.context = context;
    }

    @Override public boolean scanning()
    {
        return ScanActivitySignal.LIBRARY.running();
    }

    @Override public boolean watching()
    {
        return PlayerService.sPlayerService != null;
    }

    @Override public boolean standby()
    {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return power != null && !power.isInteractive();
    }

    @Override public long now()
    {
        return System.currentTimeMillis();
    }

    @Override public int hour()
    {
        return Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    }

    @Override public Remote remote(String address) throws Exception
    {
        return NetworkFile.find(context, Uri.parse(address));
    }

    /**
     * A folder not made yet counts as its nearest one that is. The bare "/storage" is never it: that is what is left
     * when a drive is pulled out, and it is the device's own memory.
     */
    @Override public Drive drive(File folder)
    {
        File at = folder;
        while (at != null && !at.isDirectory())
        {
            at = at.getParentFile();
        }
        if (at == null || at.getParentFile() == null || at.getPath().equals("/storage"))
        {
            return null;
        }
        try
        {
            StatFs room = new StatFs(at.getPath());
            return new Drive(room.getAvailableBytes(), room.getTotalBytes());
        }
        catch (IllegalArgumentException pulledOut)
        {
            return null;
        }
    }

    @Override public void addToLibrary(File root)
    {
        Uri folder = Uri.fromFile(root);
        Set<String> roots = PreferenceManager.getDefaultSharedPreferences(context)
            .getStringSet(BrowserSelection.ROOTS, Collections.emptySet());
        String key = BrowserSelection.canonical(folder);
        boolean known = false;
        for (String one : roots)
        {
            known |= BrowserSelection.contains(one, key);
        }
        if (!known || LibraryChanges.excluded(context, folder))
        {
            LibraryChanges.apply(context, selection -> selection.include(folder));
        }
    }

    @Override public Listed adopt(Transfer transfer, File copy)
    {
        return CopiedTitle.adopt(context, transfer, copy);
    }

    @Override public boolean sameTitle(Transfer transfer)
    {
        return CopiedTitle.same(context, transfer);
    }

    @Override public void catchUp(Transfer transfer)
    {
        CopiedTitle.catchUp(context, transfer);
    }

    @Override public void forget(File moved)
    {
        DeleteRun.forget(context, Uri.fromFile(moved));
    }

    @Override public boolean removeSource(Transfer transfer, File copy)
    {
        Uri address = Uri.parse(transfer.source);
        // The copy's name has to be on the drive before the network copy may go: a power cut could take it back.
        if (!FileCopier.settled(copy.getParentFile()))
        {
            return false;
        }
        try
        {
            NetworkFile found = NetworkFile.find(context, address);
            if (found != null && !found.remove(transfer, copy))
            {
                event("transfer_source_kept", "error", "changed");
                return false;
            }
        }
        catch (Exception refused)
        {
            event("transfer_source_kept", "error", refused.getClass().getSimpleName());
            return false;
        }
        DeleteRun.forget(context, address);
        return true;
    }

    @Override public void awake(boolean running, long nextTry)
    {
        TransferService.keep(context, running, nextTry);
    }

    @Override public void event(String name, Object... facts)
    {
        Diagnostics.event(name, facts);
    }
}
