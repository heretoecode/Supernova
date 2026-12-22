package com.archos.mediacenter.video;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import org.robolectric.pluginapi.TestEnvironmentLifecyclePlugin;

/**
 * Every test runs without the outside world (0.160.5): web addresses that aren't this machine are answered by a closed
 * door, at once. A page's picture then never depends on what TMDB or Trakt say that day, nor on where the test runs.
 * Robolectric finds it through META-INF/services and calls it before each test.
 */
public class NoOutsideWorld implements TestEnvironmentLifecyclePlugin
{
    /** Port 9 throws everything away; nothing listens there. */
    private static final Proxy CLOSED_DOOR =
        new Proxy(Proxy.Type.HTTP, new InetSocketAddress(InetAddress.getLoopbackAddress(), 9));

    @Override public void onSetupApplicationState()
    {
        ProxySelector.setDefault(new ProxySelector() {
            @Override public List<Proxy> select(URI address)
            {
                return List.of(thisMachine(address.getHost()) ? Proxy.NO_PROXY : CLOSED_DOOR);
            }

            @Override public void connectFailed(URI address, SocketAddress door, IOException why)
            {
            }
        });
    }

    static boolean thisMachine(String host)
    {
        if (host == null)
        {
            return false;
        }
        String name = host.toLowerCase(Locale.ROOT);
        return name.equals("localhost") || name.startsWith("127.") || name.equals("::1") || name.equals("[::1]");
    }
}
