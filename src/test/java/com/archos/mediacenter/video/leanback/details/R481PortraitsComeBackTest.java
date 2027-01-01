package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.app.Application;
import android.widget.FrameLayout;
import android.widget.ImageView;
import com.archos.mediacenter.video.R;
import com.squareup.picasso.Picasso;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** #410 (R481): a page that got its pictures of people back crashed: "Fit cannot be used with resize". */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class R481PortraitsComeBackTest
{
    @Before
    public void pictures()
    {
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException notYet)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @Test
    public void aPortraitThatHadItsSizeIsLoadedAgainAndAgain()
    {
        Activity page = Robolectric.buildActivity(Activity.class).setup().get();
        ImageView portrait = new ImageView(page);
        page.setContentView(portrait, new FrameLayout.LayoutParams(185, 278));
        portrait.layout(0, 0, 185, 278);
        ReflectionHelpers.callStaticMethod(PreviewPeople.class, "image",
                                           ClassParameter.from(ImageView.class, portrait),
                                           ClassParameter.from(String.class, "/made-up.jpg"),
                                           ClassParameter.from(long.class, 7L));
        for (int time = 0; time < 3; time++)
        {
            Runnable again = (Runnable) portrait.getTag(R.id.picture_again);
            assertNotNull("it knows how to come back", again);
            portrait.setImageDrawable(null);
            again.run();
        }
    }
}
