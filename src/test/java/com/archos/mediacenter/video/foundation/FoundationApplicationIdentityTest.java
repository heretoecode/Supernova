package com.archos.mediacenter.video.foundation;

import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.BuildConfig;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import org.slf4j.LoggerFactory;

/** Checks Foundation application identity and preferences without legacy version migrations or resets. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class FoundationApplicationIdentityTest {
    @Test
    public void literalVersionPopulatesRuntimeIdentityWithoutNovaParsing() throws Exception {
        Assume.assumeTrue(BuildConfig.FOUNDATION);
        Context context = RuntimeEnvironment.getApplication();
        PackageInfo info = new PackageInfo();
        info.packageName = context.getPackageName();
        info.versionName = BuildConfig.VERSION_NAME;
        info.versionCode = BuildConfig.VERSION_CODE;
        Shadows.shadowOf(context.getPackageManager()).installPackage(info);
        Field logger = CustomApplication.class.getDeclaredField("log");
        logger.setAccessible(true);
        logger.set(null, LoggerFactory.getLogger(CustomApplication.class));
        Field state = CustomApplication.class.getDeclaredField("novaVersionStateInitialized");
        state.setAccessible(true);
        state.setBoolean(null, false);
        Method update = CustomApplication.class.getDeclaredMethod("updateVersionState", Context.class);
        update.setAccessible(true);
        update.invoke(null, context);
        assertEquals("Supernova " + BuildConfig.VERSION_NAME, CustomApplication.getNovaLongVersion());
        assertEquals("v" + BuildConfig.VERSION_NAME, CustomApplication.getNovaShortVersion());
        assertEquals(BuildConfig.VERSION_CODE, CustomApplication.getNovaVersionCode());
        // The version array follows the version name (0.158.10: 158, then the point release 10), not the code,
        // whose minor x 10 + point rule only reads back for point releases 0-9.
        String[] parts = BuildConfig.VERSION_NAME.split("\\.");
        assertEquals(Integer.parseInt(parts[1]), CustomApplication.getNovaVersionArray()[1]);
        assertEquals(parts.length > 2 ? Integer.parseInt(parts[2]) : 0, CustomApplication.getNovaVersionArray()[2]);
    }
    @Test
    public void foundationCounterDoesNotRunLegacyPreferenceResetMigrations() throws Exception {
        Assume.assumeTrue(BuildConfig.FOUNDATION);
        Context manifestContext = RuntimeEnvironment.getApplication();
        for (String service : new String[] {
                 "com.archos.mediacenter.video.player.PlayerService", "com.archos.mediaprovider.MediaRetrieverService"})
            assertFalse("Internal service must reject external application callers: " + service,
                manifestContext.getPackageManager()
                    .getServiceInfo(new ComponentName(manifestContext, service), 0)
                    .exported);
        Context context = RuntimeEnvironment.getApplication();
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        preferences.edit()
            .putBoolean("force_audio_passthrough", true)
            .putBoolean("enable_dynamic_audio_delay", false)
            .putBoolean("playback_speed", false)
            .putBoolean(VideoPreferencesCommon.KEY_SMBJ, true)
            .commit();
        Map<String, ?> before = preferences.getAll();
        Method migrate = CustomApplication.class.getDeclaredMethod("upgradeActions", Context.class);
        migrate.setAccessible(true);
        migrate.invoke(new CustomApplication(), context);
        assertEquals(before, preferences.getAll());
    }
}
