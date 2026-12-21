package com.archos.mediacenter.video.data;

import android.content.Context;
import androidx.loader.content.CursorLoader;

/** A library read that is made again when the library changes, for a page that stays open (Details). */
public final class LibraryRowsLoader extends CursorLoader
{
    public LibraryRowsLoader(Context context, LibraryRead read)
    {
        super(context, read.uri, read.projection, read.selection, read.selectionArgs, read.sortOrder);
    }
}
