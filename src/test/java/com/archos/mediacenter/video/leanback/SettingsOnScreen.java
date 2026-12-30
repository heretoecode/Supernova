package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.widget.FrameLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.settings.VideoSettingsFragment;
import com.squareup.picasso.Picasso;
import java.util.Locale;
import org.junit.After;
import org.junit.Before;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.util.ReflectionHelpers;
import org.slf4j.LoggerFactory;

/** #321: Settings as it opens under the top bar, for the tests that look at it on the screen. */
abstract class SettingsOnScreen
{
    @Before
    public void setup()
    {
        Application app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PreviewAsyncFixtures.offlineTransport();
        ReflectionHelpers.setStaticField(ViewModelProvider.AndroidViewModelFactory.class, "_instance", null);
        ReflectionHelpers.setStaticField(CustomApplication.class, "systemLocale", Locale.getDefault());
        ReflectionHelpers.setStaticField(CustomApplication.class, "mContext", app);
        ReflectionHelpers.setStaticField(CustomApplication.class, "log",
                                         LoggerFactory.getLogger(CustomApplication.class));
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException absent)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    static TopNavigation open(ActivityController<TopNavigationTest.Host> host) throws Exception
    {
        FrameLayout full = new FrameLayout(host.get());
        full.setId(com.archos.mediacenter.video.R.id.settingsFragment);
        TopNavigation nav = new TopNavigation(host.get(), full, index -> {
        }, () -> false);
        nav.selectTab(4);
        host.get().setContentView(nav);
        host.get()
            .getSupportFragmentManager()
            .beginTransaction()
            .replace(com.archos.mediacenter.video.R.id.settingsFragment, new VideoSettingsFragment.PrefsFragment())
            .commitNow();
        Review0158Fixture.settle(nav);
        return nav;
    }
}
