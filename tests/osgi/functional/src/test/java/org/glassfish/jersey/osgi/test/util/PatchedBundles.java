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

package org.glassfish.jersey.osgi.test.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.function.Consumer;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.ops4j.pax.exam.Option;

import static org.ops4j.pax.exam.CoreOptions.bundle;

/**
 * Third-party bundles whose OSGi manifests do not (yet) fit the Jakarta EE 12 APIs, with patched manifests.
 * <p>
 * <ul>
 * <li>Hibernate Validator 9.2 imports {@code jakarta.validation} {@code [3.1.1,4)}, so it does not resolve against
 * Jakarta Validation 4.0, and does not import the packages of Hibernate Accessor it uses. Hibernate Accessor is not an
 * OSGi bundle at all. GlassFish 9 patches both manifests the same way.</li>
 * <li>MOXy 6.0.0-M1 imports {@code jakarta.ws.rs} {@code [4.0,5)} (optionally), so its JAX-RS provider classes cannot
 * load against Jakarta REST 5.0.</li>
 * </ul>
 * <p>
 * TODO: remove a patch once the corresponding project ships a release for Jakarta EE 12 with a complete OSGi manifest.
 */
public final class PatchedBundles {

    private static final Attributes.Name BUNDLE_MANIFEST_VERSION = new Attributes.Name("Bundle-ManifestVersion");
    private static final Attributes.Name BUNDLE_SYMBOLIC_NAME = new Attributes.Name("Bundle-SymbolicName");
    private static final Attributes.Name BUNDLE_VERSION = new Attributes.Name("Bundle-Version");
    private static final Attributes.Name EXPORT_PACKAGE = new Attributes.Name("Export-Package");
    private static final Attributes.Name IMPORT_PACKAGE = new Attributes.Name("Import-Package");

    private static final String ACCESSOR_VERSION = "0.1.0";

    // pax-logging-api also exports org.jboss.logging (3.6.3), but lacks the Logger.getMessageLogger(Lookup, ...) methods
    // that Hibernate Validator 9 and Hibernate Accessor use
    private static final String JBOSS_LOGGING_IMPORT
            = "org.jboss.logging;version=\"[3.6,4)\";bundle-symbolic-name=org.jboss.logging.jboss-logging";

    private PatchedBundles() {
    }

    /**
     * Hibernate Validator, importing Jakarta Validation 4 and Hibernate Accessor.
     *
     * @return provisioning option for the patched Hibernate Validator bundle.
     */
    public static Option hibernateValidator() {
        return patched(org.hibernate.validator.HibernateValidator.class, "hibernate-validator", attributes -> {
            String imports = replace(attributes.getValue(IMPORT_PACKAGE),
                    "version=\"\\[3\\.1\\.1,4\\.0\\.0\\)\"", "version=\"[3.1.1,5.0.0)\"");
            imports = replace(imports, "org\\.jboss\\.logging;version=\"\\[3\\.1\\.0,4\\.0\\.0\\)\"", JBOSS_LOGGING_IMPORT);
            attributes.put(IMPORT_PACKAGE, imports
                    + ",org.hibernate.accessor;version=\"[" + ACCESSOR_VERSION + ",1)\""
                    + ",org.hibernate.accessor.spi;version=\"[" + ACCESSOR_VERSION + ",1)\"");
        });
    }

    /**
     * Hibernate Accessor, with the OSGi headers derived from its module descriptor.
     *
     * @return provisioning option for the Hibernate Accessor bundle.
     */
    public static Option hibernateAccessor() {
        return patched(org.hibernate.accessor.AccessorFactory.class, "hibernate-accessor", attributes -> {
            final String version = ";version=\"" + ACCESSOR_VERSION + "\"";
            attributes.put(BUNDLE_MANIFEST_VERSION, "2");
            attributes.put(BUNDLE_SYMBOLIC_NAME, "org.hibernate.accessor");
            attributes.put(BUNDLE_VERSION, ACCESSOR_VERSION);
            attributes.put(EXPORT_PACKAGE, "org.hibernate.accessor" + version
                    + ",org.hibernate.accessor.spi" + version
                    + ",org.hibernate.accessor.classfile" + version
                    + ",org.hibernate.accessor.classfile.spi" + version);
            attributes.put(IMPORT_PACKAGE, JBOSS_LOGGING_IMPORT
                    + ",org.jboss.logging.annotations;resolution:=optional"
                    + ",io.smallrye.classfile;resolution:=optional"
                    + ",io.smallrye.classfile.instruction;resolution:=optional");
        });
    }

    /**
     * MOXy, importing Jakarta REST 5.
     *
     * @return provisioning option for the patched MOXy bundle.
     */
    public static Option moxy() {
        return patched(org.eclipse.persistence.jaxb.MarshallerProperties.class, "moxy", attributes ->
                attributes.put(IMPORT_PACKAGE, replace(attributes.getValue(IMPORT_PACKAGE),
                        "(jakarta\\.ws\\.rs[a-z.]*;version=\"\\[4\\.0),5\\)\"", "$1,6)\"")));
    }

    /**
     * Replaces all matches of the regular expression, failing if there is none, so that a patch that no longer applies
     * (e.g. after a version update) is noticed.
     */
    private static String replace(final String header, final String regex, final String replacement) {
        final Matcher matcher = Pattern.compile(regex).matcher(header);
        if (!matcher.find()) {
            throw new IllegalStateException("Manifest patch no longer applies, " + regex + " not found in: " + header);
        }
        return matcher.replaceAll(replacement);
    }

    private static Option patched(final Class<?> classInJar, final String name, final Consumer<Attributes> patch) {
        try {
            final Path source = Paths.get(classInJar.getProtectionDomain().getCodeSource().getLocation().toURI());
            final Path target = Files.createTempFile(name + "-osgi-", ".jar");
            target.toFile().deleteOnExit();

            try (JarFile jar = new JarFile(source.toFile());
                 OutputStream out = Files.newOutputStream(target)) {
                final Manifest manifest = new Manifest(jar.getManifest());
                patch.accept(manifest.getMainAttributes());

                try (JarOutputStream jarOut = new JarOutputStream(out, manifest)) {
                    final Enumeration<JarEntry> entries = jar.entries();
                    while (entries.hasMoreElements()) {
                        final JarEntry entry = entries.nextElement();
                        // already written by the JarOutputStream
                        if (JarFile.MANIFEST_NAME.equalsIgnoreCase(entry.getName())
                                || "META-INF/".equalsIgnoreCase(entry.getName())) {
                            continue;
                        }
                        jarOut.putNextEntry(new JarEntry(entry.getName()));
                        try (InputStream in = jar.getInputStream(entry)) {
                            in.transferTo(jarOut);
                        }
                        jarOut.closeEntry();
                    }
                }
            }
            return bundle(target.toUri().toString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
