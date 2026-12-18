/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2022 Oracle and/or its affiliates. All rights reserved.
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

package org.glassfish.jersey.ext.cdi1x.inject.internal;

import jakarta.inject.Qualifier;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Jersey-specific qualifier for the CDI beans of the Servlet types ({@code HttpServletRequest}, {@code HttpServletResponse},
 * {@code ServletContext}, {@code ServletConfig} and {@code FilterConfig}) that Jersey provides, e.g.
 * <pre>
 * &#64;Inject
 * &#64;JerseyContext
 * HttpServletRequest httpServletRequest;
 * </pre>
 *
 * @since 2.38
 * @deprecated Since Jakarta REST 5.0, {@link jakarta.ws.rs.core.Context @Context} is a CDI qualifier that selects the
 * instances managed by the Jakarta REST implementation. Use {@code @Inject @Context HttpServletRequest} instead. The beans
 * qualified with {@code @JerseyContext} are the same beans as those qualified with {@code @Context}.
 */
@Deprecated(since = "5.0")
@Qualifier
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE})
public @interface JerseyContext {
}
