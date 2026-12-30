/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2010, 2023 Oracle and/or its affiliates. All rights reserved.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Distribution License v. 1.0, which is available at
 * http://www.eclipse.org/org/documents/edl-v10.php.
 *
 * SPDX-License-Identifier: BSD-3-Clause
 */

package org.glassfish.jersey.examples.helloworld.test;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.AccessController;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Dictionary;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.inject.Inject;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriBuilder;

import org.glassfish.jersey.internal.util.JdkVersion;
import org.glassfish.jersey.internal.util.PropertiesHelper;
import org.junit.After;
import org.junit.Before;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.BundleException;
import org.osgi.framework.ServiceReference;
import org.osgi.service.condpermadmin.ConditionalPermissionAdmin;
import org.osgi.service.condpermadmin.ConditionalPermissionInfo;
import org.osgi.service.condpermadmin.ConditionalPermissionUpdate;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventConstants;
import org.osgi.service.event.EventHandler;

import static org.junit.Assert.assertNotNull;
import static org.ops4j.pax.exam.CoreOptions.junitBundles;
import static org.ops4j.pax.exam.CoreOptions.mavenBundle;
import static org.ops4j.pax.exam.CoreOptions.options;
import static org.ops4j.pax.exam.CoreOptions.systemPackage;
import static org.ops4j.pax.exam.CoreOptions.systemProperty;
import static org.ops4j.pax.exam.CoreOptions.vmOption;

/**
 * @author Jakub Podlesak
 * @author Adam Lindenthal
 */
public abstract class AbstractWebAppTest {

    /** maximum waiting time for runtime initialization and Jersey deployment */
    public static final long MAX_WAITING_SECONDS = 10L;
    private static final int port = getProperty("jersey.config.test.container.port", 8080);
    private static final String runtimePolicy = AccessController.doPrivileged(
            PropertiesHelper.getSystemProperty("runtime.policy"));
    private static final String felixPolicy = AccessController.doPrivileged(PropertiesHelper.getSystemProperty("felix.policy"));
    private static final String CONTEXT = "/helloworld";
    private static final URI baseUri = UriBuilder.fromUri("http://localhost").port(port).path(CONTEXT).build();
    private static final Logger LOGGER = Logger.getLogger(AbstractWebAppTest.class.getName());

    @Inject
    private BundleContext bundleContext;

    private Client client;

    /**
     * Allow subclasses to define additional OSGi configuration - called after
     * genericOsgiOptions() and jettyOptions()
     *
     * @return list of pax exam Options
     */
    public abstract List<Option> osgiRuntimeOptions();


    @Before
    public void beforeEach() throws Exception {
        updatePermissionsFromFile();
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

        final Bundle warBundle = lookupWarBundle();
        warBundle.stop();
        warBundle.start();

        eventHandler.waitForStartup();
        assertNotNull(System.getSecurityManager());
        client = ClientBuilder.newClient();
        LOGGER.info("Client is ready: " + client);

        final WebTarget target = client.target(baseUri).path("webresources").path("helloworld");
        final Invocation invocation = target.request().buildGet();
        long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(MAX_WAITING_SECONDS);
        while (System.currentTimeMillis() < deadline) {
            try (Response response = invocation.invoke()) {
                if (response.getStatus() != 404) {
                    break;
                }
            } catch (Exception ignored) {
                LOGGER.log(Level.INFO, "Ignoring exception", ignored);
            }
            Thread.sleep(100);
        }
    }

    @After
    public void closeClient() throws Exception {
        if (client != null) {
            client.close();
        }
    }


    /**
     * Generic OSGi options - defines which dependencies (bundles) should be
     * loaded into runtime
     */
    public List<Option> genericOsgiOptions() {

        List<Option> options = Arrays.asList(options(
            // vmOption("-Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=5005"),
            // vmOption("-Djava.security.debug=scl"),

            // uncomment for verbose class loading info
            // vmOption("-verbose:class"),
            getAddOpensForFelixFrameWorkSecurity(),

            // bootDelegationPackage("org.glassfish.jersey.client.*"),
            systemProperty("felix.policy").value(felixPolicy),
            systemProperty("org.osgi.service.http.port").value(String.valueOf(port)),
            systemProperty("org.osgi.framework.system.packages.extra").value("jakarta.annotation"),
            systemProperty("jersey.config.test.container.port").value(String.valueOf(port)),
            // systemProperty(BundleLocationProperty).value(bundleLocation),

            // do not remove the following line
            systemProperty("org.ops4j.pax.logging.DefaultServiceLog.level").value("INFO"),

            JdkVersion.getJdkVersion().getMajor() > 16
                ? vmOption("--add-opens=java.base/java.net=ALL-UNNAMED")
                : null,
            vmOption("-Djava.security.manager"),
            vmOption("-Djava.security.policy=" + runtimePolicy),
            vmOption("-Dorg.osgi.framework.security=osgi"),

            // uncomment the following 4 lines should you need to debug from th felix console
            // mavenBundle().groupId("org.apache.felix").artifactId("org.apache.felix.gogo.runtime").version(gogoVersion),
            // mavenBundle().groupId("org.apache.felix").artifactId("org.apache.felix.gogo.shell").version(gogoVersion),
            // mavenBundle().groupId("org.apache.felix").artifactId("org.apache.felix.gogo.command").version(gogoVersion),
            // mavenBundle().groupId("org.apache.felix").artifactId("org.apache.felix.shell.remote").versionAsInProject(),
            mavenBundle("org.apache.felix", "org.apache.felix.framework.security").versionAsInProject(),
            // uncomment for logging (do not remove the following two lines)
            //                 mavenBundle("org.ops4j.pax.logging", "pax-logging-api", "1.4"),
            //                 mavenBundle("org.ops4j.pax.logging", "pax-logging-service", "1.4"),

            // javax.annotation must go first!
            mavenBundle().groupId("jakarta.annotation").artifactId("jakarta.annotation-api").versionAsInProject(),
            mavenBundle().groupId("jakarta.servlet").artifactId("jakarta.servlet-api").versionAsInProject(),
            mavenBundle().groupId("jakarta.validation").artifactId("jakarta.validation-api").versionAsInProject(),
            // pax exam dependencies
            // mavenBundle("org.ops4j.pax.url", "pax-url-mvn"),
            junitBundles(), // adds junit classes to the OSGi context

            // HK2
            mavenBundle().groupId("org.glassfish.hk2").artifactId("hk2-api").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.hk2").artifactId("osgi-resource-locator").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.hk2").artifactId("hk2-locator").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.hk2").artifactId("hk2-utils").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.hk2.external").artifactId("jakarta.inject").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.hk2.external").artifactId("aopalliance-repackaged").versionAsInProject(),
            mavenBundle().groupId("org.javassist").artifactId("javassist").versionAsInProject(),
            //JAXB-API
            mavenBundle().groupId("jakarta.xml.bind").artifactId("jakarta.xml.bind-api").versionAsInProject(),
            //SUN JAXB IMPL OSGI
            mavenBundle().groupId("com.sun.xml.bind").artifactId("jaxb-osgi").versionAsInProject().versionAsInProject(),
            getActivationBundle(),
            systemPackage("com.sun.source.tree"),
            systemPackage("com.sun.source.util"),

            // validation - required by jersey-container-servlet-core
            // Jersey bundles
            mavenBundle().groupId("org.glassfish.jersey.core").artifactId("jersey-common").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.jersey.core").artifactId("jersey-server").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.jersey.core").artifactId("jersey-client").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.jersey.containers").artifactId("jersey-container-servlet-core")
                    .versionAsInProject(),
            mavenBundle().groupId("org.glassfish.jersey.inject").artifactId("jersey-hk2").versionAsInProject(),

            // JAX-RS API
            mavenBundle().groupId("jakarta.ws.rs").artifactId("jakarta.ws.rs-api").versionAsInProject(),

            // Those two bundles have different (unique) maven coordinates, but represent the same OSGi bundle in two
            // different versions.
            // (see the maven bundle plugin configuration in each of the two pom.xml files
            // Both bundles are explicitly loaded here to ensure, that both co-exist within the OSGi runtime;
            mavenBundle().groupId("org.glassfish.jersey.examples.osgi-helloworld-webapp")
                         .artifactId("additional-bundle").versionAsInProject(),
            // The alternate-version-bundle contains the same resource in the same package
            // (org.glassfish.jersey.examples.osgi.helloworld.additional.resource.AdditionalResource),
            // mapped to the same URI (/additional), but returning a different string as a response.
            // ---> if the test passes, it ensures, that Jersey sees/uses the correct version of the bundle
            mavenBundle().groupId("org.glassfish.jersey.examples.osgi-helloworld-webapp")
                         .artifactId("alternate-version-bundle").versionAsInProject(),
            mavenBundle().groupId("org.glassfish.jersey.examples.osgi-helloworld-webapp")
                         .artifactId("war-bundle").type("war").versionAsInProject()
            // uncomment for debugging
            // vmOption( "-Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=5005" )
        ));

        final String localRepository = AccessController.doPrivileged(PropertiesHelper.getSystemProperty("localRepository"));
        if (localRepository != null) {
            options = new ArrayList<Option>(options);
            options.add(systemProperty("org.ops4j.pax.url.mvn.localRepository").value(localRepository));
        }

        return options;
    }

    private static Option getActivationBundle() {
        return JdkVersion.getJdkVersion().getMajor() > 8
                ? mavenBundle().groupId("com.sun.activation").artifactId("jakarta.activation").versionAsInProject()
                : null;
    }

    private static Option getAddOpensForFelixFrameWorkSecurity() {
        return JdkVersion.getJdkVersion().getMajor() > 8
                ? vmOption("--add-opens=java.base/jdk.internal.loader=ALL-UNNAMED")
                : null;
    }

    public List<Option> jettyOptions() {
        return Arrays.asList(options(
            mavenBundle().groupId("org.ow2.asm").artifactId("asm").versionAsInProject(),
            mavenBundle().groupId("org.ow2.asm").artifactId("asm-tree").versionAsInProject(),
            mavenBundle().groupId("org.ow2.asm").artifactId("asm-commons").versionAsInProject(),
            mavenBundle().groupId("org.ow2.asm").artifactId("asm-analysis").versionAsInProject(),
            mavenBundle().groupId("org.ow2.asm").artifactId("asm-util").versionAsInProject(),
            mavenBundle().groupId("org.apache.aries.spifly").artifactId("org.apache.aries.spifly.dynamic.bundle")
                .versionAsInProject(),
            mavenBundle().groupId("org.apache.felix").artifactId("org.apache.felix.configadmin").versionAsInProject(),
            mavenBundle().groupId("org.slf4j").artifactId("slf4j-jdk14").versionAsInProject(),
            mavenBundle().groupId("org.slf4j").artifactId("slf4j-api").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-api").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-spi").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-jetty-bundle").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-tomcat-common").versionAsInProject(),
            mavenBundle().groupId("org.ops4j.pax.web").artifactId("pax-web-extender-war").versionAsInProject()
        ));
    }

    private void updatePermissionsFromFile() throws IOException {
        final ServiceReference<ConditionalPermissionAdmin> cpaRef = bundleContext
            .getServiceReference(ConditionalPermissionAdmin.class);
        final ConditionalPermissionAdmin conditionalPermissionAdmin = (ConditionalPermissionAdmin) bundleContext
                .getService(cpaRef);
        final ConditionalPermissionUpdate permissionUpdate = conditionalPermissionAdmin.newConditionalPermissionUpdate();
        final List<ConditionalPermissionInfo> conditionalPermissionInfos = permissionUpdate.getConditionalPermissionInfos();

        try (BufferedReader reader = Files.newBufferedReader(Paths.get(felixPolicy))) {
            String line;
            final Set<String> cpiNames = new HashSet<String>();

            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("//")) {
                    final ConditionalPermissionInfo cpi = conditionalPermissionAdmin.newConditionalPermissionInfo(line);
                    final String cpiName = cpi.getName();
                    if (cpiNames.contains(cpiName)) {
                        throw new RuntimeException("Redundant policy name!");
                    }
                    cpiNames.add(cpiName);
                    conditionalPermissionInfos.add(cpi);
                }
            }
            permissionUpdate.commit();
        } finally {
            bundleContext.ungetService(cpaRef);
        }
    }

    private static class WebEventHandler implements EventHandler {
        /** Latch for blocking the testing thread until the runtime is ready and Jersey deployed */
        private final CountDownLatch countDownLatch = new CountDownLatch(1);

        @Override
        public void handleEvent(Event event) {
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

    /**
     * Configuration method called by pax-exam framework
     */
    @Configuration
    public Option[] configuration() {
        List<Option> options = new LinkedList<Option>();

        options.addAll(genericOsgiOptions());
        options.addAll(jettyOptions());
        options.addAll(osgiRuntimeOptions());

        return options.toArray(new Option[options.size()]);
    }

    public WebTarget webAppTestTarget(String appRoot) throws Exception {
        return client.target(baseUri).path(appRoot);
    }

    private Bundle lookupWarBundle() {
        for (Bundle b : bundleContext.getBundles()) {
            if (b.getSymbolicName().contains("war-bundle")) {
                return b;
            }
        }
        return null;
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
}
