/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2010, 2021 Oracle and/or its affiliates. All rights reserved.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Distribution License v. 1.0, which is available at
 * http://www.eclipse.org/org/documents/edl-v10.php.
 *
 * SPDX-License-Identifier: BSD-3-Clause
 */

package org.glassfish.jersey.examples.osgihttpservice.test;

import jakarta.servlet.Servlet;

import java.util.List;

import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

@RunWith(PaxExam.class)
public class JettyHttpServiceFelixTest extends AbstractHttpServiceTest {

    @Override
    public ServiceTracker<Servlet, ?> startServer(BundleContext ctx) throws Exception {
        // PAX Whiteboard does the job here.
        return null;
    }

    @Override
    public List<Option> httpServiceProviderOptions() {
        return jettyOptions();
    }
}

