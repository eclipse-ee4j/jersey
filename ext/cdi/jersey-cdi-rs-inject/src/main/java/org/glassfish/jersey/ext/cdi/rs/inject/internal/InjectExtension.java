/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2021, 2025 Oracle and/or its affiliates. All rights reserved.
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

package org.glassfish.jersey.ext.cdi.rs.inject.internal;

import java.util.Set;

import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.spi.BeforeBeanDiscovery;
import jakarta.enterprise.inject.spi.Extension;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.ext.ParamConverterProvider;

import org.glassfish.jersey.ext.cdi1x.internal.CdiComponentProvider;

/**
 * <p>
 * Makes sure {@code @Inject} can be used instead of {@code @Context} for Jakarta REST types that Jersey can inject, but that
 * are not context types defined by the Jakarta REST specification: {@code ContainerRequestContext} and
 * {@code ParamConverterProvider}.
 * </p>
 * <p>
 * Since Jakarta REST 5.0, the CDI beans for the context types defined by the specification (e.g. {@code UriInfo} or
 * {@code Application}) are provided by {@code jersey-cdi1x}, and those for the Servlet types (e.g.
 * {@code HttpServletRequest}) by {@code jersey-cdi1x-servlet}.
 * </p>
 * <p>
 * Note that {@code ContextResolver} can be injected using {@code @Context}, but the Jakarta REST specification does not require
 * the implementation to be capable of doing so. Since {@code ContextResolver} is parametrized type, the injection using CDI's
 * {@code @Inject} is not supported. The {@code ContextResolver} can be obtained from {@code Providers}.
 * </p>
 */
public class InjectExtension implements Extension {

    private static final Set<Class<?>> INJECTABLES = Set.of(ContainerRequestContext.class, ParamConverterProvider.class);

    @SuppressWarnings("unused")
    private void beforeDiscoveryObserver(@Observes final BeforeBeanDiscovery beforeBeanDiscovery) {
        CdiComponentProvider.addHK2DepenendencyCheck(InjectExtension::isHK2Dependency);
    }

    private static boolean isHK2Dependency(final Class<?> clazz) {
        return INJECTABLES.contains(clazz);
    }
}
