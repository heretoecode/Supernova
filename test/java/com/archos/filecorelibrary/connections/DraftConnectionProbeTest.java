package com.archos.filecorelibrary.connections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import com.archos.filecorelibrary.connections.DraftConnectionTest.Draft;
import com.archos.filecorelibrary.connections.DraftConnectionTest.Field;
import com.archos.filecorelibrary.connections.DraftConnectionTest.Result;
import com.archos.filecorelibrary.connections.DraftConnectionTest.Type;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.SocketPolicy;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class DraftConnectionProbeTest
{
    private byte[] listing()
    {
        return ("<d:multistatus xmlns:d=\"DAV:\">" + row("/Films/", true) + row("/Films/Shows/", true) +
                row("/Films/One.MKV", false) + row("/Films/readme.txt", false) + "</d:multistatus>")
            .getBytes(StandardCharsets.UTF_8);
    }
    private String row(String href, boolean folder)
    {
        return "<d:response><d:href>" + href + "</d:href><d:propstat><d:prop><d:resourcetype>" +
            (folder ? "<d:collection/>" : "") + "</d:resourcetype></d:prop>"
            + "<d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>";
    }
    @Test public void realUnsavedWebdavRequestCountsTheWholeFolderAndStoresNothing() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        String[] databases = app.databaseList();
        String[] files = app.getFilesDir().list();
        try (MockWebServer server = new MockWebServer())
        {
            server.enqueue(
                new MockResponse().setResponseCode(207).setBody(new String(listing(), StandardCharsets.UTF_8)));
            server.enqueue(new MockResponse().setResponseCode(207).setBody(
                "<d:multistatus xmlns:d=\"DAV:\">" + row("/Films/Shows/", true) + row("/Films/Shows/S1E1.mkv", false) +
                row("/Films/Shows/S1E2.mkv", false) + "</d:multistatus>"));
            server.start();
            try (Draft draft = new Draft(Type.WEBDAV, server.getHostName(), server.getPort(), "/Films", "viewer",
                                         "SECRET_CANARY".toCharArray()))
            {
                ArrayBlockingQueue<Result> completed = new ArrayBlockingQueue<>(1);
                DraftConnectionTest.start(app, draft, Runnable::run, completed::add);
                Result result = completed.poll(5, TimeUnit.SECONDS);
                assertTrue(result != null && result.succeeded());
                assertEquals(1, result.folders);
                assertEquals("the one here and the two in Shows", 3, result.videos);
                assertTrue(result.whole);
                okhttp3.mockwebserver.RecordedRequest request = server.takeRequest(5, TimeUnit.SECONDS);
                assertEquals("PROPFIND", request.getMethod());
                assertEquals("1", request.getHeader("Depth"));
                assertEquals("/Films", request.getPath());
                assertTrue(request.getHeader("Authorization").startsWith("Basic "));
                assertEquals("/Films/Shows", server.takeRequest(5, TimeUnit.SECONDS).getPath());
            }
        }
        assertEquals(Arrays.asList(databases), Arrays.asList(app.databaseList()));
        assertEquals(Arrays.asList(files), Arrays.asList(app.getFilesDir().list()));
    }
    @Test public void invalidDraftFieldsAreReportedWithoutOpeningAnyConnection() throws Exception
    {
        for (Object[] row : new Object[][] {{"http://secret@host", 80, "/", Field.ADDRESS},
                                            {"host", 0, "/", Field.PORT},
                                            {"host", 65536, "/", Field.PORT},
                                            {"host", 80, "/../private", Field.FOLDER}})
        {
            try (Draft draft = new Draft(Type.WEBDAV, (String)row[0], (int)row[1], (String)row[2], "", null))
            {
                ArrayBlockingQueue<Result> completed = new ArrayBlockingQueue<>(1);
                DraftConnectionTest.start(RuntimeEnvironment.getApplication(), draft, Runnable::run, completed::add);
                Result result = completed.poll(5, TimeUnit.SECONDS);
                assertEquals(row[3], result.field);
                assertFalse(result.reason.contains("secret"));
                if (result.field == Field.PORT)
                    assertEquals("Enter a port between 1 and 65535", result.reason);
            }
        }
    }
    @Test public void signInAndFolderFailuresAreDistinct() throws Exception
    {
        try (MockWebServer server = new MockWebServer())
        {
            server.enqueue(new MockResponse().setResponseCode(401).setBody("SECRET_CANARY"));
            server.enqueue(new MockResponse().setResponseCode(404).setBody("SECRET_CANARY"));
            server.start();
            for (Field expected : new Field[] {Field.SIGN_IN, Field.FOLDER})
                try (Draft draft = new Draft(Type.WEBDAV, server.getHostName(), server.getPort(), "/Films", "", null))
                {
                    ArrayBlockingQueue<Result> completed = new ArrayBlockingQueue<>(1);
                    DraftConnectionTest.start(RuntimeEnvironment.getApplication(), draft, Runnable::run,
                                              completed::add);
                    Result result = completed.poll(5, TimeUnit.SECONDS);
                    assertEquals(expected, result.field);
                    assertFalse(result.reason.contains("CANARY"));
                }
        }
    }
    @Test public void silentServerHasOneBoundedResultAndCancellationCanStartAnotherProbe() throws Exception
    {
        try (MockWebServer server = new MockWebServer())
        {
            server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));
            server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));
            server.start();
            try (Draft draft = new Draft(Type.WEBDAV, server.getHostName(), server.getPort(), "/Films", "", null))
            {
                ArrayBlockingQueue<Result> completed = new ArrayBlockingQueue<>(4);
                DraftConnectionTest.start(RuntimeEnvironment.getApplication(), draft, Runnable::run, completed::add,
                                          200);
                Result timeout = completed.poll(5, TimeUnit.SECONDS);
                assertEquals("Connection timed out", timeout.reason);
                DraftConnectionTest.Job second = DraftConnectionTest.start(RuntimeEnvironment.getApplication(), draft,
                                                                           Runnable::run, completed::add);
                second.close();
                Result stopped = completed.poll(5, TimeUnit.SECONDS);
                assertTrue(stopped.cancelled);
                assertFalse(stopped.succeeded());
                assertTrue(completed.poll(250, TimeUnit.MILLISECONDS) == null);
            }
        }
    }
    @Test public void xmlCannotExpandEntitiesOrCountAnotherSourceOrADuplicate() throws Exception
    {
        URI root = URI.create("http://example.test/Films");
        for (String bad : new String[] {
                 "<!DOCTYPE a [<!ENTITY x SYSTEM 'file:///private'>]><d:multistatus xmlns:d='DAV:'>&x;</d:multistatus>",
                 "<d:multistatus xmlns:d='DAV:'>" + row("http://other.test/Films/", true) + "</d:multistatus>",
                 "<d:multistatus xmlns:d='DAV:'>" + row("/Films/", true) + row("/Films/", true) + "</d:multistatus>"})
            assertThrows(Exception.class,
                         () -> DraftConnectionTest.parseWebdav(bad.getBytes(StandardCharsets.UTF_8), root));
    }
    @Test public void untrustedHttpsCertificateIsReportedWithoutSendingSignIn() throws Exception
    {
        okhttp3.tls.HeldCertificate certificate = new okhttp3.tls.HeldCertificate.Builder()
                                                      .commonName("localhost")
                                                      .addSubjectAlternativeName("localhost")
                                                      .build();
        okhttp3.tls.HandshakeCertificates tls =
            new okhttp3.tls.HandshakeCertificates.Builder().heldCertificate(certificate).build();
        try (MockWebServer server = new MockWebServer())
        {
            server.useHttps(tls.sslSocketFactory(), false);
            server.enqueue(new MockResponse().setResponseCode(207));
            server.start();
            try (Draft draft =
                     new Draft(Type.WEBDAVS, "localhost", server.getPort(), "/Films", "viewer", new char[] {'x'}))
            {
                ArrayBlockingQueue<Result> completed = new ArrayBlockingQueue<>(1);
                DraftConnectionTest.start(RuntimeEnvironment.getApplication(), draft, Runnable::run, completed::add);
                Result value = completed.poll(5, TimeUnit.SECONDS);
                assertEquals(Field.CERTIFICATE, value.field);
                assertEquals(0, server.getRequestCount());
            }
        }
    }
}
