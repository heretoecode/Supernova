package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.SecureRandom;
import java.security.Security;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.Test;

/** The start-up freeze of 3 and 22 December 2026: two threads each starting one of BouncyCastle's generators. */
public class RandomStartTest
{
    private static final String PROVIDER = "org.bouncycastle.jce.provider.BouncyCastleProvider";
    private static final String FIRST = "DEFAULT";
    private static final String SECOND = "NONCEANDIV";

    /**
     * BouncyCastle is loaded afresh each time, as in a newly started app, and each generator is made to ask for the
     * other while it starts. Unprepared that is the freeze itself; prepared, both threads finish.
     */
    @Test
    public void preparedGeneratorsNeverWaitOnEachOther() throws Exception
    {
        assertFalse("the freeze this guards against", bothFinish(false, 1_000));
        assertTrue("prepared first, nothing waits", bothFinish(true, 20_000));
    }

    private static boolean bothFinish(boolean prepared, long waitMs) throws Exception
    {
        ClassLoader fresh = new URLClassLoader(classPath(), ClassLoader.getSystemClassLoader().getParent());
        Provider bouncyCastle = (Provider) fresh.loadClass(PROVIDER).getConstructor().newInstance();
        if (prepared)
            fresh.loadClass(RandomStart.class.getName()).getMethod("prepare").invoke(null);
        CountDownLatch bothStarting = new CountDownLatch(2);
        Security.insertProviderAt(new EachAsksForTheOther(bouncyCastle, bothStarting), 1);
        try
        {
            Thread one = generator(FIRST, bouncyCastle);
            Thread other = generator(SECOND, bouncyCastle);
            one.join(waitMs);
            other.join(waitMs);
            return !one.isAlive() && !other.isAlive();
        }
        finally
        {
            Security.removeProvider(EachAsksForTheOther.NAME);
        }
    }

    private static Thread generator(String name, Provider provider)
    {
        Thread thread = new Thread(() -> {
            try
            {
                SecureRandom.getInstance(name, provider).nextInt();
            }
            catch (Exception failed)
            {
                throw new IllegalStateException(failed);
            }
        }, name);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    /** Hands a starting generator the other one, once both have begun; every other thread gets Java's own. */
    private static final class EachAsksForTheOther extends Provider
    {
        static final String NAME = "EachAsksForTheOther";

        EachAsksForTheOther(Provider bouncyCastle, CountDownLatch bothStarting)
        {
            super(NAME, 1.0, "test");
            putService(new Service(this, "SecureRandom", "Other", "unused", List.of(), null)
            {
                @Override
                public Object newInstance(Object parameter) throws NoSuchAlgorithmException
                {
                    String asking = Thread.currentThread().getName();
                    if (!FIRST.equals(asking) && !SECOND.equals(asking))
                        return Security.getProvider("SUN").getService("SecureRandom", "SHA1PRNG").newInstance(null);
                    bothStarting.countDown();
                    try
                    {
                        bothStarting.await(200, TimeUnit.MILLISECONDS);
                    }
                    catch (InterruptedException stopped)
                    {
                        Thread.currentThread().interrupt();
                    }
                    String other = FIRST.equals(asking) ? SECOND : FIRST;
                    return bouncyCastle.getService("SecureRandom", other).newInstance(null);
                }
            });
        }
    }

    private static URL[] classPath() throws Exception
    {
        return new URL[] {RandomStart.class.getProtectionDomain().getCodeSource().getLocation(),
                          Class.forName(PROVIDER).getProtectionDomain().getCodeSource().getLocation()};
    }

    /** The app gets them ready before the network's set-up makes BouncyCastle the first provider. */
    @Test
    public void theAppPreparesThemBeforeTheNetwork() throws Exception
    {
        String app = new String(Files.readAllBytes(
            Path.of("src/main/java/com/archos/mediacenter/video/CustomApplication.java")), "UTF-8");
        int start = app.indexOf("NetworkInitialization.start(mContext);");
        assertEquals("one start only", start, app.lastIndexOf("NetworkInitialization.start("));
        assertTrue(app.substring(0, start).trim().endsWith("prepareRandom();"));
        assertTrue(app.contains("if (RandomStart.first())"));
    }
}
