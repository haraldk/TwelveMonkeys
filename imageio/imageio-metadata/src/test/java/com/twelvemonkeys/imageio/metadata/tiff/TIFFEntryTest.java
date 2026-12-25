/*
 * Copyright (c) 2012, Harald Kuhr
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * * Redistributions of source code must retain the above copyright notice, this
 *   list of conditions and the following disclaimer.
 *
 * * Redistributions in binary form must reproduce the above copyright notice,
 *   this list of conditions and the following disclaimer in the documentation
 *   and/or other materials provided with the distribution.
 *
 * * Neither the name of the copyright holder nor the names of its
 *   contributors may be used to endorse or promote products derived from
 *   this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.twelvemonkeys.imageio.metadata.tiff;

import com.twelvemonkeys.imageio.metadata.Entry;
import com.twelvemonkeys.imageio.metadata.EntryAbstractTest;

import org.junit.jupiter.api.Test;

import javax.imageio.IIOException;
import java.io.EOFException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * TIFFEntryTest
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by $Author: haraldk$
 * @version $Id: TIFFEntryTest.java,v 1.0 02.01.12 17:35 haraldk Exp$
 */
public class TIFFEntryTest extends EntryAbstractTest {
    @Override
    protected Entry createEntry(final Object value) {
        return createEXIFEntry(TIFF.TAG_COPYRIGHT, value, (short) 2);
    }

    private TIFFEntry createEXIFEntry(final int identifier, final Object value, final int type) {
        return new TIFFEntry(identifier, (short) type, value);
    }

    @Test
    public void testCreateEXIFEntryIllegalType() {
        assertThrows(IllegalArgumentException.class, () -> createEXIFEntry(0, null, -1));
    }

    @Test
    public void testGetValueAsNumber() throws IIOException {
        // Any of the numeric types will do, the spec allows more than one type for many tags
        assertEquals(42, TIFFEntry.getValueAsNumber(createEXIFEntry(TIFF.TAG_IMAGE_WIDTH, 42, TIFF.TYPE_SHORT)).intValue());
        assertEquals(42, TIFFEntry.getValueAsNumber(createEXIFEntry(TIFF.TAG_IMAGE_WIDTH, 42L, TIFF.TYPE_LONG)).intValue());
        assertEquals(42, TIFFEntry.getValueAsNumber(createEXIFEntry(TIFF.TAG_X_RESOLUTION, new Rational(42), TIFF.TYPE_RATIONAL)).intValue());
    }

    @Test
    public void testGetValueAsNumberUnexpectedType() {
        Entry entry = createEXIFEntry(TIFF.TAG_IMAGE_WIDTH, "42", TIFF.TYPE_ASCII);

        IIOException exception = assertThrows(IIOException.class, () -> TIFFEntry.getValueAsNumber(entry));
        assertEquals("Unsupported ImageWidth type: ASCII (class java.lang.String)", exception.getMessage());
    }

    @Test
    public void testGetValueAs() throws IIOException {
        byte[] value = {1, 2, 3};

        assertSame(value, TIFFEntry.getValueAs(createEXIFEntry(TIFF.TAG_ICC_PROFILE, value, TIFF.TYPE_UNDEFINED), byte[].class));
    }

    @Test
    public void testGetValueAsUnexpectedType() {
        Entry entry = createEXIFEntry(TIFF.TAG_ICC_PROFILE, new int[] {1, 2, 3}, TIFF.TYPE_SHORT);

        IIOException exception = assertThrows(IIOException.class, () -> TIFFEntry.getValueAs(entry, byte[].class));
        assertEquals("Unsupported ICCProfile type: SHORT (class [I)", exception.getMessage());
    }

    @Test
    public void testGetValueAsUnreadableValue() {
        // The reader stores the exception as the value for entries pointing outside the stream
        Entry entry = createEXIFEntry(TIFF.TAG_IMAGE_WIDTH, new EOFException("Bad offset"), TIFF.TYPE_LONG);

        IIOException exception = assertThrows(IIOException.class, () -> TIFFEntry.getValueAsNumber(entry));
        assertEquals(EOFException.class, exception.getCause().getClass());
    }

    // TODO: More TIFF/EXIF specific tests
}
