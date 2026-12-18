/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * Copyright (c) 2020, 2025 Oracle and/or its affiliates. All rights reserved.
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

package org.glassfish.jersey.helidon.connector;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.core.Configuration;

import org.glassfish.jersey.Beta;
import org.glassfish.jersey.client.spi.Connector;
import org.glassfish.jersey.client.spi.ConnectorProvider;
import org.glassfish.jersey.internal.util.collection.LazyValue;
import org.glassfish.jersey.internal.util.collection.Value;
import org.glassfish.jersey.internal.util.collection.Values;

/**
 * Provider for the Helidon {@link Connector}. Uses the Helidon 4 {@code WebClient}, or delegates to the
 * Helidon 3 Jersey connector when Helidon 3 is on the classpath.
 *
 * @since 3.0.5
 */
@Beta
public class HelidonConnectorProvider implements ConnectorProvider {
    private static final LazyValue<Helidon3ConnectorProvider> helidon3ConnectorProvider =
            Values.lazy((Value<Helidon3ConnectorProvider>) Helidon3ConnectorProvider::new);

    @Override
    public Connector getConnector(Client client, Configuration runtimeConfig) {
        if (HelidonVersionChecker.VERSION.get() == HelidonVersionChecker.Version.VERSION_3) {
            return helidon3ConnectorProvider.get().getConnector(client, runtimeConfig);
        }
        return new HelidonConnector(client, runtimeConfig);
    }
}
