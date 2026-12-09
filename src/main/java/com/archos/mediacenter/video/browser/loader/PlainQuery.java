// Copyright 2026 Supernova contributors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.browser.loader;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediaprovider.video.VideoStore;

/**
 * R19 (0.158.22): the rows a NOVA screen loader would read, as a plain database query. A CursorLoader needs a
 * main-thread handler, so code on a worker thread reads through this instead of building a loader there.
 * {@link #read} never throws: a failure is an empty answer (null), never the end of the app.
 */
public final class PlainQuery {

    public final Uri uri;
    public final String[] projection;
    public final String selection;
    public final String[] selectionArgs;
    public final String sortOrder;

    public PlainQuery(String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        this(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, projection, selection, selectionArgs, sortOrder);
    }

    public PlainQuery(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        this.uri = uri;
        this.projection = projection;
        this.selection = selection;
        this.selectionArgs = selectionArgs;
        this.sortOrder = sortOrder;
    }

    /** The query's rows, or null when the database can't answer. The caller closes the cursor. */
    public Cursor read(Context context) {
        if (context == null)
            return null;
        try {
            ContentResolver resolver = context.getContentResolver();
            return resolver.query(uri, projection, selection, selectionArgs, sortOrder);
        } catch (RuntimeException failed) {
            Diagnostics.error("plain_read_failed", failed);
            return null;
        }
    }
}
