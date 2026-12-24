/*
 * Copyright (c) 2011, Harald Kuhr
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

package com.twelvemonkeys.io.ole2;

import com.twelvemonkeys.io.MemoryCacheSeekableStream;

import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.ImageProducer;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.SortedSet;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
/**
 * CompoundDocumentTestCase
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by $Author: haku $
 * @version $Id: //depot/branches/personal/haraldk/twelvemonkeys/release-2/twelvemonkeys-core/src/test/java/com/twelvemonkeys/io/ole2/CompoundDocumentTestCase.java#1 $
 */
public class CompoundDocumentTest {

    private static final String SAMPLE_DATA = "/Thumbs-camera.db";

    protected final CompoundDocument createTestDocument() throws IOException {
        URL input = getClass().getResource(SAMPLE_DATA);

        assertNotNull(input, "Missing test resource!");
        assertEquals( "file", input.getProtocol(), "Test resource not a file:// resource");

        try {
            return new CompoundDocument(new File(input.toURI()));
        }
        catch (URISyntaxException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void testRoot() throws IOException {
        try (CompoundDocument document = createTestDocument()) {
            Entry root = document.getRootEntry();

            assertNotNull(root);
            assertEquals("Root Entry", root.getName());
            assertTrue(root.isRoot());
            assertFalse(root.isFile());
            assertFalse(root.isDirectory());
            assertEquals(0, root.length());
            assertNull(root.getInputStream());
        }
    }

    @Test
    public void testContents() throws IOException {
        try (CompoundDocument document = createTestDocument()) {
            Entry root = document.getRootEntry();

            assertNotNull(root);

            SortedSet<Entry> children = new TreeSet<Entry>(root.getChildEntries());
            assertEquals(25, children.size());

            // Weirdness in the file format, name is *written backwards* 1-24 + Catalog
            for (String name : "1,2,3,4,5,6,7,8,9,01,02,11,12,21,22,31,32,41,42,51,61,71,81,91,Catalog".split(",")) {
                assertEquals(name, children.first().getName());
                children.remove(children.first());
            }
        }
    }

    @Test
    public void testChildEntriesUnmodifiable() throws IOException {
        try (CompoundDocument document = createTestDocument()) {
            Entry root = document.getRootEntry();

            assertNotNull(root);

            SortedSet<Entry> children = root.getChildEntries();
            assertThrows(UnsupportedOperationException.class, () -> {
                // Should not be allowed, as it modifies the internal structure
                children.remove(children.first());
            });
        }
    }

    @Test
    public void testReadThumbsCatalogFile() throws IOException {
        try (CompoundDocument document = createTestDocument()) {
            Entry root = document.getRootEntry();

            assertNotNull(root);
            assertEquals(25, root.getChildEntries().size());

            Entry catalog = root.getChildEntry("Catalog");

            assertNotNull(catalog);
            assertNotNull(catalog.getInputStream(), "Input stream may not be null");
        }
    }

    @Test
    public void testReadCatalogInputStream() throws IOException {
        InputStream input = getClass().getResourceAsStream(SAMPLE_DATA);

        assertNotNull(input, "Missing test resource!");

        CompoundDocument document = new CompoundDocument(input);
        Entry root = document.getRootEntry();
        assertNotNull(root);
        assertEquals(25, root.getChildEntries().size());

        Entry catalog = root.getChildEntry("Catalog");
        assertNotNull(catalog);
        assertNotNull(catalog.getInputStream(), "Input stream may not be null");
    }

    @Test
    public void testReadCatalogSeekableStream() throws IOException {
        InputStream input = getClass().getResourceAsStream(SAMPLE_DATA);

        assertNotNull(input, "Missing test resource!");

        CompoundDocument document = new CompoundDocument(new MemoryCacheSeekableStream(input));
        Entry root = document.getRootEntry();
        assertNotNull(root);
        assertEquals(25, root.getChildEntries().size());

        Entry catalog = root.getChildEntry("Catalog");
        assertNotNull(catalog);
        assertNotNull(catalog.getInputStream(), "Input stream may not be null");
    }

    @Test
    public void testReadCatalogImageInputStream() throws IOException {
        InputStream input = getClass().getResourceAsStream(SAMPLE_DATA);

        assertNotNull(input, "Missing test resource!");

        MemoryCacheImageInputStream stream = new MemoryCacheImageInputStream(input);
        stream.setByteOrder(ByteOrder.LITTLE_ENDIAN);

        CompoundDocument document = new CompoundDocument(stream);

        Entry root = document.getRootEntry();

        assertNotNull(root);
        assertEquals(25, root.getChildEntries().size());

        Entry catalog = root.getChildEntry("Catalog");

        assertNotNull(catalog);
        assertNotNull(catalog.getInputStream(), "Input stream may not be null");
    }

    @Test
    public void testCyclicSIdChain() throws IOException {
        CompoundDocument document = new CompoundDocument(new ByteArrayInputStream(createDocument(1)));
        assertThrows(CorruptDocumentException.class, document::getRootEntry);
    }

    @Test
    public void testSIdChainOutOfRange() throws IOException {
        CompoundDocument document = new CompoundDocument(new ByteArrayInputStream(createDocument(5000)));
        assertThrows(CorruptDocumentException.class, document::getRootEntry);
    }

    @Test
    public void testSectorSizeShiftTooSmall() {
        // A 64 byte sector can not hold a directory entry, leaving no entries per sector
        assertThrows(CorruptDocumentException.class, () -> readRootEntry(createDocument(6, 6, 1, -2, 0)));
    }

    @Test
    public void testSectorSizeShiftTooLarge() {
        // A shift of 31 wraps 1 << shift to Integer.MIN_VALUE
        assertThrows(CorruptDocumentException.class, () -> readRootEntry(createDocument(31, 6, 1, -2, 0)));
    }

    @Test
    public void testShortSectorSizeLargerThanSectorSize() {
        // Reading a short stream divides the sector size by the short sector size
        assertThrows(CorruptDocumentException.class, () -> readShortStream(createShortStreamDocument(10)));
    }

    @Test
    public void testShortStream() throws IOException {
        // Control case: the same document with a 64 byte short sector size
        assertEquals(0, readShortStream(createShortStreamDocument(6)));
    }

    @Test
    public void testNegativeSATSize() {
        assertThrows(CorruptDocumentException.class, () -> readRootEntry(createDocument(9, 6, -1, -2, 0)));
    }

    @Test
    public void testMoreMasterSATEntriesThanSATSize() {
        // Master SAT extension sector 2 adds 127 SIDs to the single SID the SAT size allows for
        byte[] bytes = createDocument(9, 6, 1, 2, 1);
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        buffer.position(512 * 3);
        for (int i = 0; i < 127; i++) {
            buffer.putInt(1);
        }
        buffer.putInt(-2);

        assertThrows(CorruptDocumentException.class, () -> readRootEntry(bytes));
    }

    @Test
    public void testCyclicMasterSATChain() {
        // Master SAT extension sector 2 points back to itself
        byte[] bytes = createDocument(9, 6, 300, 2, 300);
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        buffer.position(512 * 3);
        for (int i = 0; i < 127; i++) {
            buffer.putInt(1);
        }
        buffer.putInt(2);

        assertThrows(CorruptDocumentException.class, () -> readRootEntry(bytes));
    }

    @Test
    public void testNegativeMasterSATSId() {
        assertThrows(CorruptDocumentException.class, () -> readRootEntry(createDocument(9, 6, 1, -5, 1)));
    }

    @Test
    public void testEntryNameLengthTooShort() {
        // The directory sector is all zeros, so the root entry name length is 0
        assertThrows(CorruptDocumentException.class, () -> readRootEntry(createDocument(-2)));
    }

    @Test
    public void testEntryNameLengthTooLong() {
        byte[] bytes = createDocument(-2);
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        buffer.position(512 * 2 + 64);
        buffer.putShort((short) 0x7fff);

        assertThrows(CorruptDocumentException.class, () -> readRootEntry(bytes));
    }

    private static void readRootEntry(final byte[] document) throws IOException {
        new CompoundDocument(new ByteArrayInputStream(document)).getRootEntry();
    }

    private static int readShortStream(final byte[] document) throws IOException {
        CompoundDocument compoundDocument = new CompoundDocument(new ByteArrayInputStream(document));
        Entry entry = compoundDocument.getRootEntry().getChildEntry("x");

        assertNotNull(entry);

        return entry.getInputStream().read();
    }

    // Minimal document with a single SAT sector, where the directory chain starts at sector 1 and SAT[1] is nextSId
    private static byte[] createDocument(final int nextSId) {
        ByteBuffer buffer = ByteBuffer.allocate(512 * 3).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(CompoundDocument.MAGIC);
        buffer.position(28);
        buffer.putShort((short) 0xfffe).putShort((short) 9).putShort((short) 6);
        buffer.position(44);
        buffer.putInt(1).putInt(1); // SAT size, directory SId
        buffer.position(56);
        buffer.putInt(4096).putInt(-2).putInt(0).putInt(-2).putInt(0); // Min stream size, no short SAT, no extra master SAT
        buffer.putInt(0); // Master SAT: SAT in sector 0
        for (int i = 1; i < 109; i++) {
            buffer.putInt(-1);
        }
        buffer.putInt(-3).putInt(nextSId);
        for (int i = 2; i < 128; i++) {
            buffer.putInt(-1);
        }

        return buffer.array();
    }

    // Minimal document header, with the fields used to size and index the sector tables passed in
    private static byte[] createDocument(final int sectorSizeShift, final int shortSectorSizeShift,
                                         final int satSize, final int masterSATSId, final int masterSATSize) {
        ByteBuffer buffer = ByteBuffer.allocate(512 * 4).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(CompoundDocument.MAGIC);
        buffer.position(28);
        buffer.putShort((short) 0xfffe).putShort((short) sectorSizeShift).putShort((short) shortSectorSizeShift);
        buffer.position(44);
        buffer.putInt(satSize).putInt(1); // SAT size, directory SId
        buffer.position(56);
        buffer.putInt(4096).putInt(-2).putInt(0).putInt(masterSATSId).putInt(masterSATSize); // Min stream size, no short SAT
        buffer.putInt(0); // Master SAT: SAT in sector 0
        for (int i = 1; i < 109; i++) {
            buffer.putInt(-1);
        }
        buffer.putInt(-3).putInt(-2); // SAT: SAT sector, directory end of chain
        for (int i = 2; i < 128; i++) {
            buffer.putInt(-1);
        }

        return buffer.array();
    }

    // Minimal document with a root storage holding a single short stream named "x"
    private static byte[] createShortStreamDocument(final int shortSectorSizeShift) {
        ByteBuffer buffer = ByteBuffer.allocate(512 * 5).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(CompoundDocument.MAGIC);
        buffer.position(28);
        buffer.putShort((short) 0xfffe).putShort((short) 9).putShort((short) shortSectorSizeShift);
        buffer.position(44);
        buffer.putInt(1).putInt(1); // SAT size, directory SId
        buffer.position(56);
        buffer.putInt(4096).putInt(3).putInt(1).putInt(-2).putInt(0); // Min stream size, short SAT in sector 3
        buffer.putInt(0); // Master SAT: SAT in sector 0
        for (int i = 1; i < 109; i++) {
            buffer.putInt(-1);
        }
        // SAT: SAT sector, directory, short stream container, short SAT
        buffer.putInt(-3).putInt(-2).putInt(-2).putInt(-2);
        for (int i = 4; i < 128; i++) {
            buffer.putInt(-1);
        }

        writeEntry(buffer, 512 * 2, "Root", Entry.ROOT_STORAGE, 1, 2, 512);
        writeEntry(buffer, 512 * 2 + Entry.LENGTH, "x", Entry.USER_STREAM, -1, 0, 64);

        buffer.position(512 * 4);
        buffer.putInt(-2); // Short SAT: single short sector, end of chain

        return buffer.array();
    }

    private static void writeEntry(final ByteBuffer buffer, final int offset, final String name, final int type,
                                   final int rootNodeDId, final int startSId, final int streamSize) {
        byte[] utf16 = name.getBytes(StandardCharsets.UTF_16LE);

        buffer.position(offset);
        buffer.put(utf16);
        buffer.position(offset + 64);
        buffer.putShort((short) (utf16.length + 2));
        buffer.put((byte) type).put((byte) 1); // Type, node color
        buffer.putInt(-1).putInt(-1).putInt(rootNodeDId); // Previous, next, root node DId
        buffer.position(offset + 116); // Skip UID, user flags and the time stamps
        buffer.putInt(startSId).putInt(streamSize);
    }
}
