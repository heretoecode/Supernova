package com.archos.mediacenter.video.leanback.files;

import android.view.View;
import java.util.List;

/** One piece of a page that holds several of its rows, so that {@link RowPlace} counts them among the others. */
interface ListedRows
{
    /** All the rows, made or not. */
    int total();

    /** One row, or null while it isn't made. */
    View row(int index);

    /** The rows there are, from the top. */
    List<View> rows();

    /** Which row this view is in, or -1. */
    int with(View inside);
}
