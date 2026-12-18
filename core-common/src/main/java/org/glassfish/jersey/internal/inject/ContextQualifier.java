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

package org.glassfish.jersey.internal.inject;

import java.lang.annotation.Annotation;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.ws.rs.core.Context;

/**
 * Semantics of {@link Context @Context} as an injection qualifier.
 * <p>
 * Since Jakarta REST 5.0, {@code @Context} is meta-annotated with {@link jakarta.inject.Qualifier @Qualifier}. Injection
 * frameworks therefore report it among the required qualifiers of every {@code @Context} injection point. The qualifier
 * selects the instance managed by the Jakarta REST implementation, independent of any other bean of the same type.
 * <p>
 * Within Jersey's own injection (e.g. HK2), every instance is managed by Jersey, so {@code @Context} does not narrow the
 * selection: resolvers that serve {@code @Context} injection points strip the qualifier before lookup
 * ({@link #remove(Set)}), and {@code @Inject @Context X} resolves like {@code @Context X}.
 * <p>
 * In CDI, the beans that expose Jersey-managed instances declare the qualifier ({@code Context.Literal.INSTANCE}). For
 * the context types defined by Jakarta REST (e.g. {@code UriInfo}) they also declare {@code @Default}, as the
 * specification requires, so {@code @Inject X} and {@code @Inject @Context X} resolve to the same object. For types that
 * other beans may provide as well, such as {@code Application} and the Servlet types, {@code @Context} selects the
 * Jersey-managed instance and {@code @Inject X} may resolve to another bean.
 */
public final class ContextQualifier {

    private ContextQualifier() {
        throw new AssertionError("No instances allowed.");
    }

    /**
     * Check whether the annotation is the {@link Context @Context} qualifier.
     *
     * @param annotation annotation to check, may be {@code null}.
     * @return {@code true} if the annotation is {@code @Context}.
     */
    public static boolean is(Annotation annotation) {
        return annotation != null && annotation.annotationType() == Context.class;
    }

    /**
     * Check whether the qualifiers contain the {@link Context @Context} qualifier.
     *
     * @param qualifiers qualifiers to check, may be {@code null}.
     * @return {@code true} if {@code @Context} is among the qualifiers.
     */
    public static boolean isPresent(Set<Annotation> qualifiers) {
        if (qualifiers == null || qualifiers.isEmpty()) {
            return false;
        }
        for (Annotation qualifier : qualifiers) {
            if (is(qualifier)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Remove the {@link Context @Context} qualifier from the set of required qualifiers.
     *
     * @param qualifiers required qualifiers, may be {@code null}.
     * @return the given set itself when it does not contain {@code @Context}, otherwise an unmodifiable copy without it.
     */
    public static Set<Annotation> remove(Set<Annotation> qualifiers) {
        if (!isPresent(qualifiers)) {
            return qualifiers;
        }
        Set<Annotation> result = new LinkedHashSet<>(qualifiers.size());
        for (Annotation qualifier : qualifiers) {
            if (!is(qualifier)) {
                result.add(qualifier);
            }
        }
        return Collections.unmodifiableSet(result);
    }
}
