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

package org.glassfish.jersey.tests.cdi.inject;

import jakarta.enterprise.inject.Any;
import jakarta.inject.Inject;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;

public class ServletInject {
    @Inject
    @Any
    protected HttpServletRequest injectHttpServletRequest;

    @Inject
    @Any
    protected HttpServletResponse injectHttpServletResponse;

    @Inject
    @Any
    protected ServletConfig injectServletConfig;

    @Inject
    @Any
    protected ServletContext injectServletContext;

    // Since Jakarta REST 5.0, @Context is a CDI qualifier that selects the instances managed by the implementation
    @Inject
    @Context
    protected HttpServletRequest contextHttpServletRequest;

    @Inject
    @Context
    protected HttpServletResponse contextHttpServletResponse;

    @Inject
    @Context
    protected ServletConfig contextServletConfig;

    @Inject
    @Context
    protected ServletContext contextServletContext;

    // Produced by a producer method with context types as parameters
    @Inject
    protected ContextParameters contextParameters;

    public boolean check(StringBuilder sb) {
        boolean injected = true;
        injected &= InjectionChecker.checkHttpServletRequest(injectHttpServletRequest, sb);
        injected &= InjectionChecker.checkHttpServletResponse(injectHttpServletResponse, sb);
        injected &= InjectionChecker.checkServletConfig(injectServletConfig, sb);
        injected &= InjectionChecker.checkServletContext(injectServletContext, sb);
        injected &= InjectionChecker.checkHttpServletRequest(contextHttpServletRequest, sb);
        injected &= InjectionChecker.checkHttpServletResponse(contextHttpServletResponse, sb);
        injected &= InjectionChecker.checkServletConfig(contextServletConfig, sb);
        injected &= InjectionChecker.checkServletContext(contextServletContext, sb);
        injected &= contextParameters.check(sb);
        return injected;
    }

    public Response check() {
        StringBuilder sb = new StringBuilder();
        if (check(sb)) {
            return Response.ok().entity("All injected").build();
        } else {
            return Response.status(Response.Status.EXPECTATION_FAILED).entity(sb.toString()).build();
        }
    }
}
