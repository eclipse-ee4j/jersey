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

package org.glassfish.jersey.ext.cdi1x.internal;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.spi.AfterBeanDiscovery;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.ws.rs.BeanParam;

/**
 * Makes {@code @Inject @BeanParam} injection points resolvable through CDI.
 * <p>
 * Since Jakarta REST 5.0, {@link BeanParam @BeanParam} is a CDI qualifier, so an {@code @Inject @BeanParam T} injection
 * point needs a bean of type {@code T} qualified with {@code @BeanParam}. For every type used at such an injection
 * point, a {@code @Dependent} bean is registered. As the specification requires, it obtains the aggregator from CDI
 * when its class is a bean (the {@code @Default} bean of that type). Otherwise, Jersey instantiates the aggregator and
 * injects its {@code @XxxParam} and {@code @Context} fields and properties, as it does for resource method parameters.
 */
final class BeanParamBeans {

    private final Set<Type> types = ConcurrentHashMap.newKeySet();

    /**
     * Remember the type of the injection point, if it is qualified with {@code @BeanParam}.
     *
     * @param injectionPoint injection point of a bean.
     */
    void collect(final InjectionPoint injectionPoint) {
        if (injectionPoint.getQualifiers().stream().anyMatch(q -> q.annotationType() == BeanParam.class)) {
            types.add(injectionPoint.getType());
        }
    }

    /**
     * Register a bean for each collected type.
     *
     * @param afterBeanDiscovery event to register the beans with.
     * @param componentProvider  provider of the Jersey instances.
     */
    void addBeans(final AfterBeanDiscovery afterBeanDiscovery, final CdiComponentProvider componentProvider) {
        for (final Type type : types) {
            final Class<?> rawType = rawType(type);
            if (rawType == null) {
                continue;
            }
            afterBeanDiscovery.addBean()
                    .id(BeanParamBeans.class.getName() + "#" + type.getTypeName())
                    .types(type, Object.class)
                    .qualifiers(BeanParam.Literal.INSTANCE, Any.Literal.INSTANCE)
                    .scope(Dependent.class)
                    .produceWith(instance -> create(instance, rawType, componentProvider));
        }
    }

    private static Object create(final Instance<Object> instance,
                                 final Class<?> rawType,
                                 final CdiComponentProvider componentProvider) {
        // The aggregator class is a bean: obtain it from CDI
        final Instance<?> bean = instance.select(rawType);
        if (bean.isResolvable()) {
            return bean.get();
        }
        // Not a bean: let Jersey create it and inject its parameters
        return componentProvider.createJerseyInstance(rawType);
    }

    private static Class<?> rawType(final Type type) {
        if (type instanceof Class) {
            return (Class<?>) type;
        }
        if (type instanceof ParameterizedType && ((ParameterizedType) type).getRawType() instanceof Class) {
            return (Class<?>) ((ParameterizedType) type).getRawType();
        }
        return null;
    }
}
