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

package org.glassfish.jersey.server;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Request;
import jakarta.ws.rs.core.UriInfo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Since Jakarta REST 5.0 {@link Context @Context} is a qualifier. Make sure it does not narrow the injection of
 * Jersey-provided instances, regardless of whether it is used alone or together with {@link Inject @Inject}.
 */
public class ContextQualifierInjectionTest {

    @Path("/")
    public static class Resource {
        @Context
        UriInfo contextField;

        @Inject
        @Context
        UriInfo injectContextField;

        @Context
        @Inject
        Request contextInjectField;

        private final HttpHeaders constructorHeaders;

        @Inject
        public Resource(@Context HttpHeaders headers) {
            this.constructorHeaders = headers;
        }

        @GET
        public String get() {
            return (contextField != null)
                    + "/" + (injectContextField != null)
                    + "/" + (contextInjectField != null)
                    + "/" + (constructorHeaders != null);
        }
    }

    @Test
    public void testContextQualifierDoesNotNarrowInjection() throws Exception {
        final ApplicationHandler handler = new ApplicationHandler(new ResourceConfig(Resource.class));
        final ContainerResponse response = handler.apply(RequestContextBuilder.from("/", "GET").build()).get();

        assertEquals(200, response.getStatus(), String.valueOf(response.getEntity()));
        assertEquals("true/true/true/true", response.getEntity());
    }
}
