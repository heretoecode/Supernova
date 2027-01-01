package com.archos.mediacenter.video.robot;

import android.app.Application;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.archos.environment.ArchosUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.slf4j.LoggerFactory;

/**
 * Check 73 (the test expansion): the app's readers given damaged and random input, for so many seconds each.
 *
 * <p>A reader may refuse what it gets with the faults it declares, and with JSONException, which every caller of these
 * expects. Anything else, a stack that overflows, or more than two seconds over one input is written down with
 * the input that did it. checks/fuzzing.py names the readers and judges. Not among conformance's tests.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class ReadersFuzz
{
    private static final long SLOW_NS = 2_000_000_000L;
    private static final long ENDLESS_NS = 30_000_000_000L;
    private static final int LONGEST = 20_000;
    private static final String[] ODD = {"", "\0", "\uFFFF", "\uD83D", "\u202E", "\uFEFF", "%", "%s", "\\", "\"", "'",
        "{", "}", "[", "]", "<", ">", "&", "-1", "0", "99999999999999999999", "NaN", "null", "true",
        "00:00:00,000 -->",
        "S01E01", "1x01", "(", ")", "((((((((", "\r\n", "\t", "é", "雪", "🍿", ":", "::", "/", "//", "..", ",", ";", "|"};

    private final Random chance = new Random(Long.parseLong(System.getenv("SUPERNOVA_HEALTH_SEED")));

    @Test public void fuzz() throws Exception
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        // Each reader writes a line for the log on every input; of millions that makes a file no Gradle can hold
        ((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).setLevel(Level.OFF);
        long forEach = Long.parseLong(System.getenv("SUPERNOVA_HEALTH_MS")) * 1_000_000;
        JSONArray readers = new JSONArray(Files.readString(Path.of(System.getenv("SUPERNOVA_HEALTH_IN"))));
        JSONArray told = new JSONArray();
        for (int at = 0; at < readers.length(); at++)
            told.put(one(readers.getJSONObject(at), forEach));
        Files.writeString(Path.of(System.getenv("SUPERNOVA_HEALTH_OUT")), told.toString(1));
    }

    private JSONObject one(JSONObject reader, long forEach) throws Exception
    {
        JSONObject told = new JSONObject().put("reader", reader.getString("name"));
        Method method = method(reader.getString("class"), reader.getString("method"), reader.getJSONArray("takes"));
        if (method == null)
            return told.put("missing", true);
        List<String> seeds = new ArrayList<>();
        JSONArray given = reader.getJSONArray("seeds");
        for (int at = 0; at < given.length(); at++)
            seeds.add(given.getString(at));
        Walk walk = new Walk(method, reader.getJSONArray("more"), seeds, System.nanoTime() + forEach);
        Thread walker = new Thread(walk, "reader");
        walker.setDaemon(true);
        walker.start();
        while (walker.isAlive())
        {
            walker.join(500);
            long began = walk.began;
            if (!walker.isAlive() || began == 0 || System.nanoTime() - began < ENDLESS_NS)
                continue;
            // It never comes back from this one: written down with where it goes round, and left behind
            synchronized (walk.faults)
            {
                add(walk.faults, "endless at " + at(walker.getStackTrace()), "never ends", walk.input);
            }
            break;
        }
        if (walk.broken != null)
            throw new IllegalStateException(walk.broken);
        synchronized (walk.faults)
        {
            return told.put("inputs", walk.inputs)
                .put("refused", walk.refused)
                .put("faults", new JSONArray(new ArrayList<>(walk.faults.values())));
        }
    }

    /** One reader given one input after another, on a thread of its own, as a reader may never come back. */
    private final class Walk implements Runnable
    {
        final Map<String, JSONObject> faults = new TreeMap<>();
        private final Method method;
        private final JSONArray more;
        private final List<String> seeds;
        private final long until;
        volatile long inputs;
        volatile long refused;
        volatile long began;
        volatile String input;
        volatile Throwable broken;

        Walk(Method method, JSONArray more, List<String> seeds, long until)
        {
            this.method = method;
            this.more = more;
            this.seeds = seeds;
            this.until = until;
        }

        @Override public void run()
        {
            try
            {
                while (System.nanoTime() < until || inputs < seeds.size())
                    once();
            }
            catch (Throwable ownFault)
            {
                broken = ownFault;
            }
        }

        private void once() throws JSONException
        {
            input = inputs < seeds.size() ? seeds.get((int) inputs) : damaged(seeds);
            inputs++;
            began = System.nanoTime();
            Throwable failed = tried(method, more, input);
            long took = System.nanoTime() - began;
            began = 0;
            synchronized (faults)
            {
                if (failed != null && allowed(method, failed))
                    refused++;
                else if (failed != null)
                    add(faults, failed.getClass().getSimpleName() + " at " + at(failed.getStackTrace()),
                        failed.toString(), input);
                if (took > SLOW_NS)
                    add(faults, "slow", took / 1_000_000 + " ms", input);
            }
        }
    }

    private static void add(Map<String, JSONObject> faults, String key, String what, String input) throws JSONException
    {
        JSONObject known = faults.get(key);
        // The shortest input that does it is the easiest to read
        if (known != null && known.getString("input").length() <= input.length())
            known.put("times", known.getInt("times") + 1);
        else
            faults.put(key, new JSONObject().put("key", key).put("what", what).put("input", input)
                                .put("times", known == null ? 1 : known.getInt("times") + 1));
    }

    private static boolean allowed(Method method, Throwable failed)
    {
        if (failed instanceof JSONException)
            return true;
        for (Class<?> declared : method.getExceptionTypes())
        {
            if (declared.isInstance(failed))
                return true;
        }
        return false;
    }

    private static String at(StackTraceElement[] steps)
    {
        for (StackTraceElement step : steps)
        {
            if (step.getClassName().startsWith("com.archos") && !step.getClassName().contains(".robot."))
                return step.toString();
        }
        return "";
    }

    private static Method method(String name, String called, JSONArray takes)
    {
        try
        {
            for (Method method : Class.forName(name).getDeclaredMethods())
            {
                if (method.getName().equals(called) && same(method.getParameterTypes(), takes))
                {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        catch (ClassNotFoundException gone)
        {
            return null;
        }
        return null;
    }

    private static boolean same(Class<?>[] types, JSONArray takes)
    {
        if (types.length != takes.length())
            return false;
        for (int at = 0; at < types.length; at++)
        {
            if (!types[at].getSimpleName().equals(takes.optString(at)))
                return false;
        }
        return true;
    }

    /** What came of it: null when it was read. Input that isn't JSON at all never gets to a reader of JSON. */
    private static Throwable tried(Method method, JSONArray more, String input)
    {
        try
        {
            Object[] given = new Object[method.getParameterCount()];
            given[0] = as(method.getParameterTypes()[0], input);
            for (int at = 1; at < given.length; at++)
                given[at] = other(method.getParameterTypes()[at], more.opt(at - 1));
            method.invoke(null, given);
            return null;
        }
        catch (InvocationTargetException thrown)
        {
            return thrown.getCause();
        }
        catch (JSONException | IllegalAccessException notForIt)
        {
            return notForIt instanceof JSONException ? notForIt : new IllegalStateException(notForIt);
        }
        catch (StackOverflowError deep)
        {
            // Android's own reader of JSON, not the app's
            return new JSONException("too deep");
        }
    }

    private static Object as(Class<?> type, String input) throws JSONException
    {
        if (type == JSONObject.class)
            return new JSONObject(input);
        if (type == JSONArray.class)
            return new JSONArray(input);
        if (type == byte[].class)
            return input.getBytes(StandardCharsets.UTF_8);
        if (type == InputStream.class)
            return new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        return input;
    }

    private static Object other(Class<?> type, Object value)
    {
        if (type == int.class)
            return ((Number) value).intValue();
        if (type == long.class)
            return ((Number) value).longValue();
        if (type == boolean.class)
            return value;
        if (Map.class.isAssignableFrom(type))
            return new java.util.HashMap<String, Integer>();
        if (type == java.net.URI.class)
            return java.net.URI.create(String.valueOf(value));
        return value == JSONObject.NULL ? null : value;
    }

    /** One of the good ones with a few things done to it, or nothing but noise. */
    private String damaged(List<String> seeds)
    {
        StringBuilder text = new StringBuilder(chance.nextInt(12) == 0 ? "" : seeds.get(chance.nextInt(seeds.size())));
        for (int times = 1 + chance.nextInt(6); times > 0; times--)
        {
            int at = text.length() == 0 ? 0 : chance.nextInt(text.length());
            int end = Math.min(text.length(), at + 1 + chance.nextInt(12));
            switch (chance.nextInt(7))
            {
                case 0 -> text.delete(at, end);
                case 1 -> text.insert(at, ODD[chance.nextInt(ODD.length)]);
                case 2 -> text.replace(at, end, ODD[chance.nextInt(ODD.length)]);
                case 3 -> text.insert(at, text.substring(at, end).repeat(1 + chance.nextInt(40)));
                case 4 -> text.setLength(at);
                case 5 -> text.insert(at, (char) chance.nextInt(chance.nextBoolean() ? 128 : 65_536));
                default -> text.insert(at, seeds.get(chance.nextInt(seeds.size())), 0, 0);
            }
            if (text.length() > LONGEST)
                text.setLength(LONGEST);
        }
        return text.toString();
    }
}
