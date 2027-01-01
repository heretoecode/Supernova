package com.archos.mediacenter.video.player;

import android.content.Context;
import android.net.Uri;

import com.archos.filecorelibrary.FileEditor;
import com.archos.mediacenter.filecoreextension.upnp2.FileEditorFactoryWithUpnp;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

/** Small pieces of a large file, wherever it is, read from any place in it. Off the main thread. */
class FileWindow
{
    /** Opens the file at a place; closed by the reader. */
    interface Opener
    {
        InputStream from(long place) throws Exception;
    }

    private static final int WINDOW = 64 * 1024;
    private final Opener file;
    private byte[] window = new byte[0];
    private long windowAt;

    FileWindow(Opener file)
    {
        this.file = file;
    }

    static FileWindow of(Context context, Uri uri)
    {
        FileEditor editor = FileEditorFactoryWithUpnp.getFileEditorForUrl(uri, context);
        return new FileWindow(editor::getInputStream);
    }

    /** {@code length} bytes from {@code place}; a file that ends before that is an error. */
    byte[] read(long place, int length) throws IOException
    {
        byte[] piece = new byte[length];
        if (length > WINDOW)
        {
            if (fill(place, piece) < length)
            {
                throw new EOFException();
            }
            return piece;
        }
        if (place < windowAt || place + length > windowAt + window.length)
        {
            byte[] next = new byte[WINDOW];
            int got = fill(place, next);
            if (got < length)
            {
                throw new EOFException();
            }
            window = java.util.Arrays.copyOf(next, got);
            windowAt = place;
        }
        System.arraycopy(window, (int) (place - windowAt), piece, 0, length);
        return piece;
    }

    /** At most {@code length} bytes: fewer at the file's end. */
    byte[] upTo(long place, int length) throws IOException
    {
        try
        {
            return read(place, length);
        }
        catch (EOFException shorter)
        {
            byte[] piece = new byte[length];
            return java.util.Arrays.copyOf(piece, Math.max(0, fill(place, piece)));
        }
    }

    private int fill(long place, byte[] into) throws IOException
    {
        try (InputStream in = file.from(place))
        {
            int got = 0;
            while (got < into.length)
            {
                int read = in.read(into, got, into.length - got);
                if (read < 0)
                {
                    break;
                }
                got += read;
            }
            return got;
        }
        catch (IOException failure)
        {
            throw failure;
        }
        catch (Exception failure)
        {
            throw new IOException("The file can't be read", failure);
        }
    }
}
