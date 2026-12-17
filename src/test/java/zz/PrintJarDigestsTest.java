package zz;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.stream.Stream;

import static org.junit.Assert.fail;

/** Temporary: prints the checksums of NOVA's newer jUPnP and jcifs-ng jars and POMs from the Gradle cache. */
public class PrintJarDigestsTest
{
    @Test
    public void print() throws Exception
    {
        Path cache = Path.of(System.getProperty("user.home"), ".gradle/caches/modules-2/files-2.1");
        StringBuilder out = new StringBuilder();
        String[] groups = {"com.github.nova-video-player.jupnp", "com.github.nova-video-player"};
        for (String group : groups)
        {
            Path root = cache.resolve(group);
            if (!Files.isDirectory(root))
            {
                out.append("DIGEST missing ").append(root).append(" | ");
                continue;
            }
            try (Stream<Path> files = Files.walk(root))
            {
                files.filter(Files::isRegularFile)
                    .filter(PrintJarDigestsTest::wanted)
                    .forEach(path -> out.append(show(path)).append(" | "));
            }
        }
        fail(out.toString());
    }

    private static boolean wanted(Path path)
    {
        String name = path.getFileName().toString();
        boolean version = name.startsWith("org.jupnp.android-3.0.6-nova1") || name.contains("nova14");
        boolean kind = name.endsWith(".jar") || name.endsWith(".pom");
        return version && kind && !name.contains("sources");
    }

    private static String show(Path path)
    {
        try
        {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash)
            {
                hex.append(String.format("%02x", b));
            }
            return "DIGEST " + hex + " " + path.getFileName();
        }
        catch (Exception e)
        {
            return "DIGEST failed " + path.getFileName();
        }
    }
}
