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

import com.squareup.picasso.MemoryPolicy;
import com.squareup.picasso.Picasso;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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

    /** Where the launcher finds the faded picture of {@code source}; it is made now if it isn't there. Worker only. */
    static Uri of(Context context, Uri source)
    {
        File picture = new File(folder(context), name(source) + ".jpg");
        if (!picture.isFile())
        {
            try
            {
                write(draw(source == null ? null : read(source)), picture);
            }
            catch (IOException | RuntimeException unavailable)
            {
                // No network just now: the plain card meanwhile, and the picture at the next update.
                return source == null ? null : of(context, null);
            }
        }
        return new Uri.Builder().scheme("content").authority(authority(context)).appendPath(picture.getName()).build();
    }

    private static String authority(Context context)
    {
        return context.getPackageName() + ".homescreen";
    }

    private static Bitmap read(Uri source) throws IOException
    {
        return Picasso.get().load(source).resize(WIDTH, HEIGHT).centerCrop()
            .memoryPolicy(MemoryPolicy.NO_CACHE, MemoryPolicy.NO_STORE).get();
    }

    /** The backdrop with the fade over its lower part, or a plain dark card for a title without a picture. */
    static Bitmap draw(Bitmap backdrop)
    {
        Bitmap picture = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(picture);
        canvas.drawColor(PLAIN);
        if (backdrop != null)
        {
            canvas.drawBitmap(backdrop, 0, 0, null);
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

    private static String name(Uri source)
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
