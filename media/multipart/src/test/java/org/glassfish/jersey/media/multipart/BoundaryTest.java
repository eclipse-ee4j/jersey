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

package org.glassfish.jersey.media.multipart;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test case for {@link Boundary}.
 */
public class BoundaryTest {

    /**
     * RFC 2046 bcharsnospace, capped at the 70 characters the same section allows.
     */
    private static final Pattern BCHARS = Pattern.compile("[0-9A-Za-z'()+_,./:=?-]{1,70}");

    @Test
    public void testBoundaryDoesNotCarryTheClock() {
        final long before = System.currentTimeMillis();
        final String boundary = Boundary.createBoundary();
        final long after = System.currentTimeMillis();

        for (long second = before / 1000; second <= after / 1000; second++) {
            assertFalse(boundary.contains(Long.toString(second)),
                    "boundary is derived from the clock: " + boundary);
        }
    }

    @Test
    public void testBoundariesAreDistinctAndWellFormed() {
        final Set<String> boundaries = new HashSet<>();

        for (int i = 0; i < 1000; i++) {
            final String boundary = Boundary.createBoundary();
            assertTrue(BCHARS.matcher(boundary).matches(), "illegal boundary: " + boundary);
            boundaries.add(boundary);
        }

        assertEquals(1000, boundaries.size());
    }
}
