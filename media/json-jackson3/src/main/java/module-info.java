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

module org.glassfish.jersey.media.json.jackson3 {
    requires jakarta.annotation;
    requires jakarta.inject;
    requires jakarta.ws.rs;
    requires java.logging;

    requires com.fasterxml.jackson.annotation;
    requires tools.jackson.core;
    requires tools.jackson.databind;
    requires tools.jackson.module.jakarta.xmlbind;

    requires org.glassfish.jersey.core.common;
    requires org.glassfish.jersey.ext.entity.filtering;

    exports org.glassfish.jersey.jackson3;
    exports org.glassfish.jersey.jackson3.internal;
    exports org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.annotation;
    exports org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.base;
    exports org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.base.util;
    exports org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.cfg;
    exports org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.json;
    exports org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.json.annotation;

    opens org.glassfish.jersey.jackson3;
    opens org.glassfish.jersey.jackson3.internal;
    opens org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.annotation;
    opens org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.base;
    opens org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.base.util;
    opens org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.cfg;
    opens org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.json;
    opens org.glassfish.jersey.jackson3.internal.jackson.jakarta.rs.json.annotation;

    provides org.glassfish.jersey.internal.spi.AutoDiscoverable with
            org.glassfish.jersey.jackson3.internal.JacksonAutoDiscoverable;
}
