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

package org.glassfish.jersey.inject.hk2;

import java.lang.reflect.Type;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.ws.rs.core.Context;

import org.glassfish.jersey.internal.inject.ContextQualifier;

import org.glassfish.hk2.api.DescriptorVisibility;
import org.glassfish.hk2.api.Injectee;
import org.glassfish.hk2.api.InjectionResolver;
import org.glassfish.hk2.api.ServiceHandle;
import org.glassfish.hk2.api.ServiceLocator;
import org.glassfish.hk2.api.TypeLiteral;
import org.glassfish.hk2.utilities.AbstractActiveDescriptor;
import org.glassfish.hk2.utilities.BuilderHelper;
import org.glassfish.hk2.utilities.ServiceLocatorUtilities;

/**
 * HK2 resolver for {@link Inject @Inject} that understands {@link Context @Context} as a qualifier.
 * <p>
 * Since Jakarta REST 5.0, {@code @Context} is a {@link jakarta.inject.Qualifier @Qualifier}, so {@code @Inject @Context X}
 * requests a Jersey-provided {@code X}. HK2 selects the {@code @Inject} resolver for such an injection point, and HK2's system
 * resolver would look for a service qualified with {@code @Context}, which Jersey bindings do not declare. This resolver
 * hands such injection points to the {@link ContextInjectionResolverImpl @Context resolver}, which applies the
 * {@link ContextQualifier Jersey semantics of the qualifier}. All other injection points go to HK2's system resolver unchanged.
 */
@Singleton
final class ContextAwareInjectResolver implements InjectionResolver<Inject> {

    private static final Type INJECT_RESOLVER_TYPE = new TypeLiteral<InjectionResolver<Inject>>() {}.getType();
    private static final Type CONTEXT_RESOLVER_TYPE = new TypeLiteral<InjectionResolver<Context>>() {}.getType();

    private final InjectionResolver<Inject> systemResolver;
    private final InjectionResolver<Context> contextResolver;

    private ContextAwareInjectResolver(InjectionResolver<Inject> systemResolver, InjectionResolver<Context> contextResolver) {
        this.systemResolver = systemResolver;
        this.contextResolver = contextResolver;
    }

    /**
     * Add the resolver to the locator, with a rank above the HK2 system {@code @Inject} resolver.
     * <p>
     * Every locator, including a child locator, needs its own instance, as the resolver delegates to the system resolver
     * of that locator, which resolves from the services of that locator (and its parents). The resolver is therefore
     * only visible in the locator it is added to.
     *
     * @param locator locator to add the resolver to; the {@code @Context} resolver must already be available.
     */
    static void addTo(ServiceLocator locator) {
        final InjectionResolver<Inject> systemResolver =
                locator.getService(INJECT_RESOLVER_TYPE, InjectionResolver.SYSTEM_RESOLVER_NAME);
        final InjectionResolver<Context> contextResolver = locator.getService(CONTEXT_RESOLVER_TYPE);

        final AbstractActiveDescriptor<ContextAwareInjectResolver> descriptor = BuilderHelper.createConstantDescriptor(
                new ContextAwareInjectResolver(systemResolver, contextResolver), null, INJECT_RESOLVER_TYPE);
        descriptor.setRanking(1);
        // Local, so that a child locator does not use it: that would resolve with this locator's system resolver, even for
        // the services that bootstrap the child locator itself (e.g. its DynamicConfigurationService)
        descriptor.setDescriptorVisibility(DescriptorVisibility.LOCAL);
        ServiceLocatorUtilities.addOneDescriptor(locator, descriptor);
    }

    @Override
    public Object resolve(Injectee injectee, ServiceHandle<?> root) {
        if (ContextQualifier.isPresent(injectee.getRequiredQualifiers())) {
            return contextResolver.resolve(injectee, root);
        }
        return systemResolver.resolve(injectee, root);
    }

    @Override
    public boolean isConstructorParameterIndicator() {
        return false;
    }

    @Override
    public boolean isMethodParameterIndicator() {
        return false;
    }
}
