/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation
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

package org.glassfish.jersey.tests.e2e.server.mvc;

import java.io.InputStream;
import java.util.Properties;

import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Application;

import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.mvc.MvcFeature;
import org.glassfish.jersey.server.mvc.Template;
import org.glassfish.jersey.test.JerseyTest;
import org.glassfish.jersey.tests.e2e.server.mvc.provider.TestViewProcessor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests that a percent-encoded separator or dot-segment in the implicit view path parameter cannot move the resolved
 * template outside the resolving class directory.
 */
public class ImplicitTemplatePathTraversalTest extends JerseyTest {

    private static final String BASE = "/org/glassfish/jersey/tests/e2e/server/mvc/ImplicitTemplatePathTraversalTest/";

    @Override
    protected Application configure() {
        return new ResourceConfig(ImplicitTraversalResource.class)
                .register(MvcFeature.class)
                .register(TestViewProcessor.class);
    }

    @Template
    @Path("/implicit-traversal")
    public static class ImplicitTraversalResource {

        public String toString() {
            return "ImplicitTraversalTemplate";
        }
    }

    private String resolvedTemplatePath(final String segment) throws Exception {
        final Properties properties = new Properties();
        properties.load(target("implicit-traversal").path(segment).request().get(InputStream.class));
        return properties.getProperty("path");
    }

    @Test
    public void testTemplateName() throws Exception {
        assertEquals(BASE + "ImplicitTraversalResource/index.testp", resolvedTemplatePath("index"));
    }

    @Test
    public void testEncodedAbsolutePath() throws Exception {
        assertEquals(BASE + "ImplicitTraversalResource/index.testp",
                resolvedTemplatePath("%2Forg%2Fglassfish%2Fjersey%2Ftests%2Fe2e%2Fserver%2Fmvc"
                        + "%2FImplicitTemplatePathTraversalTest%2Fsecret%2Findex"));
    }

    @Test
    public void testEncodedDotSegment() throws Exception {
        assertEquals(BASE + "ImplicitTraversalResource/index.testp", resolvedTemplatePath("..%2Fsecret%2Findex"));
    }
}
