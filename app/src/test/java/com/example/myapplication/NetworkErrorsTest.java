package com.example.myapplication;

import static org.junit.Assert.*;
import org.junit.Test;

public class NetworkErrorsTest {
    @Test public void distinguishesDnsTlsTimeoutConnectionAndResponseFormat() {
        assertEquals("DNS", NetworkErrors.code(new java.net.UnknownHostException()));
        assertEquals("HTTPS_TLS", NetworkErrors.code(new javax.net.ssl.SSLHandshakeException("fixture")));
        assertEquals("TIMEOUT", NetworkErrors.code(new java.net.SocketTimeoutException()));
        assertEquals("CONNECTION", NetworkErrors.code(new java.net.ConnectException()));
        assertEquals("RESPONSE_FORMAT", NetworkErrors.code(new com.google.gson.JsonSyntaxException("fixture")));
        assertEquals("NETWORK_IO", NetworkErrors.code(new java.io.EOFException()));
        assertEquals("UNEXPECTED", NetworkErrors.code(new IllegalArgumentException()));
    }
    @Test public void recognizesWrappedCertificateClockErrors() {
        javax.net.ssl.SSLHandshakeException ssl = new javax.net.ssl.SSLHandshakeException("fixture");
        ssl.initCause(new java.security.cert.CertificateExpiredException());
        assertEquals("CERTIFICATE_DATE", NetworkErrors.code(new java.io.IOException(ssl)));
        assertTrue(NetworkErrors.message(ssl).contains("ngày giờ"));
        assertEquals("DNS", NetworkErrors.code(new java.io.IOException(new java.net.UnknownHostException())));
    }
    @Test public void diagnosticsNeverEchoRawExceptionMessagesAndBoundCyclicCauses() {
        String secret = "password=fixture-secret Authorization=Bearer fixture-token";
        for (Throwable error : new Throwable[] {new java.net.UnknownHostException(secret), new com.google.gson.JsonSyntaxException(secret)}) {
            assertFalse(NetworkErrors.message(error).contains("fixture-secret"));
            assertFalse(NetworkErrors.message(error).contains("fixture-token"));
        }
        Throwable a=new Throwable(), b=new Throwable();a.initCause(b);b.initCause(a);
        assertEquals("UNEXPECTED", NetworkErrors.code(a));
    }
}
