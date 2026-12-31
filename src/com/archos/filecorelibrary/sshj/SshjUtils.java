// Copyright 2023 Courville Software
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.filecorelibrary.sshj;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.NetworkHost;

import static com.archos.filecorelibrary.FileUtils.caughtException;
import static com.archos.filecorelibrary.FileUtils.encodeUri;

import android.content.Context;
import android.net.Uri;
import com.archos.filecorelibrary.ConnectionLocks;

import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.AuthenticationException;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.filecorelibrary.sftp.SFTPSession;

import net.schmizz.sshj.AndroidConfig;
import net.schmizz.sshj.DefaultConfig;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.common.SSHException;
import net.schmizz.sshj.sftp.SFTPClient;
import net.schmizz.sshj.sftp.SFTPException;
import net.schmizz.sshj.userauth.UserAuthException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;

public class SshjUtils {

    private static final Logger log = LoggerFactory.getLogger(SshjUtils.class);
    static private ConcurrentHashMap<NetworkCredentialsDatabase.Credential, SSHClient> sshClients = new ConcurrentHashMap<>();
    static private ConcurrentHashMap<NetworkCredentialsDatabase.Credential, SFTPClient> sftpClients = new ConcurrentHashMap<>();
    private static final ConnectionLocks connectionLocks = new ConnectionLocks();
    /** A server that is switched off is given up after this, not after the two minutes Android takes (0.161.2, R415). */
    static int connectTimeoutMs = 15_000;
    private static Context mContext;
    // singleton, volatile to make double-checked-locking work correctly
    private static volatile SshjUtils sInstance;

    // get the instance, context is used for initial context injection
    public static SshjUtils getInstance(Context context) {
        if (context == null) log.warn("getInstance: context passed is null!!!");
        else if (mContext == null) mContext = context;
        if (sInstance == null) {
            synchronized(SshjUtils.class) {
                if (sInstance == null) sInstance = new SshjUtils(context.getApplicationContext());
            }
        }
        return sInstance;
    }

    /**
     * Null only before the app itself has started. #313 (0.162.1): a scan the clock starts, with no page open, comes
     * before the app's own set-up of this class; it is then made here.
     */
    public static SshjUtils peekInstance() {
        Context app = sInstance == null ? ArchosUtils.getGlobalContext() : null;
        return app == null ? sInstance : getInstance(app);
    }

    private SshjUtils(Context context) {
        mContext = context;
        if (log.isDebugEnabled()) log.debug("SshjUtils: initializing contexts");
    }

    public SSHClient getSshClient(Uri uri) throws IOException, AuthenticationException {
        // Creation and retirement use the same endpoint monitor.
        synchronized (connectionLocks.forUri(uri)) {
            return getSshClientLocked(uri);
        }
    }

    private SSHClient getSshClientLocked(Uri uri) throws IOException, AuthenticationException {
        try {
            NetworkCredentialsDatabase.Credential cred = NetworkCredentialsDatabase.getInstance().getCredential(uri.toString());
            if (cred == null)
                cred = new NetworkCredentialsDatabase.Credential("anonymous", "", buildKeyFromUri(uri).toString(), "", true);
            String server = NetworkHost.host(uri);
            String password = cred.getPassword();
            String username = cred.getUsername();
            int port = NetworkHost.port(uri);
            SSHClient sshClient = sshClients.get(cred);
            if (sshClient == null || !sshClient.isConnected()) {
                // An SFTP client belongs to one SSH transport; never reuse it after reconnect.
                closeSFTPClient(uri);
                sshClients.remove(cred);
                if (sshClient != null) {
                    try { sshClient.close(); }
                    catch (IOException e) { log.debug("Unable to close stale SSH connection", e); }
                }
                if (log.isTraceEnabled()) log.trace("getSshClient: sshClient is null or not connected for {}, connecting to {}", uri, server);
                DefaultConfig sshjConfig = new DefaultConfig();
                sshClient = new SSHClient(sshjConfig);
                sshClient.setConnectTimeout(connectTimeoutMs);
                sshClient.addHostKeyVerifier(new net.schmizz.sshj.transport.verification.HostKeyVerifier() {
                    public boolean verify(String hostname,int port,java.security.PublicKey key) {
                        return com.archos.filecorelibrary.sftp.SftpHostTrust.verify(hostname,port,
                                new net.schmizz.sshj.common.Buffer.PlainBuffer().putPublicKey(key).getCompactData());
                    }
                    public java.util.List<String> findExistingAlgorithms(String hostname,int port) { return java.util.Collections.emptyList(); }
                });
                try {
                    if (port != -1) sshClient.connect(server, port);
                    else sshClient.connect(server);
                    sshClient.authPassword(username, password.toCharArray());
                } catch (IOException | RuntimeException failure) {
                    try { sshClient.close(); }
                    catch (IOException closeFailure) { failure.addSuppressed(closeFailure); }
                    throw failure;
                }
                sshClients.put(cred, sshClient);
            } else {
                if (log.isTraceEnabled()) log.trace("getSshClient: found non null connected sshClient for {}", uri);
            }
            return sshClient;
        } catch (IOException e) {
            caughtException(e, "SshjUtils:getSshClient", "no connection");
            if (refused(e))
                throw new AuthenticationException();
            throw e;
        }
    }

    /**
     * Whether the server turned the login down. One that is off, asleep or gone quiet half-way has refused nothing,
     * and must not ask for the password again (0.161.1, R394).
     */
    static boolean refused(IOException failure) {
        if (!(failure instanceof UserAuthException))
            return false;
        for (Throwable why = failure; why != null; why = why.getCause()) {
            if (!(why instanceof UserAuthException))
                return false;
        }
        return true;
    }

    /** Whether the server itself said no: "no such file" and "not allowed" say nothing against the connection. */
    public static boolean answered(IOException failure) {
        if (!(failure instanceof SFTPException))
            return false;
        switch (((SFTPException) failure).getStatusCode()) {
            case UNKNOWN:
            case BAD_MESSAGE:
            case NO_CONNECTION:
            case CONNECITON_LOST:
                return false;
            default:
                return true;
        }
    }

    /** After a failure: a connection that broke is given up, one that works stays: a film may be playing over it. */
    static void failed(Uri uri, IOException failure) {
        if (failure instanceof SSHException && !answered(failure))
            disconnectSshClient(uri);
    }

    interface Reading<T> { T read() throws IOException, AuthenticationException; }

    /**
     * Reads something from the server. When the connection there was from before turns out to be broken (the line
     * dropped, the server was started afresh), it is read once more over a new one (0.161.2, R420).
     */
    static <T> T reading(Uri uri, Reading<T> what) throws IOException, AuthenticationException {
        SSHClient before = known(uri);
        try {
            return what.read();
        } catch (IOException | RuntimeException failure) {
            if (before == null || !broken(failure))
                throw failure;
            log.warn("reading: the connection was broken, once more over a new one", failure);
            synchronized (connectionLocks.forUri(uri)) {
                // Another film or folder may have made the new one already
                if (known(uri) == before)
                    disconnectSshClientLocked(uri);
            }
            return what.read();
        }
    }

    /**
     * Opens the server's connection before anything is played, so Play finds it ready (P48); the one Play will use,
     * whichever method that is (0.162.2). One that broke in the meantime is made anew. False when it can't be opened
     * now, and nothing more: Play tries again and reports it.
     */
    public static boolean openAhead(Uri file) {
        if (!"sshj".equalsIgnoreCase(file.getScheme()) && !isSSHjEnabled())
            return SFTPSession.getInstance().openAhead(file);
        try {
            reading(file, () -> peekInstance().getSFTPClient(file).statExistence(getSftpPath(file)));
            return true;
        } catch (IOException | AuthenticationException | RuntimeException unavailable) {
            log.debug("openAhead: not reachable now", unavailable);
            return false;
        }
    }

    private static SSHClient known(Uri uri) {
        NetworkCredentialsDatabase.Credential cred = NetworkCredentialsDatabase.getInstance().getCredential(uri.toString());
        if (cred == null)
            cred = new NetworkCredentialsDatabase.Credential("anonymous", "", buildKeyFromUri(uri).toString(), "", true);
        return sshClients.get(cred);
    }

    /** Broken at once, not given up after waiting: a server that has gone quiet isn't waited for twice. */
    static boolean broken(Exception failure) {
        for (Throwable why = failure; why != null; why = why.getCause()) {
            if (why instanceof TimeoutException || why instanceof SocketTimeoutException)
                return false;
        }
        return failure instanceof RuntimeException
                || failure instanceof SSHException && !answered((SSHException) failure);
    }

    public static void disconnectSshClient(Uri uri) {
        synchronized (connectionLocks.forUri(uri)) { disconnectSshClientLocked(uri); }
    }

    private static void disconnectSshClientLocked(Uri uri) {
        closeSFTPClient(uri);
        NetworkCredentialsDatabase.Credential cred = NetworkCredentialsDatabase.getInstance().getCredential(uri.toString());
        try {
            if (cred == null)
                cred = new NetworkCredentialsDatabase.Credential("anonymous", "", buildKeyFromUri(uri).toString(), "", true);
            SSHClient sshClient = sshClients.get(cred);
            if (sshClient != null) {
                sshClient.close();
                if (log.isTraceEnabled()) log.trace("disconnectSshClient: sshClient disconnected for {}", uri);
            }
        } catch (IOException e) {
            caughtException(e, "SshjUtils:disconnectSshClient", "IOException " + uri);
        } finally {
            if (log.isTraceEnabled()) log.trace("closeSFTPClient: remove sshClient from known sshClients for {}", uri);
            if (cred != null)
                sshClients.remove(cred);
        }
    }

    public SFTPClient getSFTPClient(Uri uri) throws IOException, AuthenticationException {
        synchronized (connectionLocks.forUri(uri)) {
            return getSFTPClientLocked(uri);
        }
    }

    private SFTPClient getSFTPClientLocked(Uri uri) throws IOException, AuthenticationException {
        NetworkCredentialsDatabase.Credential cred = NetworkCredentialsDatabase.getInstance().getCredential(uri.toString());
        if (cred == null)
            cred = new NetworkCredentialsDatabase.Credential("anonymous", "", buildKeyFromUri(uri).toString(), "", true);
        getSshClient(uri); // be sure to be connected
        SFTPClient sftpClient = sftpClients.get(cred);
        if (sftpClient == null) {
            if (log.isTraceEnabled()) log.trace("getSFTPClient: sftpClient is null or not connected for {}", sftpClient);
            // ensures that there is a valid connection and regenerate session if not connected
            getSshClient(uri);
            SSHClient sshClient = sshClients.get(cred);
            if (sshClient != null) {
                sftpClient = sshClient.newSFTPClient();
                if (log.isTraceEnabled()) log.trace("getSFTPClient: saving sftpClient {}", sftpClient);
                sftpClients.put(cred, sftpClient);
            }
        } else {
            if (log.isTraceEnabled()) log.trace("getSFTPClient: sftpClient is not null reusing it for {}", uri);
        }
        return sftpClient;
    }

    public static void closeSFTPClient(Uri uri) {
        synchronized (connectionLocks.forUri(uri)) { closeSFTPClientLocked(uri); }
    }

    private static void closeSFTPClientLocked(Uri uri) {
        NetworkCredentialsDatabase.Credential cred = NetworkCredentialsDatabase.getInstance().getCredential(uri.toString());
        try {
            if (cred == null)
                cred = new NetworkCredentialsDatabase.Credential("anonymous", "", buildKeyFromUri(uri).toString(), "", true);
            SFTPClient sftpClient = sftpClients.get(cred);
            if (sftpClient != null) {
                sftpClient.close();
                if (log.isTraceEnabled()) log.trace("closeSFTPClient: sftpClient disconnected for {}", uri);
            }
        } catch (IOException e) {
            caughtException(e, "SshjUtils:closeSFTPClient", "IOException " + uri);
        } finally {
            if (log.isTraceEnabled()) log.trace("closeSFTPClient: remove sftpClient from known sftpClients for {}", uri);
            if (cred != null)
                sftpClients.remove(cred);
        }
    }

    private static Uri buildKeyFromUri(Uri uri) {
        // use Uri without the path segment as key: for example, "sshj://blabla.com:5006/toto/titi" gives a "sshj://blabla.com:5006" key
        return uri.buildUpon().path("").build();
    }

    public static String getSftpPath(Uri uri) {
        String filePath = encodeUri(uri).getPath();
        if(filePath.equals("")) filePath = "/";
        return filePath;
    }

    /** Whether a link in this folder leads to the folder itself, or to one the folder is in. */
    public static boolean leadsBack(String folder, String link) {
        ArrayDeque<String> steps = new ArrayDeque<>();
        for (String step : (link.startsWith("/") ? link : folder + "/" + link).split("/")) {
            if (step.equals(".."))
                steps.pollLast();
            else if (!step.isEmpty() && !step.equals("."))
                steps.addLast(step);
        }
        return (folder + "/").startsWith(steps.isEmpty() ? "/" : "/" + String.join("/", steps) + "/");
    }

    /** The newer way unless it was switched off; asked before anything is set up, it needs only the app itself. */
    public static boolean isSSHjEnabled() {
        Context context = mContext == null ? ArchosUtils.getGlobalContext() : mContext;
        return context == null || PreferenceManager.getDefaultSharedPreferences(context).getBoolean("pref_sshj", true);
    }

}
