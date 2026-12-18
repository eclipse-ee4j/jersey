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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.Application;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.UriInfo;

/**
 * Producer method with Jakarta REST and Servlet context types as parameters. These are injection points that Jersey does
 * not see when processing injection targets, so the beans for these types must always be registered.
 */
@ApplicationScoped
public class ContextParametersProducer {

    @Produces
    ContextParameters produce(UriInfo uriInfo,
                              @Context HttpHeaders headers,
                              @Context HttpServletRequest request,
                              @Context ServletContext servletContext,
                              @Context Application application) {
        return new ContextParameters(uriInfo, headers, request, servletContext, application);
    }
}
