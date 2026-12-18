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

package org.glassfish.jersey.server.validation.internal;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorFactory;

/**
 * {@link ConstraintValidatorFactory} that creates constraint validators with injection, except for validators that the
 * injection frameworks cannot access.
 * <p>
 * A validator whose package is neither exported nor opened by its named module (for instance the built-in validators of
 * Hibernate Validator 9, which is a JPMS module, when it runs on the module path) cannot be instantiated reflectively by
 * HK2 or CDI. Such validators are internal to the validation provider and need no injection, so they are created by the
 * provider's own default factory instead. On the class path all packages are accessible, and every validator is created
 * with injection.
 */
final class ModuleAwareConstraintValidatorFactory implements ConstraintValidatorFactory {

    private final ConstraintValidatorFactory injectingFactory;
    private final ConstraintValidatorFactory providerFactory;

    /**
     * Create the factory.
     *
     * @param injectingFactory factory creating validators with injection.
     * @param providerFactory  default factory of the validation provider.
     */
    ModuleAwareConstraintValidatorFactory(final ConstraintValidatorFactory injectingFactory,
                                          final ConstraintValidatorFactory providerFactory) {
        this.injectingFactory = injectingFactory;
        this.providerFactory = providerFactory;
    }

    @Override
    public <T extends ConstraintValidator<?, ?>> T getInstance(final Class<T> key) {
        return isAccessible(key) ? injectingFactory.getInstance(key) : providerFactory.getInstance(key);
    }

    @Override
    public void releaseInstance(final ConstraintValidator<?, ?> instance) {
        if (isAccessible(instance.getClass())) {
            injectingFactory.releaseInstance(instance);
        } else {
            providerFactory.releaseInstance(instance);
        }
    }

    private static boolean isAccessible(final Class<?> type) {
        final Module module = type.getModule();
        final String packageName = type.getPackageName();
        return module.isExported(packageName) || module.isOpen(packageName);
    }
}
