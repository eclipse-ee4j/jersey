/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2010, 2018 Oracle and/or its affiliates. All rights reserved.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Distribution License v. 1.0, which is available at
 * http://www.eclipse.org/org/documents/edl-v10.php.
 *
 * SPDX-License-Identifier: BSD-3-Clause
 */

package org.glassfish.jersey.examples.osgihttpservice.test;

import jakarta.servlet.Servlet;
import jakarta.servlet.ServletRegistration;

import java.lang.System.Logger;
import java.util.List;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.grizzly.servlet.WebappContext;
import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.wiring.BundleWiring;
import org.osgi.util.tracker.ServiceTracker;

import static java.lang.System.Logger.Level.INFO;

@RunWith(PaxExam.class)
public class GrizzlyHttpServiceFelixTest extends AbstractHttpServiceTest {
    private static final Logger LOG = System.getLogger(GrizzlyHttpServiceFelixTest.class.getName());

    @Override
    public ServiceTracker<Servlet, HttpServer> startServer(BundleContext ctx) throws Exception {
        LOG.log(INFO, "Starting server");
        return new ServiceTracker<Servlet, HttpServer>(ctx, Servlet.class, null) {
            @Override
            public HttpServer addingService(ServiceReference<Servlet> ref) {
                Object pattern = ref.getProperty("osgi.http.whiteboard.servlet.pattern");
                if (pattern == null) {
                    return null;
                }
                try {
                    Servlet servlet = ctx.getService(ref);
                    WebappContext webappContext = new WebappContext("grizzly-whiteboard", "/");
                    ServletRegistration reg = webappContext.addServlet("jersey-servlet", servlet);
                    reg.addMapping(pattern.toString());
                    for (String key : ref.getPropertyKeys()) {
                        if (key.startsWith("servlet.init.")) {
                            reg.setInitParameter(
                                    key.substring("servlet.init.".length()),
                                    String.valueOf(ref.getProperty(key)));
                        }
                    }
                    HttpServer server = HttpServer.createSimpleServer("0.0.0.0", port);
                    ClassLoader oldCl = Thread.currentThread().getContextClassLoader();
                    try {
                        ClassLoader bundleCl = ref.getBundle().adapt(BundleWiring.class).getClassLoader();
                        Thread.currentThread().setContextClassLoader(bundleCl);
                        webappContext.deploy(server);
                        // calls Activator's DeployedServlet.init() -> sends "jersey/test/DEPLOYED"!
                        server.start();
                        LOG.log(INFO, "Grizzly started on port " + port);
                        return server;
                    } finally {
                        Thread.currentThread().setContextClassLoader(oldCl);
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void removedService(ServiceReference<Servlet> ref, HttpServer server) {
                if (server != null) {
                    server.shutdownNow();
                }
                ctx.ungetService(ref);
            }
        };
    }

    @Override
    public List<Option> httpServiceProviderOptions() {
        return grizzlyOptions();
    }
}
