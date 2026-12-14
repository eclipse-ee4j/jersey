/*
 * Copyright (c) 2026 Contributors to the Eclipse Foundation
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

package org.glassfish.jersey.media.multipart.internal;

import java.text.ParseException;
import java.util.Collections;
import java.util.Set;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.MediaType;

import org.glassfish.jersey.media.multipart.ContentDisposition;
import org.glassfish.jersey.media.multipart.FormDataBodyPart;
import org.glassfish.jersey.media.multipart.FormDataContentDisposition;
import org.glassfish.jersey.media.multipart.FormDataMultiPart;
import org.glassfish.jersey.media.multipart.MultiPartMediaTypes;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class MultiPartHeaderInjectionTest extends MultiPartJerseyTest {

    @Path("/")
    public static class HeaderInjectionResource {

        @POST
        @Consumes("multipart/form-data")
        public String post(final FormDataMultiPart multiPart) {
            return String.valueOf(multiPart.getFields().size());
        }
    }

    @Override
    protected Set<Class<?>> getResourceClasses() {
        return Collections.singleton(HeaderInjectionResource.class);
    }

    /**
     * A conforming RFC 5987 filename* is percent decoded on the way in, so a resource method can be handed a file name
     * that holds a CR LF.
     */
    @Test
    public void testExtendedFileNameDecodesToLineBreak() throws ParseException {
        final ContentDisposition contentDisposition =
                new ContentDisposition("form-data; name=\"f\"; filename*=UTF-8''a%0D%0AX-Injected%3A%20yes");

        assertEquals("a\r\nX-Injected: yes", contentDisposition.getFileName());
    }

    @Test
    public void testFileNameWithLineBreakIsNotWritten() {
        final FormDataMultiPart multiPart = new FormDataMultiPart();
        multiPart.bodyPart(new FormDataBodyPart(
                FormDataContentDisposition.name("f").fileName("a\r\nX-Injected: yes").build(),
                "hello", MediaType.TEXT_PLAIN_TYPE));

        final ProcessingException exception = assertThrows(ProcessingException.class, () -> target()
                .request()
                .post(Entity.entity(multiPart, MultiPartMediaTypes.createFormData())));

        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    @Test
    public void testHeaderWithLineBreakIsNotWritten() {
        final FormDataBodyPart bodyPart = new FormDataBodyPart("f", "hello");
        bodyPart.getHeaders().add("X-Trace", "a\r\nX-Injected: yes");

        final FormDataMultiPart multiPart = new FormDataMultiPart();
        multiPart.bodyPart(bodyPart);

        final ProcessingException exception = assertThrows(ProcessingException.class, () -> target()
                .request()
                .post(Entity.entity(multiPart, MultiPartMediaTypes.createFormData())));

        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    @Test
    public void testPlainFileNameIsWritten() {
        final FormDataMultiPart multiPart = new FormDataMultiPart();
        multiPart.bodyPart(new FormDataBodyPart(
                FormDataContentDisposition.name("f").fileName("plain.txt").build(),
                "hello", MediaType.TEXT_PLAIN_TYPE));

        assertEquals("1", target().request()
                .post(Entity.entity(multiPart, MultiPartMediaTypes.createFormData()), String.class));
    }
}
