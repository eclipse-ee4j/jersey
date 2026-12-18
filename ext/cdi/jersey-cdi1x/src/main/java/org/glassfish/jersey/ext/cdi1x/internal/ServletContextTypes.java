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

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.context.RequestScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.spi.AfterBeanDiscovery;
import jakarta.enterprise.util.AnnotationLiteral;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.Context;

import java.lang.annotation.Annotation;

import org.glassfish.jersey.ext.cdi1x.inject.internal.JerseyContext;
import org.glassfish.jersey.internal.util.ReflectionHelper;

/**
 * Registers CDI beans for the Servlet types that Jersey provides when it runs in a Servlet container:
 * {@code HttpServletRequest}, {@code HttpServletResponse}, {@code ServletContext}, {@code ServletConfig} and
 * {@code FilterConfig}.
 *
 * <p>
 * As required by Jakarta REST 5.0, the beans are qualified with {@link Context @Context}, so
 * {@code @Inject @Context HttpServletRequest} resolves to the request of the Jakarta REST application. They are not
 * qualified with {@code @Default}: other beans of these types exist, such as the built-in {@code HttpServletRequest} bean
 * of a Jakarta EE container, or any servlet class (a {@code ServletConfig}) in a bean archive. The beans are also qualified
 * with the deprecated {@link JerseyContext @JerseyContext}, for compatibility.
 *
 * <p>
 * The beans are always registered, so that they are available for any injection point, including producer, disposer and
 * observer method parameters and programmatic lookup.
 *
 * <p>
 * This class refers to the Servlet API, so it must only be loaded when {@link #isAvailable()} returns {@code true}.
 */
final class ServletContextTypes {

    private static final boolean JERSEY_SERVLET_AVAILABLE =
            ReflectionHelper.classForName("org.glassfish.jersey.servlet.WebConfig") != null;

    private ServletContextTypes() {
    }

    /**
     * Whether Jersey can run in a Servlet container, i.e. whether the Jersey Servlet container (and so the Servlet API)
     * is available. Does not load this class's Servlet API references.
     *
     * @return {@code true} if the Servlet beans can be registered.
     */
    static boolean isAvailable() {
        return JERSEY_SERVLET_AVAILABLE;
    }

    /**
     * Register the beans.
     *
     * @param afterBeanDiscovery event to register the beans with.
     * @param componentProvider  provider of the Jersey instances.
     */
    static void addBeans(final AfterBeanDiscovery afterBeanDiscovery, final CdiComponentProvider componentProvider) {
        // Request and response are request scoped (Jersey provides proxies, so CDI could also proxy them)
        addBean(afterBeanDiscovery, componentProvider, HttpServletRequest.class, RequestScoped.class);
        addBean(afterBeanDiscovery, componentProvider, HttpServletResponse.class, RequestScoped.class);

        // Dependent, so they are available outside a request, and may be null (e.g. no ServletConfig for a filter)
        addBean(afterBeanDiscovery, componentProvider, ServletContext.class, Dependent.class);
        addBean(afterBeanDiscovery, componentProvider, ServletConfig.class, Dependent.class);
        addBean(afterBeanDiscovery, componentProvider, FilterConfig.class, Dependent.class);
    }

    private static void addBean(final AfterBeanDiscovery afterBeanDiscovery,
                                final CdiComponentProvider componentProvider,
                                final Class<?> type,
                                final Class<? extends Annotation> scope) {

        afterBeanDiscovery.addBean()
                .id(ServletContextTypes.class.getName() + "#" + type.getName())
                .types(type, Object.class)
                .qualifiers(
                    Context.Literal.INSTANCE,
                    JerseyContextLiteral.INSTANCE,
                    Any.Literal.INSTANCE)
                .scope(scope)
                .produceWith(instance -> componentProvider.getJerseyInstance(type));
    }

    @SuppressWarnings("all")
    private static final class JerseyContextLiteral extends AnnotationLiteral<JerseyContext> implements JerseyContext {

        private static final long serialVersionUID = 1L;

        private static final JerseyContextLiteral INSTANCE = new JerseyContextLiteral();
    }
}
