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

package org.glassfish.jersey.tests.cdi.inject;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.Application;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.UriInfo;

/**
 * Context objects passed to a CDI producer method as parameters. Not a bean itself, as it has no no-arg constructor.
 */
public final class ContextParameters {

    private final UriInfo uriInfo;
    private final HttpHeaders headers;
    private final HttpServletRequest request;
    private final ServletContext servletContext;
    private final Application application;

    ContextParameters(UriInfo uriInfo, HttpHeaders headers, HttpServletRequest request, ServletContext servletContext,
                      Application application) {
        this.uriInfo = uriInfo;
        this.headers = headers;
        this.request = request;
        this.servletContext = servletContext;
        this.application = application;
    }

    boolean check(StringBuilder sb) {
        boolean injected = true;
        if (uriInfo == null || !uriInfo.getPath().startsWith("servlet")) {
            sb.append("Producer parameter UriInfo is null or has an unexpected path.");
            injected = false;
        }
        injected &= InjectionChecker.checkHttpHeaders(headers, sb);
        injected &= InjectionChecker.checkHttpServletRequest(request, sb);
        injected &= InjectionChecker.checkServletContext(servletContext, sb);
        // The deployed Application (which may wrap the ServletApplication)
        if (application == null || !application.getClasses().contains(ServletResource.class)) {
            sb.append("Producer parameter Application is not the deployed application: ").append(application).append('.');
            injected = false;
        }
        return injected;
    }
}
