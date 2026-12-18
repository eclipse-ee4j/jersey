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

package org.glassfish.jersey.ext.cdi1x.internal;

import java.lang.reflect.Type;
import java.util.Set;

import jakarta.ws.rs.container.ResourceContext;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Application;
import jakarta.ws.rs.core.Configuration;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Request;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.Providers;
import jakarta.ws.rs.sse.Sse;

/**
 * The Jakarta REST context types that the implementation provides as CDI beans on the server.
 * <p>
 * Since Jakarta REST 5.0, the beans for {@link #TYPES} must be resolvable with both the {@code @Default} and the
 * {@code @Context} qualifier, so {@code @Inject UriInfo} and {@code @Inject @Context UriInfo} resolve to the same object.
 * {@link Application} is different: {@code @Inject @Context Application} resolves to the deployed {@code Application},
 * while a {@code @Default} bean is only provided if the application defines no bean of that type.
 */
final class RestContextTypes {

    /**
     * The context types with both a {@code @Default} and a {@code @Context} bean, i.e. all except {@link Application}.
     */
    static final Set<Class<?>> TYPES = Set.of(
            Configuration.class,
            HttpHeaders.class,
            Providers.class,
            Request.class,
            ResourceContext.class,
            ResourceInfo.class,
            SecurityContext.class,
            Sse.class,
            UriInfo.class);

    private RestContextTypes() {
    }

    /**
     * Whether the type is a Jakarta REST context type, including {@link Application}.
     *
     * @param type type to check.
     * @return {@code true} for a context type.
     */
    static boolean isContextType(final Type type) {
        return type == Application.class || (type instanceof Class && TYPES.contains(type));
    }
}
