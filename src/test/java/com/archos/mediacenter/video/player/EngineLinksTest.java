package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * 0.160.3: what the playback engine's own C code asks for by name as it loads and plays. No Java code uses some of
 * these, so a tidy-up takes them for leftovers; without any one of them the engine doesn't load and no film plays.
 * The names are in library/avos (jni/libavosjni, Source/android_codecs.c, Source/jni_sub_engine.c) and
 * library/filecore (jni/utils). A new name there needs its line here.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class EngineLinksTest
{
    private static final String MEDIA = "com.archos.medialib.";
    private static final String CODECS = "com.archos.mediacenter.video.utils.CodecDiscovery";

    @Test
    public void whatTheEngineAsksForAsItLoadsIsThere() throws ReflectiveOperationException
    {
        shared(MEDIA + "AvosMediaPlayer", "postEventFromNative", void.class, Object.class, int.class, int.class,
               int.class, Object.class);
        shared(MEDIA + "AvosBitmapHelper", "createRGBBitmap", android.graphics.Bitmap.class, int[].class, int.class,
               int.class, int.class, int.class, int.class, int.class);
        handle("AvosMediaPlayer", "mMediaPlayerHandle");
        handle("AvosMediaPlayer", "mNativeWindowHandle");
        handle("AvosMediaMetadataRetriever", "mMediaMetadataRetrieverHandle");
    }

    @Test
    public void whatTheEngineAsksTheDeviceIsThere() throws ReflectiveOperationException
    {
        shared(CODECS, "isCodecTypeSupported", boolean.class, String.class, boolean.class);
        shared(CODECS, "getCodecForProfile", String.class, String.class, int.class);
        shared(CODECS, "getDoViMode", int.class);
        shared(CODECS, "getVideoCodecForFormat", String.class, String.class, int.class, int.class, int.class,
               double.class, int.class);
        shared(CODECS, "getPlaybackHdrCapabilities", int.class);
        shared(CODECS, "isProfileAdvertised", boolean.class, String.class, int.class);
    }

    @Test
    public void subtitlesAndFileCopiesAreAnswered() throws ReflectiveOperationException
    {
        assertEquals(void.class, SubtitleEngine.class.getDeclaredMethod("onNativeSubtitleContentChanged")
                                     .getReturnType());
        Method copy = Class.forName("com.archos.filecorelibrary.ArchosFileChannel")
                          .getDeclaredMethod("native_sendfile_64", java.io.FileDescriptor.class,
                                             java.io.FileDescriptor.class, long.class, long.class);
        assertTrue(Modifier.isNative(copy.getModifiers()));
    }

    private static void shared(String owner, String name, Class<?> answer, Class<?>... asked)
        throws ReflectiveOperationException
    {
        Method method = Class.forName(owner, false, EngineLinksTest.class.getClassLoader())
                            .getDeclaredMethod(name, asked);
        assertTrue(owner + "." + name, Modifier.isStatic(method.getModifiers()));
        assertEquals(owner + "." + name, answer, method.getReturnType());
    }

    private static void handle(String owner, String name) throws ReflectiveOperationException
    {
        assertEquals(long.class, Class.forName(MEDIA + owner, false, EngineLinksTest.class.getClassLoader())
                                     .getDeclaredField(name).getType());
    }
}
