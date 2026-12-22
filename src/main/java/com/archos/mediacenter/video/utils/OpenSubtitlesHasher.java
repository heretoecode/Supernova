// Copyright 2017 Archos SA
// Copyright 2020 Courville Software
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

package com.archos.mediacenter.video.utils;

import android.net.Uri;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileEditorFactory;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.LongBuffer;
import java.util.Locale;

/**
 * See https://trac.opensubtitles.org/projects/opensubtitles/wiki/HashSourceCodes
 * Hash code is based on Media Player Classic. In natural language it calculates: size + 64bit
 * checksum of the first and last 64k (even if they overlap because the file is smaller than
 * 128k).
 */
public final class OpenSubtitlesHasher
{
    /** Size of the chunks that will be hashed in bytes (64 KB) */
    private static final int HASH_CHUNK_SIZE = 64 * 1024;

    private OpenSubtitlesHasher()
    {
    }

    public static String computeHash(Uri uri, long length) throws Exception
    {
        return computeHash(FileEditorFactory.getFileEditorForUrl(uri, null), length);
    }

    /** Both reads are closed whatever happens: a share that drops half-way must not keep its connection. */
    static String computeHash(FileEditor file, long length) throws Exception
    {
        int chunk = (int)Math.min(HASH_CHUNK_SIZE, length);
        byte[] head = new byte[chunk];
        byte[] tail = new byte[chunk];
        try (DataInputStream in = new DataInputStream(file.getInputStream()))
        {
            in.readFully(head);
        }
        try (DataInputStream in = new DataInputStream(file.getInputStream(length - chunk)))
        {
            in.readFully(tail);
        }
        return String.format(Locale.ROOT, "%016x", length + sum(head) + sum(tail));
    }

    private static long sum(byte[] chunk)
    {
        LongBuffer numbers = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN).asLongBuffer();
        long hash = 0;
        while (numbers.hasRemaining())
            hash += numbers.get();
        return hash;
    }
}
