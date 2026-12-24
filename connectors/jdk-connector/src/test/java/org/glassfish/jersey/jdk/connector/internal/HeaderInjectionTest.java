/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v. 2.0, which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the
 * Eclipse Public License v. 2.0 are satisfied: GNU General Public License,
 * version 2 with the GNU Classpath Exception, which is available at
 * https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 */

package org.glassfish.jersey.jdk.connector.internal;

import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Application;
import jakarta.ws.rs.core.Response;

import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.jdk.connector.JdkConnectorProvider;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.test.JerseyTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class HeaderInjectionTest extends JerseyTest {

    @Path("echo")
    public static class EchoResource {
        @GET
        public Response get() {
            return Response.ok("echo").build();
        }
    }

    @Override
    protected Application configure() {
        return new ResourceConfig(EchoResource.class);
    }

    @Override
    protected void configureClient(ClientConfig config) {
        config.connectorProvider(new JdkConnectorProvider());
    }

    @Test
    public void testHeaderValueWithCrLfIsRejected() {
        HttpRequest request = HttpRequest.createBodyless("GET", URI.create("http://localhost/echo"));
        request.getHeaders().put("X-Trace", Collections.singletonList(
                "a\r\nX-Injected: 1\r\nContent-Length: 0\r\n\r\nGET /admin HTTP/1.1\r\nHost: localhost"));

        assertThrows(IllegalArgumentException.class, () -> HttpRequestEncoder.encodeHeader(request));
    }

    @Test
    public void testHeaderNameWithCrLfIsRejected() {
        HttpRequest request = HttpRequest.createBodyless("GET", URI.create("http://localhost/echo"));
        request.getHeaders().put("X-Trace\r\nX-Injected: 1", Collections.singletonList("a"));

        assertThrows(IllegalArgumentException.class, () -> HttpRequestEncoder.encodeHeader(request));
    }

    @Test
    public void testPlainHeaderIsEncoded() {
        HttpRequest request = HttpRequest.createBodyless("GET", URI.create("http://localhost/echo"));
        request.getHeaders().put("X-Trace", Collections.singletonList("a"));

        ByteBuffer encoded = HttpRequestEncoder.encodeHeader(request);
        byte[] bytes = new byte[encoded.remaining()];
        encoded.get(bytes);

        assertEquals("GET /echo HTTP/1.1\r\nX-Trace: a\r\n\r\n", new String(bytes, StandardCharsets.ISO_8859_1));
    }

    @Test
    @Timeout(30)
    public void testRequestWithInjectedHeaderFails() {
        ProcessingException e = assertThrows(ProcessingException.class, () -> target("echo").request()
                .header("X-Trace", "a\r\nX-Injected: 1")
                .get());

        assertInstanceOf(IllegalArgumentException.class, e.getCause());
    }
}
