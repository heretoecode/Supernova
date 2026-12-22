package com.archos.mediacenter.video.utils;

import java.security.GeneralSecurityException;
import java.security.Provider;
import java.security.SecureRandom;
import java.security.Security;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

/**
 * Gets BouncyCastle's two random generators ready, one after the other, on one thread.
 *
 * <p>Each of them asks for the other while it starts. Once BouncyCastle is the first security provider, two threads
 * wanting random numbers at the same moment can start one each and wait on each other for ever, and every later
 * request for a random number waits behind them. Conformance froze this way on 3 and 22 December 2026; the app itself
 * could freeze at launch. Ready before the provider is made first, nothing is left to wait for.
 */
public final class RandomStart
{
    private static boolean ready;

    private RandomStart()
    {
    }

    /** Safe to call from anywhere; only the first call does any work. */
    public static synchronized void prepare() throws GeneralSecurityException
    {
        if (ready)
            return;
        Provider provider = first() ? Security.getProviders()[0] : new BouncyCastleProvider();
        SecureRandom.getInstance("DEFAULT", provider).nextInt();
        SecureRandom.getInstance("NONCEANDIV", provider).nextInt();
        ready = true;
    }

    /** True when BouncyCastle already answers every request for a random number, as it does in the tests. */
    public static boolean first()
    {
        Provider[] providers = Security.getProviders();
        return providers.length > 0 && providers[0] instanceof BouncyCastleProvider;
    }
}
