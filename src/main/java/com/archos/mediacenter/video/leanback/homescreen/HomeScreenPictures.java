package com.archos.mediacenter.video.leanback.homescreen;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import com.archos.mediacenter.video.leanback.presenter.ArtworkRecovery;
import com.squareup.picasso.MemoryPolicy;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.RequestCreator;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Set;

/**
 * The pictures of the titles on the Shield's home screen. Android's launcher writes the words over them itself, so the
 * dark fade that keeps white words readable is part of the picture (owner, 22 Dec), as Home's own cards have it. The
 * launcher is another app: it reads them here, each by its exact name; they can't be listed, and nothing else can be
 * read or changed.
 */
public final class HomeScreenPictures extends ContentProvider
{
    static final int WIDTH = 960;
    static final int HEIGHT = 540;
    /** Goes up when the picture is drawn differently, so every one is made again. */
    private static final String DRAWING = "1";
    private static final String NAME = "[0-9a-f]{40}\\.jpg";
    private static final int PLAIN = 0xFF16181C;
    private static final int[] FADE = {0x00000000, 0xB3000000, 0xE6000000};
    private static final float[] FADE_AT = {0f, .55f, 1f};
    /** The fade begins this far down, which leaves the words room under the title. */
    private static final float FADE_FROM = .42f;

    private static File folder(Context context)
    {
        return new File(context.getNoBackupFilesDir(), "home-screen");
    }

    /** Makes the pictures of one update, and knows which are used in it. Worker only. */
    static final class Maker
    {
        /** This many in a row that can't be had: the network is gone or very slow, and the rest can wait. */
        private static final int PATIENCE = 3;

        private final Context context;
        private final Set<String> used = new HashSet<>();
        private int missed;

        Maker(Context context)
        {
            this.context = context;
        }

        /**
         * Where the launcher finds a title's faded picture; it is made now if it isn't there. Without a backdrop it
         * is the poster, whole, as on Home's own cards, and without either a plain card. One that can't be had just
         * now is asked for again at the next update. Null only when there is no room to keep a picture.
         */
        Uri of(Uri backdrop, Uri poster)
        {
            File picture = made(ArtworkRecovery.resolve(backdrop), false);
            if (picture == null)
            {
                picture = made(ArtworkRecovery.resolve(poster), true);
            }
            if (picture == null)
            {
                picture = plain();
            }
            if (picture == null)
            {
                return null;
            }
            used.add(picture.getName());
            return new Uri.Builder().scheme("content").authority(authority(context)).appendPath(picture.getName())
                .build();
        }

        /** Pictures of titles that are left as they are. */
        void keep(Set<String> names)
        {
            used.addAll(names);
        }

        /** Pictures of titles that are no longer on the home screen go. */
        void clearUnused()
        {
            keepOnly(context, used);
        }

        private File made(Uri source, boolean whole)
        {
            if (source == null)
            {
                return null;
            }
            File picture = new File(folder(context), name((whole ? "whole|" : "") + source) + ".jpg");
            if (picture.isFile())
            {
                return picture;
            }
            boolean here = ArtworkRecovery.isLocalFile(source);
            if (ArtworkRecovery.missingLocal(source) || !here && missed >= PATIENCE)
            {
                return null;
            }
            try
            {
                write(draw(read(source, whole)), picture);
                missed = 0;
                return picture;
            }
            catch (IOException | RuntimeException unavailable)
            {
                missed += here ? 0 : 1;
                return null;
            }
        }

        private File plain()
        {
            File picture = new File(folder(context), name("plain") + ".jpg");
            try
            {
                if (!picture.isFile())
                {
                    write(draw(null), picture);
                }
                return picture;
            }
            catch (IOException full)
            {
                return null;
            }
        }
    }

    private static String authority(Context context)
    {
        return context.getPackageName() + ".homescreen";
    }

    private static Bitmap read(Uri source, boolean whole) throws IOException
    {
        RequestCreator request = Picasso.get().load(source).resize(WIDTH, HEIGHT);
        return (whole ? request.centerInside() : request.centerCrop())
            .memoryPolicy(MemoryPolicy.NO_CACHE, MemoryPolicy.NO_STORE).get();
    }

    /** The artwork with the fade over its lower part, or a plain dark card for a title without any. */
    static Bitmap draw(Bitmap artwork)
    {
        Bitmap picture = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(picture);
        canvas.drawColor(PLAIN);
        if (artwork != null)
        {
            canvas.drawBitmap(artwork, (WIDTH - artwork.getWidth()) / 2f, (HEIGHT - artwork.getHeight()) / 2f, null);
        }
        Paint fade = new Paint();
        float from = HEIGHT * FADE_FROM;
        fade.setShader(new LinearGradient(0, from, 0, HEIGHT, FADE, FADE_AT, Shader.TileMode.CLAMP));
        canvas.drawRect(0, from, WIDTH, HEIGHT, fade);
        return picture;
    }

    private static void write(Bitmap picture, File file) throws IOException
    {
        File folder = file.getParentFile();
        if (folder != null && !folder.isDirectory() && !folder.mkdirs())
        {
            throw new IOException("No folder for the pictures");
        }
        File part = new File(folder, file.getName() + ".part");
        try (OutputStream out = new FileOutputStream(part))
        {
            if (!picture.compress(Bitmap.CompressFormat.JPEG, 88, out))
            {
                throw new IOException("The picture could not be written");
            }
        }
        if (!part.renameTo(file))
        {
            throw new IOException("The picture could not be kept");
        }
    }

    /** Pictures of titles that are no longer on the home screen go. */
    static void keepOnly(Context context, Set<String> used)
    {
        File[] files = folder(context).listFiles();
        if (files == null)
        {
            return;
        }
        for (File file : files)
        {
            if (!used.contains(file.getName()))
            {
                file.delete();
            }
        }
    }

    private static String name(String source)
    {
        try
        {
            byte[] sum = MessageDigest.getInstance("SHA-1")
                .digest((DRAWING + "|" + source).getBytes(StandardCharsets.UTF_8));
            StringBuilder name = new StringBuilder();
            for (byte one : sum)
            {
                name.append(Character.forDigit(one >> 4 & 15, 16)).append(Character.forDigit(one & 15, 16));
            }
            return name.toString();
        }
        catch (NoSuchAlgorithmException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    @Override
    public boolean onCreate()
    {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException
    {
        String name = uri.getLastPathSegment();
        if (!"r".equals(mode) || name == null || !name.matches(NAME) || uri.getPathSegments().size() != 1
            || getContext() == null)
        {
            throw new FileNotFoundException("Not a home screen picture");
        }
        return ParcelFileDescriptor.open(new File(folder(getContext()), name), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri)
    {
        return "image/jpeg";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order)
    {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values)
    {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] args)
    {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] args)
    {
        return 0;
    }
}
