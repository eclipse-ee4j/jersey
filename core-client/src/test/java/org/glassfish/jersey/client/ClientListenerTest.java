/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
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

package org.glassfish.jersey.client;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.ClientListener;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test for the {@link ClientListener} support as specified by
 * <a href="https://github.com/jakartaee/rest/pull/1344">Jakarta REST PR #1344</a>.
 *
 * @author Markus KARG
 */
public class ClientListenerTest {

    /**
     * Verify registering a {@link ClientListener} with
     * {@link ClientBuilder#listener(ClientListener)} returns the same builder instance.
     */
    @Test
    public void listenerReturnsBuilderTest() {
        ClientBuilder builder = ClientBuilder.newBuilder();
        ClientListener listener = new ClientListener() {
        };

        ClientBuilder returnedBuilder = builder.listener(listener);

        assertSame(builder, returnedBuilder, "listener did not return the updated client builder instance");
    }

    /**
     * Verify a {@link ClientListener} registered with
     * {@link ClientBuilder#listener(ClientListener)} is notified via
     * {@link ClientListener#closed(Client)} when the built {@link Client} is closed.
     */
    @Test
    public void closedCallbackInvokedOnClientCloseTest() {
        AtomicBoolean closedCalled = new AtomicBoolean(false);
        AtomicReference<Client> closedClient = new AtomicReference<>();
        ClientListener listener = new ClientListener() {
            @Override
            public void closed(Client client) {
                closedCalled.set(true);
                closedClient.set(client);
            }
        };

        Client client = ClientBuilder.newBuilder().listener(listener).build();
        assertNotNull(client, "could not create Client instance");

        client.close();

        assertTrue(closedCalled.get(), "ClientListener.closed was not called");
        assertSame(client, closedClient.get(), "ClientListener.closed did not receive the closed client instance");
    }

    /**
     * Verify {@link ClientListener#closed(Client)} is invoked exactly once even if
     * {@link Client#close()} is called multiple times.
     */
    @Test
    public void closedCallbackInvokedOnlyOnceTest() {
        AtomicInteger closedCount = new AtomicInteger();
        ClientListener listener = new ClientListener() {
            @Override
            public void closed(Client client) {
                closedCount.incrementAndGet();
            }
        };

        Client client = ClientBuilder.newBuilder().listener(listener).build();
        client.close();
        client.close();

        assertEquals(1, closedCount.get(), "ClientListener.closed must be called exactly once");
    }

    /**
     * Verify the registered listener is exposed via {@link JerseyClient#getListener()}.
     */
    @Test
    public void getListenerReturnsRegisteredListenerTest() {
        ClientListener listener = new ClientListener() {
        };

        Client client = ClientBuilder.newBuilder().listener(listener).build();

        assertSame(listener, ((JerseyClient) client).getListener(),
                "getListener did not return the registered listener");
        client.close();
    }

    /**
     * Verify that a listener registered on the builder after a client has been built does not
     * fire for that already-built client (the listener is snapshotted at build time), and that
     * registering another listener replaces the previous one for subsequently built clients.
     */
    @Test
    public void listenerRegisteredAfterBuildDoesNotAffectBuiltClientTest() {
        AtomicInteger firstListenerCount = new AtomicInteger();
        AtomicInteger secondListenerCount = new AtomicInteger();
        ClientListener firstListener = new ClientListener() {
            @Override
            public void closed(Client client) {
                firstListenerCount.incrementAndGet();
            }
        };
        ClientListener secondListener = new ClientListener() {
            @Override
            public void closed(Client client) {
                secondListenerCount.incrementAndGet();
            }
        };

        ClientBuilder builder = ClientBuilder.newBuilder();
        builder.listener(firstListener);
        Client firstClient = builder.build();

        builder.listener(secondListener);
        firstClient.close();

        assertEquals(1, firstListenerCount.get(), "first listener must fire once for the first client");
        assertEquals(0, secondListenerCount.get(), "listener registered after build() must not fire for the built client");

        builder.build().close();

        assertEquals(1, firstListenerCount.get(), "replaced listener must not fire for the second client");
        assertEquals(1, secondListenerCount.get(), "second listener must fire once for the second client");
    }

    /**
     * Verify that a throwing {@link ClientListener#closed(Client)} does not break
     * {@link Client#close()}: the client is still closed and close() does not throw.
     */
    @Test
    public void throwingListenerDoesNotBreakCloseTest() {
        ClientListener listener = new ClientListener() {
            @Override
            public void closed(Client client) {
                throw new RuntimeException("listener failure");
            }
        };

        JerseyClient client = (JerseyClient) ClientBuilder.newBuilder().listener(listener).build();

        assertDoesNotThrow(client::close, "Client.close() must not throw even if the listener throws");
        assertTrue(client.isClosed(), "client must be closed even if the listener throws");
    }
}
