package com.archos.mediacenter.video.leanback.channels;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 0.159.1 item 7: NOVA's rows on the Shield's home screen are switched off and the published ones removed; the code
 * stays (parked). Before this build every app start published or refreshed them, and they could open old NOVA pages.
 */
public class ChannelsOffTest
{
    @Test
    public void shieldRowsAreOffAndThePublishedOnesGo() throws Exception
    {
        assertFalse(ChannelManager.ENABLED);
        String code = new String(Files.readAllBytes(
            Path.of("src/main/java/com/archos/mediacenter/video/leanback/channels/ChannelManager.java")),
            StandardCharsets.UTF_8);
        int refresh = code.indexOf("public static void refreshChannels(Context context)");
        int off = code.indexOf("if (!ENABLED) {", refresh);
        int remove = code.indexOf("removePublishedRows(context);", off);
        int publish = code.indexOf("mInstance.prepareChannels();", refresh);
        assertTrue("switched off before anything is published", refresh > 0 && off > refresh && remove > off
            && publish > remove);
        assertTrue(code.contains("TvContractCompat.buildChannelUri(cursor.getLong(0))"));
        assertTrue("parked, not deleted", code.contains("private class RefreshChannelTask"));
    }
}
