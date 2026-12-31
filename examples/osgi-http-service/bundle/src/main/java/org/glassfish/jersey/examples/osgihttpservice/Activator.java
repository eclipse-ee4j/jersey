/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2010, 2020 Oracle and/or its affiliates. All rights reserved.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Distribution License v. 1.0, which is available at
 * http://www.eclipse.org/org/documents/edl-v10.php.
 *
 * SPDX-License-Identifier: BSD-3-Clause
 */

package org.glassfish.jersey.examples.osgihttpservice;

import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;

import java.lang.System.Logger;
import java.util.Collections;
import java.util.Dictionary;
import java.util.Hashtable;

import org.glassfish.jersey.servlet.ServletContainer;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventAdmin;

import static java.lang.System.Logger.Level.INFO;
import static java.lang.System.Logger.Level.WARNING;

public class Activator implements BundleActivator {
    private static final Logger LOG = System.getLogger(Activator.class.getName());

    private ServiceRegistration<Servlet> registration;

    @Override
    public void start(BundleContext context) {
        Dictionary<String, Object> props = new Hashtable<>();
        props.put("osgi.http.whiteboard.servlet.pattern", "/jersey-http-service/*");
        props.put("servlet.init.jakarta.ws.rs.Application", JerseyApplication.class.getName());

        DeployedServlet servlet = new DeployedServlet();
        registration = context.registerService(Servlet.class, servlet, props);
        LOG.log(INFO, "Servlet registered: {0}", servlet);
        sendAdminEvent(context);
    }

    @Override
    public void stop(BundleContext context) {
        registration.unregister();
        LOG.log(INFO, "Bundle stopped.");
    }

    private static class DeployedServlet extends ServletContainer {

        private static final long serialVersionUID = 1L;
    }

    private static void sendAdminEvent(BundleContext context) {
        ServiceReference<EventAdmin> ref = context.getServiceReference(EventAdmin.class);
        if (ref == null) {
            LOG.log(WARNING, "Event NOT sent.");
            return;
        }
        context.getService(ref).sendEvent(new Event("jersey/test/DEPLOYED",
            Collections.singletonMap("context-path", "/")));
        context.ungetService(ref);
        LOG.log(INFO, "Event sent.");
    }
}
