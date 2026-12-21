package com.archos.filecorelibrary.ftp;

import java.io.IOException;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSocket;
import org.apache.commons.net.ftp.FTPSClient;
import org.apache.commons.net.util.TrustManagerUtils;
import okhttp3.OkHttpClient;

/** Verified explicit FTPS, with the same identity on its control and data channels. */
final class FtpsTlsPolicy {
    // Use OkHttp's public configured-verifier API; do not replace a process-global verifier.
    private static final HostnameVerifier HOSTS = new OkHttpClient().hostnameVerifier();

    static FTPSClient newClient() throws IOException { return newClient(null); }

    // A dedicated trust store is used only by the private-CA regression fixture.
    static FTPSClient newClient(KeyStore anchors) throws IOException {
        FTPSClient client = new FTPSClient("TLS", false) {
            private Socket pendingData;
            @Override protected void _prepareDataSocket_(Socket socket) { pendingData = socket; }
            @Override protected void _connectAction_() throws IOException {
                try { super._connectAction_(); }
                catch (IOException | RuntimeException failure) {
                    try { disconnect(); } catch (IOException ignored) { }
                    throw failure;
                }
            }
            @Override protected Socket _openDataConnection_(String command, String argument) throws IOException {
                try {
                Socket socket = super._openDataConnection_(command, argument);
                if (socket == null) return null;
                // PROT P is required by Session. Verify the original control hostname,
                // not a PASV address or reverse-DNS name, after the data TLS handshake.
                if (!(socket instanceof SSLSocket) || !HOSTS.verify(_hostname_, ((SSLSocket) socket).getSession())) {
                    try { socket.close(); } catch (IOException ignored) { }
                    throw new SSLPeerUnverifiedException("FTPS data peer identity verification failed");
                }
                return socket;
                } catch (IOException | RuntimeException failure) {
                    if (pendingData != null) try { pendingData.close(); } catch (IOException ignored) { }
                    throw failure;
                } finally { pendingData = null; }
            }
        };
        try { client.setTrustManager(TrustManagerUtils.getDefaultTrustManager(anchors)); }
        catch (GeneralSecurityException failure) { throw new IOException("FTPS trust initialization failed", failure); }
        // Android23 lacks SSLParameters.setEndpointIdentificationAlgorithm.
        // FTPSClient invokes this strict verifier after the control TLS handshake.
        client.setHostnameVerifier(HOSTS);
        return client;
    }
    private FtpsTlsPolicy() { }
}
