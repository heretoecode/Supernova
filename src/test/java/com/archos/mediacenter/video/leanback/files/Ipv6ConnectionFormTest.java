package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * Brief H step 5, item 39 (NOVA de01f7a, 694fc34): an IPv6 server can be added. Before, "fe80::1" with port 445
 * became the address "fe80::1:445", which no share could be reached at.
 */
@RunWith(RobolectricTestRunner.class)
public class Ipv6ConnectionFormTest
{
    @Test
    public void anIpv6AddressGoesInBracketsBeforeThePort()
    {
        assertEquals("[fe80::1]:445", ConnectionFormPage.authority("fe80::1", 445));
        assertEquals("[fe80::1]:445", ConnectionFormPage.authority("[FE80::1]", 445));
        assertEquals("[2001:db8::7]", ConnectionFormPage.authority("2001:db8::7", -1));
        assertEquals("nas-living-room.home.example:445",
                     ConnectionFormPage.authority("NAS-Living-Room.home.example", 445));
        assertEquals("192.168.1.20:21", ConnectionFormPage.authority("192.168.1.20", 21));
    }

    @Test
    public void anIpv6AddressIsItsOwnSuggestedName()
    {
        assertEquals("fe80::1", ConnectionFormPage.suggestedName("fe80::1"));
        assertEquals("192.168.1.20", ConnectionFormPage.suggestedName("192.168.1.20"));
    }

    @Test
    public void anAddressWithAnInterfaceSaysWhy()
    {
        assertTrue(ConnectionFormPage.addressRefused("fe80::1%wlan0").contains("network interface"));
        assertTrue(ConnectionFormPage.addressRefused("not a host!").contains("isn't a server name"));
    }
}
