package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.archos.medialib.IMediaPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * Brief H step 5, item 39 (NOVA f90bc3e): when the audio output says whether it takes compressed audio, the player
 * keeps the answer and the diagnostics report records it, so "is passthrough really on?" has an answer.
 */
public class PassthroughEventTest
{
    @Test
    public void theEventIsHandledAndRecorded() throws Exception
    {
        assertEquals(10005, IMediaPlayer.MEDIA_INFO_AUDIO_OUTPUT_COMPRESSED);
        String player = new String(Files.readAllBytes(
                                       Paths.get("src/main/java/com/archos/mediacenter/video/player/Player.java")),
                                   StandardCharsets.UTF_8);
        int handled = player.indexOf("case IMediaPlayer.MEDIA_INFO_AUDIO_OUTPUT_COMPRESSED:");
        assertTrue(handled > 0);
        assertTrue(player.indexOf("Diagnostics.event(\"audio_output\"", handled) > handled);
    }
}
