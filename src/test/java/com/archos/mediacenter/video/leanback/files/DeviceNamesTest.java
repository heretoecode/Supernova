package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;

/** P114 (network-names/01, approved 7 Dec): plain names on line 1, the kind, model and address on line 2. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class DeviceNamesTest
{
    private static DeviceNames.Shown shown(String raw, boolean smb, String uri)
    {
        return DeviceNames.shown(raw, smb, Uri.parse(uri));
    }

    @Test
    public void aSpeakerShowsItsRoomOrItsModelNeverItsId()
    {
        DeviceNames.Shown bare = shown("192.168.1.32 - Sonos One Media Server - RINCON_48A6B8C0FFEE01400", false,
                                       "upnp://192.168.1.32/");
        assertEquals("Sonos One", bare.name());
        assertEquals("Speaker · 192.168.1.32", bare.line());
        assertEquals("speaker", bare.icon());
        DeviceNames.Shown room = shown("Kitchen - Sonos One - RINCON_48A6B8C0FFEE01400", false, "upnp://192.168.1.32/");
        assertEquals("Kitchen", room.name());
        assertEquals("Sonos One · Speaker · 192.168.1.32", room.line());
    }

    @Test
    public void aPrinterByItsMakerAndAComputerWithNoName()
    {
        DeviceNames.Shown printer = shown("BRW1A2B3C4D5E6F", true, "smb://BRW1A2B3C4D5E6F/");
        assertEquals("Brother printer", printer.name());
        assertEquals("SMB · Shared folders · BRW1A2B3C4D5E6F", printer.line());
        assertEquals("printer", printer.icon());
        DeviceNames.Shown computer = shown("192.168.1.20", true, "smb://192.168.1.20/");
        assertEquals("Unnamed computer", computer.name());
        assertEquals("SMB · Shared folders · 192.168.1.20", computer.line());
        assertEquals("tv", computer.icon());
    }

    @Test
    public void aNamedComputerOrServerKeepsItsName()
    {
        assertEquals("DESKTOP-7Q", shown("DESKTOP-7Q", true, "smb://desktop-7q/").name());
        DeviceNames.Shown plex = shown("Plex Media Server: attic-nas", false, "upnp://192.168.1.40/");
        assertEquals("Plex Media Server: attic-nas", plex.name());
        assertEquals("Media server · 192.168.1.40", plex.line());
    }
}
