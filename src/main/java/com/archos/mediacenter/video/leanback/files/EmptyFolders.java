package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.net.Uri;
import com.archos.filecorelibrary.FileEditorFactory;
import com.archos.filecorelibrary.FileUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Which folder may go once its last file has been deleted (LIBRARY.md › Clean Up): one inside a folder of the library,
 * never that folder itself nor one that holds it, or the library would look in vain for the place it was given.
 */
public final class EmptyFolders
{
    private final List<String> places = new ArrayList<>();

    /** Reads the library's folders. */
    public EmptyFolders(Context context)
    {
        this(LibraryChanges.inLibrary(context));
    }

    EmptyFolders(Collection<Uri> library)
    {
        for (Uri place : library)
        {
            places.add(key(place));
        }
    }

    private static String key(Uri folder)
    {
        boolean plain = folder.getScheme() == null && folder.getPath() != null;
        return ConnectionIdentity.key(plain ? Uri.fromFile(new File(folder.getPath())) : folder);
    }

    public boolean mayGo(Uri folder)
    {
        String key = key(folder);
        // Whether "Films" and "films" are one folder is the server's affair: here they count as one
        String anyCase = key.toLowerCase(Locale.ROOT);
        boolean inside = false;
        for (String place : places)
        {
            if ((place.toLowerCase(Locale.ROOT) + "/").startsWith(anyCase + "/"))
            {
                return false;
            }
            inside |= key.startsWith(place + "/");
        }
        return inside;
    }

    /** Whether the folder of this file could go with it: it may, and its connection can take an empty one away. */
    public boolean mayGoWith(Uri file)
    {
        Uri folder = FileUtils.getParentUrl(file);
        if (folder == null || !mayGo(folder))
        {
            return false;
        }
        try
        {
            return FileEditorFactory.getFileEditorForUrl(file, null).deletesEmptyFolders();
        }
        catch (RuntimeException unknown)
        {
            return false;
        }
    }
}
