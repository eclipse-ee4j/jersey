/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2010, 2022 Oracle and/or its affiliates. All rights reserved.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Distribution License v. 1.0, which is available at
 * http://www.eclipse.org/org/documents/edl-v10.php.
 *
 * SPDX-License-Identifier: BSD-3-Clause
 */

package org.glassfish.jersey.examples.osgihttpservice.test;

import jakarta.servlet.Servlet;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

import java.net.URI;
import java.security.AccessController;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.glassfish.jersey.internal.util.PropertiesHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.BundleException;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventConstants;
import org.osgi.service.event.EventHandler;
import org.osgi.util.tracker.ServiceTracker;

import static org.junit.Assert.assertEquals;
import static org.ops4j.pax.exam.CoreOptions.junitBundles;
import static org.ops4j.pax.exam.CoreOptions.mavenBundle;
import static org.ops4j.pax.exam.CoreOptions.options;
import static org.ops4j.pax.exam.CoreOptions.systemPackage;
import static org.ops4j.pax.exam.CoreOptions.systemProperty;
import static org.ops4j.pax.exam.CoreOptions.vmOption;

/**
 * @author Jakub Podlesak
 */
public abstract class AbstractHttpServiceTest {

    /** maximum waiting time for runtime initialization and Jersey deployment */
    public static final long MAX_WAITING_SECONDS = 10L;

    protected static final int port = getProperty("jersey.config.test.container.port", 8080);
    private static final String CONTEXT = "/jersey-http-service";
    private static final URI baseUri = UriBuilder.fromUri("http://localhost").port(port).path(CONTEXT).build();
    private static final String BundleLocationProperty = "jersey.bundle.location";
    private static final String JAXRS_RUNTIME_DELEGATE_PROPERTY = "jakarta.ws.rs.ext.RuntimeDelegate";
    private static final String JAXRS_CLIENT_BUILDER = "jakarta.ws.rs.client.ClientBuilder";

    private static final Logger LOGGER = Logger.getLogger(AbstractHttpServiceTest.class.getName());


    @javax.inject.Inject
    private BundleContext bundleContext;

    private ServiceTracker<Servlet, ?> serverTracker;
    private Client client;

    public abstract List<Option> httpServiceProviderOptions();

    public abstract ServiceTracker<Servlet, ?> startServer(BundleContext ctx) throws Exception;

    public List<Option> genericOsgiOptions() {
        final String bundleLocation = mavenBundle()
                .groupId("org.glassfish.jersey.examples.osgi-http-service")
                .artifactId("bundle")
                .versionAsInProject().getURL().toString();

        List<Option> options = Arrays.asList(options(
                systemProperty("org.osgi.service.http.port").value(String.valueOf(port)),
                systemProperty(BundleLocationProperty).value(bundleLocation),
                systemProperty("jersey.config.test.container.port").value(String.valueOf(port)),
                systemProperty("org.osgi.framework.system.packages.extra").value("jakarta.annotation"),
                systemProperty(JAXRS_RUNTIME_DELEGATE_PROPERTY).value("org.glassfish.jersey.internal.RuntimeDelegateImpl"),
                systemProperty(JAXRS_CLIENT_BUILDER).value("org.glassfish.jersey.client.JerseyClientBuilder"),

                vmOption("--add-opens=java.base/java.net=ALL-UNNAMED"),

                systemProperty("org.ops4j.pax.logging.DefaultServiceLog.level").value("INFO"),

                mavenBundle().groupId("jakarta.activation").artifactId("jakarta.activation-api").versionAsInProject(),
                mavenBundle().groupId("jakarta.annotation").artifactId("jakarta.annotation-api").versionAsInProject(),
                mavenBundle().groupId("jakarta.inject").artifactId("jakarta.inject-api").versionAsInProject(),
                mavenBundle().groupId("jakarta.servlet").artifactId("jakarta.servlet-api").versionAsInProject(),
                mavenBundle().groupId("jakarta.validation").artifactId("jakarta.validation-api").versionAsInProject(),
                mavenBundle().groupId("jakarta.ws.rs").artifactId("jakarta.ws.rs-api").versionAsInProject(),
                mavenBundle().groupId("jakarta.xml.bind").artifactId("jakarta.xml.bind-api").versionAsInProject(),

                mavenBundle("org.ops4j.pax.url", "pax-url-mvn").versionAsInProject(),

                junitBundles(),

                mavenBundle().groupId("org.glassfish.hk2").artifactId("hk2-api").versionAsInProject(),
                mavenBundle().groupId("org.glassfish.hk2").artifactId("osgi-resource-locator").versionAsInProject(),
                mavenBundle().groupId("org.glassfish.hk2").artifactId("hk2-locator").versionAsInProject(),
                mavenBundle().groupId("org.glassfish.hk2").artifactId("hk2-utils").versionAsInProject(),
                mavenBundle().groupId("org.glassfish.hk2.external").artifactId("aopalliance-repackaged").versionAsInProject(),
                mavenBundle().groupId("org.javassist").artifactId("javassist").versionAsInProject(),

                mavenBundle().groupId("com.sun.xml.bind").artifactId("jaxb-osgi").versionAsInProject().versionAsInProject(),
                systemPackage("com.sun.source.tree"),
                systemPackage("com.sun.source.util"),

                mavenBundle().groupId("org.glassfish.jersey.core").artifactId("jersey-common").versionAsInProject(),
                mavenBundle().groupId("org.glassfish.jersey.core").artifactId("jersey-server").versionAsInProject(),
                mavenBundle().groupId("org.glassfish.jersey.core").artifactId("jersey-client").versionAsInProject(),
                mavenBundle().groupId("org.glassfish.jersey.containers").artifactId("jersey-container-servlet")
                    .versionAsInProject(),
                mavenBundle().groupId("org.glassfish.jersey.inject").artifactId("jersey-hk2").versionAsInProject(),

                mavenBundle().groupId("org.apache.felix").artifactId("org.apache.felix.eventadmin").versionAsInProject(),

                mavenBundle("org.apache.felix", "org.apache.felix.configadmin").versionAsInProject(),

                mavenBundle().groupId("org.ow2.asm").artifactId("asm").versionAsInProject(),
                mavenBundle().groupId("org.ow2.asm").artifactId("asm-tree").versionAsInProject(),
                mavenBundle().groupId("org.ow2.asm").artifactId("asm-commons").versionAsInProject(),
                mavenBundle().groupId("org.ow2.asm").artifactId("asm-analysis").versionAsInProject(),
                mavenBundle().groupId("org.ow2.asm").artifactId("asm-util").versionAsInProject(),
                mavenBundle().groupId("org.apache.aries.spifly").artifactId("org.apache.aries.spifly.dynamic.bundle")
                    .versionAsInProject(),
                mavenBundle().groupId("org.slf4j").artifactId("slf4j-jdk14").versionAsInProject(),
                mavenBundle().groupId("org.slf4j").artifactId("slf4j-api").versionAsInProject()

            ));

        final String localRepository = AccessController.doPrivileged(PropertiesHelper.getSystemProperty("localRepository"));
        if (localRepository != null) {
            options = new ArrayList<>(options);
            options.add(systemProperty("org.ops4j.pax.url.mvn.localRepository").value(localRepository));
        }

        return options;
    }

    public List<Option> grizzlyOptions() {
        return Arrays.asList(options(
            mavenBundle("org.glassfish.grizzly", "grizzly-framework").versionAsInProject(),
            mavenBundle("org.glassfish.grizzly", "grizzly-http").versionAsInProject(),
            mavenBundle("org.glassfish.grizzly", "grizzly-http-server").versionAsInProject(),
            mavenBundle("org.glassfish.grizzly", "grizzly-http-servlet").versionAsInProject(),
            mavenBundle("org.glassfish.jersey.containers", "jersey-container-grizzly2-http").versionAsInProject(),
            mavenBundle("org.glassfish.jersey.containers", "jersey-container-grizzly2-servlet").versionAsInProject()
        ));
    }

    public List<Option> jettyOptions() {
        return Arrays.asList(options(
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-jetty-bundle").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-tomcat-common").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-extender-war").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-api").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-spi").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-extender-whiteboard").versionAsInProject()
        ));
    }

    private static class WebEventHandler implements EventHandler {
        /** Latch for blocking the testing thread until the runtime is ready and Jersey deployed */
        private final CountDownLatch countDownLatch = new CountDownLatch(1);

        @Override
        public void handleEvent(Event event) {
            LOGGER.log(Level.INFO, "Event received: " + event);
            countDownLatch.countDown();
        }

        void waitForStartup() throws Exception {
            LOGGER.info("Waiting for deployment events with timeout " + MAX_WAITING_SECONDS + " seconds...");
            if (!countDownLatch.await(MAX_WAITING_SECONDS, TimeUnit.SECONDS)) {
                throw new TimeoutException(
                    "Deployemnt events did not arrive in " + MAX_WAITING_SECONDS + " seconds. Waiting timed out.");
            }
            LOGGER.info("Deployment events successfuly detected!");
        }

        static WebEventHandler register(BundleContext bundleContext) {
            LOGGER.fine("Registering event handler for deployment events");
            Dictionary<String, String[]> dictionary = new Hashtable<>();
            dictionary.put(EventConstants.EVENT_TOPIC, new String[] {"jersey/test/DEPLOYED"});
            WebEventHandler eventHandler = new WebEventHandler();
            bundleContext.registerService(EventHandler.class, eventHandler, dictionary);
            return eventHandler;
        }
    }

    @Configuration
    public Option[] configuration() {
        final List<Option> options = new LinkedList<>();

        options.addAll(genericOsgiOptions());
        options.addAll(httpServiceProviderOptions());

        return options.toArray(new Option[options.size()]);
    }

    @Before
    public void beforeEach() throws Exception {
        WebEventHandler eventHandler = WebEventHandler.register(bundleContext);

        // log the list of bundles and result of the attempt to start
        StringBuilder sb = new StringBuilder();
        sb.append("-- Bundle list -- \n");
        for (Bundle b : bundleContext.getBundles()) {
            sb.append(String.format("%1$5s", "[" + b.getBundleId() + "]")).append(" ")
                    .append(String.format("%1$-70s", b.getSymbolicName())).append(" | ")
                    .append(String.format("%1$-20s", b.getVersion())).append(" |");
            try {
                b.start();
                sb.append(" STARTED  | ");
            } catch (BundleException e) {
                sb.append(" *FAILED* | ").append(e.getMessage());
            }
            sb.append(b.getLocation()).append("\n");
        }
        sb.append("-- \n\n");
        LOGGER.info(sb.toString());

        // start the example bundle
        bundleContext.installBundle(System.getProperty(BundleLocationProperty)).start();
        serverTracker = startServer(bundleContext);
        LOGGER.log(Level.INFO, "Test class: " + this.getClass().getName());
        LOGGER.log(Level.INFO, "Server tracker: " + serverTracker);
        if (serverTracker != null) {
            serverTracker.open();
        }
        eventHandler.waitForStartup();
        client = ClientBuilder.newClient();
        LOGGER.info("Client is ready: " + client);
    }

    @After
    public void close() {
        if (client != null) {
            client.close();
        }
        if (serverTracker != null) {
            serverTracker.close();
        }
    }

    @Test
    public void defaultHttpServiceTestMethod() throws Exception {
        final WebTarget target = client.target(baseUri).path("status");
        final Invocation invocation = target.request().buildGet();
        long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(MAX_WAITING_SECONDS);
        while (System.currentTimeMillis() < deadline) {
            try (Response response = invocation.invoke()) {
                if (response.getStatus() != 404) {
                    break;
                }
            } catch (Exception ignored) {
                LOGGER.log(Level.INFO, "Ignoring exception: " + ignored);
            }
            Thread.sleep(100);
        }
        String result = invocation.invoke().readEntity(String.class);
        assertEquals("active", result);
    }

    private static int getProperty(final String varName, int defaultValue) {
        if (varName == null) {
            return defaultValue;
        }
        String varValue = AccessController.doPrivileged(PropertiesHelper.getSystemProperty(varName));
        if (varValue != null) {
            try {
                return Integer.parseInt(varValue);
            } catch (NumberFormatException e) {
                // will return default value below
            }
        }
        return defaultValue;
    }

    private Dictionary<String, String[]> getHandlerServiceProperties(String... topics) {
        Dictionary<String, String[]> result = new Hashtable<>();
        result.put(EventConstants.EVENT_TOPIC, topics);
        return result;
    }
}
