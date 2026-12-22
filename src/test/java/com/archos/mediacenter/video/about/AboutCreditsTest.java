package com.archos.mediacenter.video.about;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Runs with Robolectric so org.json is the real implementation, not Android's empty stand-in. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = android.app.Application.class)
public class AboutCreditsTest
{
    private static JSONObject json(String path) throws Exception
    {
        return new JSONObject(Files.readString(Path.of(path)));
    }

    @Test
    public void everyResolvedArtifactAndNativePinHasExactVersionAndFullLegalEvidence() throws Exception
    {
        List<AboutCredits.Entry> entries;
        try (java.io.InputStream input = Files.newInputStream(Path.of("assets/" + AboutCredits.ASSET)))
        {
            entries = AboutCredits.read(input);
        }
        Map<String, AboutCredits.Entry> byId = new HashMap<>();
        for (AboutCredits.Entry entry : entries)
        {
            byId.put(entry.id, entry);
            assertFalse(entry.role.isBlank());
        }
        JSONArray artifacts = json("docs/foundation/RUNTIME_SBOM.json").getJSONArray("artifacts");
        for (int i = 0; i < artifacts.length(); i++)
        {
            String coordinate = artifacts.getJSONObject(i).getString("coordinate");
            assertEquals(coordinate, coordinate.split(":")[2], byId.get(coordinate).version);
        }
        Matcher declarations = Pattern.compile("(?m)^\\s*(?:implementation|coreLibraryDesugaring)\\s*\\(?\\s*'"
                                                + "([^']+:[^']+:[^']+)'")
                                   .matcher(Files.readString(Path.of("build.gradle")));
        while (declarations.find())
        {
            assertTrue(declarations.group(1), byId.containsKey(declarations.group(1)));
        }
        JSONObject nativeLock = json(".github/build/engine-supernova159.lock.json");
        JSONArray nativeSources = nativeLock.getJSONArray("sources");
        for (int i = 0; i < nativeSources.length(); i++)
        {
            JSONObject source = nativeSources.getJSONObject(i);
            String id = "native:" + source.getString("name");
            assertTrue(id, byId.containsKey(id));
            String version = source.optString("tag", "");
            if (version.isEmpty() || version.equals("null"))
                version = source.getString("commit");
            if (source.getString("name").equals("opus"))
                version = nativeLock.getString("opus_version");
            assertEquals(id, version, byId.get(id).version);
        }
        Map<String, String> commits = new HashMap<>();
        JSONArray modules = nativeLock.getJSONArray("modules");
        for (int i = 0; i < modules.length(); i++)
            commits.put(modules.getJSONObject(i).getString("name"), modules.getJSONObject(i).getString("commit"));
        JSONArray libraries = json(".github/build/libraries.json").getJSONArray("libraries");
        for (int i = 0; i < libraries.length(); i++)
        {
            String name = libraries.getJSONObject(i).getString("name");
            String commit = libraries.getJSONObject(i).getString("commit");
            assertEquals(name, commit, byId.get("module:" + name).version);
            // The app's part may move on; the workspace check fails the build if the engine's own part differs.
            String engine = libraries.getJSONObject(i).optString("engine_commit", commit);
            assertEquals("The engine was built from this " + name, engine, commits.getOrDefault(name, engine));
        }
        assertEquals(commits.get("native/avos"), byId.get("module:avos").version);
        assertEquals(commits.get("native/libnativehelper"), byId.get("module:libnativehelper").version);
        assertEquals(commits.get("native/audiocompress"), byId.get("native:AudioCompress").version);
        JSONArray credits = json("assets/" + AboutCredits.ASSET).getJSONArray("entries");
        for (int i = 0; i < credits.length(); i++)
        {
            JSONObject credit = credits.getJSONObject(i);
            if (credit.has("text_asset"))
            {
                byte[] text = Files.readAllBytes(Path.of("assets/" + credit.getString("text_asset")));
                assertTrue(credit.getString("id"), text.length > 500);
                assertEquals(credit.getString("text_sha256"),
                    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text)));
            }
            if (credit.has("commit"))
            {
                String commit = nativeSources.toString();
                assertTrue(commit.contains(credit.getString("commit")));
            }
        }
        for (String service : List.of("TMDB", "TheIntroDB", "IntroDB", "ChaptersDB", "OpenSubtitles", "Trakt",
                                      "OMDb", "JustWatch via TMDB", "YouTube"))
        {
            assertTrue(service, byId.get("service:" + service).service);
        }
    }

    @Test
    public void everyPreparedModuleDependencyHasAResolvedCredit() throws Exception
    {
        JSONArray entries = json("assets/" + AboutCredits.ASSET).getJSONArray("entries");
        java.util.Set<String> modules = new java.util.HashSet<>();
        for (int i = 0; i < entries.length(); i++)
        {
            String[] coordinate = entries.getJSONObject(i).getString("id").split(":");
            if (coordinate.length == 3)
                modules.add(coordinate[0] + ":" + coordinate[1]);
        }
        Pattern declaration = Pattern.compile("(?m)^\\s*(?:api|implementation|coreLibraryDesugaring)"
            + "\\s*\\(?\\s*'([^':]+:[^':]+):[^']+'");
        for (String module : List.of("MediaLib", "FileCoreLibrary"))
        {
            String source = Files.readString(Path.of("../" + module + "/build.gradle"));
            Matcher matches = declaration.matcher(source);
            while (matches.find())
            {
                String dependency = matches.group(1);
                // The Android runtime supplies org.json; the prepared module explicitly excludes the Maven jar.
                if (dependency.equals("org.json:json"))
                {
                    assertTrue(source.contains("exclude group: 'org.json', module: 'json'"));
                }
                else
                {
                    assertTrue(module + ":" + dependency, modules.contains(dependency));
                }
            }
        }
    }

    @Test
    public void releaseHistoryHasBothVersionsWithoutClaimingAnUnsignedReleaseIsShipped() throws Exception
    {
        JSONObject history = json("assets/foundation/release-history.json");
        assertEquals("0.160.6", history.getJSONObject("current").getString("version"));
        assertEquals("docs/0.160/", history.getJSONObject("current").getString("documentation"));
        JSONObject previous = history.getJSONArray("history").getJSONObject(0);
        assertEquals("0.159", previous.getString("version"));
        assertEquals("docs/0.159/", previous.getString("documentation"));
        assertTrue(Files.isDirectory(Path.of(previous.getString("documentation"))));
        assertTrue(Files.isDirectory(Path.of("docs/0.158/")));
    }

    /** P119 (owner, 11 Dec): What's New starts at 0.133; 0.1 to 0.132 said nothing and are gone. */
    @Test
    public void p119WhatsNewStartsAt0133() throws Exception
    {
        JSONObject history = json("assets/foundation/release-history.json");
        org.json.JSONArray versions = history.getJSONArray("history");
        assertEquals("0.133", versions.getJSONObject(versions.length() - 1).getString("version"));
        for (int i = 0; i < versions.length(); i++) {
            String version = versions.getJSONObject(i).getString("version");
            assertTrue(version + " is 0.133 or later", Integer.parseInt(version.split("\\.")[1]) >= 133);
        }
        assertEquals(27, versions.length());
    }

    @Test
    public void malformedCatalogueIsRejected() throws Exception
    {
        assertThrows(IOException.class, () -> AboutCredits.read(new ByteArrayInputStream("{}".getBytes())));
        assertThrows(IOException.class,
            () -> AboutCredits.read(new ByteArrayInputStream("{\"schema\":2,\"entries\":[]}".getBytes())));
    }
}
