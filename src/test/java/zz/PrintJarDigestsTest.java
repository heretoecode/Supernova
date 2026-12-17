package zz;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.stream.Stream;

/** Temporary: prints the checksums of NOVA's newer jUPnP and jcifs-ng jars and POMs from the Gradle cache. */
public class PrintJarDigestsTest
{
    @Test
    public void print() throws Exception
    {
        Path cache = Path.of(System.getProperty("user.home"), ".gradle/caches/modules-2/files-2.1");
        String[] groups = {"com.github.nova-video-player.jupnp", "com.github.nova-video-player"};
        for (String group : groups)
        {
            Path root = cache.resolve(group);
            if (!Files.isDirectory(root))
            {
                System.out.println("DIGEST missing " + root);
                continue;
            }
            try (Stream<Path> files = Files.walk(root))
            {
                files.filter(Files::isRegularFile)
                    .filter(path -> path.toString().contains("jupnp") || path.toString().contains("jcifs"))
                    .forEach(PrintJarDigestsTest::show);
            }
        }
    }

    private static void show(Path path)
    {
        try
        {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash)
            {
                hex.append(String.format("%02x", b));
            }
            System.out.println("DIGEST " + hex + " " + path.getFileName() + " " + path.getParent().getParent());
        }
        catch (Exception e)
        {
            System.out.println("DIGEST failed " + path);
        }
    }
}
