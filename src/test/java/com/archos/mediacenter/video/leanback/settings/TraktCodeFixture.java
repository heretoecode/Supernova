package com.archos.mediacenter.video.leanback.settings;

import com.archos.mediacenter.utils.trakt.Trakt;

import java.util.concurrent.atomic.AtomicBoolean;

/** Trakt's sign-in, made up: a code at once, and confirmed when the test says so. Trakt is never asked. */
public final class TraktCodeFixture
{
    public static final AtomicBoolean CONFIRMED = new AtomicBoolean();
    private static TraktCode.Service real;

    private TraktCodeFixture()
    {
    }

    public static void answering(String code)
    {
        CONFIRMED.set(false);
        real = TraktCode.service;
        TraktCode.service = new TraktCode.Service()
        {
            @Override
            public Trakt.deviceCode code()
            {
                Trakt.deviceCode made = new Trakt.deviceCode();
                made.device_code = "made-up-device";
                made.user_code = code;
                made.verification_url = "https://trakt.tv/activate";
                made.expires_in = 600;
                made.interval = 1;
                return made;
            }

            @Override
            public Trakt.accessToken confirmed(String device)
            {
                if (!CONFIRMED.get())
                {
                    return null;
                }
                Trakt.accessToken token = new Trakt.accessToken();
                token.access_token = "made-up-token";
                token.refresh_token = "made-up-refresh";
                return token;
            }
        };
    }

    public static void forget()
    {
        if (real != null)
        {
            TraktCode.service = real;
        }
    }
}
