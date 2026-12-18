/*
 * Copyright (c) 2013, Harald Kuhr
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

import com.twelvemonkeys.imageio.metadata.AbstractDirectory;
import com.twelvemonkeys.imageio.metadata.AbstractEntry;
import com.twelvemonkeys.imageio.metadata.CompoundDirectory;
import com.twelvemonkeys.imageio.metadata.Directory;
import com.twelvemonkeys.imageio.metadata.Entry;
import com.twelvemonkeys.imageio.metadata.MetadataWriterAbstractTest;
import com.twelvemonkeys.imageio.metadata.exif.EXIF;
import com.twelvemonkeys.imageio.stream.ByteArrayImageInputStream;
import com.twelvemonkeys.io.FastByteArrayOutputStream;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.ImageOutputStreamImpl;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * TIFFWriterTest
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by $Author: haraldk$
 * @version $Id: TIFFWriterTest.java,v 1.0 18.07.13 09:53 haraldk Exp$
 */
public class TIFFWriterTest extends MetadataWriterAbstractTest {

    @Override
    protected InputStream getData() throws IOException {
        return getResource("/exif/exif-jpeg-segment.bin").openStream();
    }

    protected TIFFReader createReader() {
        return new TIFFReader();
    }

    @Override
    protected TIFFWriter createWriter() {
        return new TIFFWriter();
    }

    @Test
    public void testWriteReadSimple() throws IOException {
        ArrayList<Entry> entries = new ArrayList<>();
        entries.add(new TIFFEntry(TIFF.TAG_ORIENTATION, TIFF.TYPE_SHORT, 1));
        entries.add(new TIFFEntry(TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1600));
        entries.add(new AbstractEntry(TIFF.TAG_IMAGE_HEIGHT, 900) {});
        entries.add(new TIFFEntry(TIFF.TAG_ARTIST, TIFF.TYPE_ASCII, "Harald K."));
        entries.add(new AbstractEntry(TIFF.TAG_SOFTWARE, "TwelveMonkeys ImageIO") {});
        Directory directory = new AbstractDirectory(entries) {};

        ByteArrayOutputStream output = new FastByteArrayOutputStream(1024);

        try (ImageOutputStream imageStream = ImageIO.createImageOutputStream(output)) {
            createWriter().write(directory, imageStream);
            imageStream.flush();

            assertEquals(output.size(), imageStream.getStreamPosition());
        }

        byte[] data = output.toByteArray();

        assertEquals(106, data.length);
        assertEquals('M', data[0]);
        assertEquals('M', data[1]);
        assertEquals(0, data[2]);
        assertEquals(42, data[3]);

        Directory read = new TIFFReader().read(new ByteArrayImageInputStream(data));

        assertNotNull(read);
        assertEquals(5, read.size());

        // TODO: Assert that the tags are written in ascending order (don't test the read directory, but the file structure)!

        assertNotNull(read.getEntryById(TIFF.TAG_SOFTWARE));
        assertEquals("TwelveMonkeys ImageIO", read.getEntryById(TIFF.TAG_SOFTWARE).getValue());

        assertNotNull(read.getEntryById(TIFF.TAG_IMAGE_WIDTH));
        assertEquals(1600, read.getEntryById(TIFF.TAG_IMAGE_WIDTH).getValue());

        assertNotNull(read.getEntryById(TIFF.TAG_IMAGE_HEIGHT));
        assertEquals(900, read.getEntryById(TIFF.TAG_IMAGE_HEIGHT).getValue());

        assertNotNull(read.getEntryById(TIFF.TAG_ORIENTATION));
        assertEquals(1, read.getEntryById(TIFF.TAG_ORIENTATION).getValue());

        assertNotNull(read.getEntryById(TIFF.TAG_ARTIST));
        assertEquals("Harald K.", read.getEntryById(TIFF.TAG_ARTIST).getValue());
    }

    @Test
    public void testWriteMotorola() throws IOException {
        ArrayList<Entry> entries = new ArrayList<>();
        entries.add(new AbstractEntry(TIFF.TAG_SOFTWARE, "TwelveMonkeys ImageIO") {});
        entries.add(new TIFFEntry(TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_LONG, Integer.MAX_VALUE));
        Directory directory = new AbstractDirectory(entries) {};

        ByteArrayOutputStream output = new FastByteArrayOutputStream(1024);

        try (ImageOutputStream imageStream = ImageIO.createImageOutputStream(output)) {
            imageStream.setByteOrder(ByteOrder.BIG_ENDIAN); // BE = Motorola

            createWriter().write(directory, imageStream);
            imageStream.flush();

            assertEquals(output.size(), imageStream.getStreamPosition());
        }

        byte[] data = output.toByteArray();

        assertEquals(60, data.length);
        assertEquals('M', data[0]);
        assertEquals('M', data[1]);
        assertEquals(0, data[2]);
        assertEquals(42, data[3]);

        Directory read = new TIFFReader().read(new ByteArrayImageInputStream(data));

        assertNotNull(read);
        assertEquals(2, read.size());
        assertNotNull(read.getEntryById(TIFF.TAG_SOFTWARE));
        assertEquals("TwelveMonkeys ImageIO", read.getEntryById(TIFF.TAG_SOFTWARE).getValue());
        assertNotNull(read.getEntryById(TIFF.TAG_IMAGE_WIDTH));
        assertEquals((long) Integer.MAX_VALUE, read.getEntryById(TIFF.TAG_IMAGE_WIDTH).getValue());
    }

    @Test
    public void testWriteIntel() throws IOException {
        ArrayList<Entry> entries = new ArrayList<>();
        entries.add(new AbstractEntry(TIFF.TAG_SOFTWARE, "TwelveMonkeys ImageIO") {});
        entries.add(new TIFFEntry(TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_LONG, Integer.MAX_VALUE));
        Directory directory = new AbstractDirectory(entries) {};

        ByteArrayOutputStream output = new FastByteArrayOutputStream(1024);

        try (ImageOutputStream imageStream = ImageIO.createImageOutputStream(output)) {
            imageStream.setByteOrder(ByteOrder.LITTLE_ENDIAN); // LE = Intel

            createWriter().write(directory, imageStream);
            imageStream.flush();

            assertEquals(output.size(), imageStream.getStreamPosition());
        }

        byte[] data = output.toByteArray();

        assertEquals(60, data.length);
        assertEquals('I', data[0]);
        assertEquals('I', data[1]);
        assertEquals(42, data[2]);
        assertEquals(0, data[3]);

        Directory read = new TIFFReader().read(new ByteArrayImageInputStream(data));

        assertNotNull(read);
        assertEquals(2, read.size());
        assertNotNull(read.getEntryById(TIFF.TAG_SOFTWARE));
        assertEquals("TwelveMonkeys ImageIO", read.getEntryById(TIFF.TAG_SOFTWARE).getValue());
        assertNotNull(read.getEntryById(TIFF.TAG_IMAGE_WIDTH));
        assertEquals((long) Integer.MAX_VALUE, read.getEntryById(TIFF.TAG_IMAGE_WIDTH).getValue());
    }

    @Test
    public void testNesting() throws IOException {
        TIFFEntry artist = new TIFFEntry(TIFF.TAG_SOFTWARE, TIFF.TYPE_ASCII, "TwelveMonkeys ImageIO");

        TIFFEntry subSubSubSubIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(artist)));
        TIFFEntry subSubSubIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(subSubSubSubIFD)));
        TIFFEntry subSubIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(subSubSubIFD)));
        TIFFEntry subIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(subSubIFD)));

        Directory directory = new IFD(Collections.<Entry>singletonList(subIFD));

        ByteArrayOutputStream output = new FastByteArrayOutputStream(1024);

        try (ImageOutputStream imageStream = ImageIO.createImageOutputStream(output)) {
            createWriter().write(directory, imageStream);
            imageStream.flush();

            assertEquals(output.size(), imageStream.getStreamPosition());
        }

        Directory read = new TIFFReader().read(new ByteArrayImageInputStream(output.toByteArray()));

        assertNotNull(read);
        assertEquals(1, read.size());
        assertEquals(subIFD, read.getEntryById(TIFF.TAG_SUB_IFD)); // Recursively tests content!
    }

    @Test
    public void testReadWriteRead() throws IOException {
        Directory original = createReader().read(getDataAsIIS());

        ByteArrayOutputStream output = new FastByteArrayOutputStream(256);

        try (ImageOutputStream imageOutput = ImageIO.createImageOutputStream(output)) {
            createWriter().write(original, imageOutput);
        }

        Directory read = createReader().read(new ByteArrayImageInputStream(output.toByteArray()));

        assertEquals(original, read);
    }

    @Test
    public void testComputeIFDSize() throws IOException {
        ArrayList<Entry> entries = new ArrayList<>();
        entries.add(new TIFFEntry(TIFF.TAG_ORIENTATION, TIFF.TYPE_SHORT, 1));
        entries.add(new TIFFEntry(TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1600));
        entries.add(new AbstractEntry(TIFF.TAG_IMAGE_HEIGHT, 900) {});
        entries.add(new TIFFEntry(TIFF.TAG_ARTIST, TIFF.TYPE_ASCII, "Harald K."));
        entries.add(new AbstractEntry(TIFF.TAG_SOFTWARE, "TwelveMonkeys ImageIO") {});

        TIFFWriter writer = createWriter();

        ImageOutputStream stream = new NullImageOutputStream();
        writer.writeIFD(entries, stream);

        assertEquals(94, writer.computeIFDSize(entries));
        assertEquals(98, stream.getStreamPosition());
    }

    @Test
    public void testWriteASCIIArray() throws IOException {
        ArrayList<Entry> entries = new ArrayList<>();
        String[] strings = new String [] {"Twelve", "Monkeys", "ImageIO"};
        entries.add(new TIFFEntry(TIFF.TAG_SOFTWARE, strings));
        Directory directory = new IFD(entries);

        ByteArrayOutputStream output = new FastByteArrayOutputStream(1024);

        try (ImageOutputStream imageStream = ImageIO.createImageOutputStream(output)) {
            imageStream.setByteOrder(ByteOrder.LITTLE_ENDIAN); // LE = Intel
            createWriter().write(directory, imageStream);
        }

        byte[] data = output.toByteArray();
        Directory read = new TIFFReader().read(new ByteArrayImageInputStream(data));

        assertNotNull(read.getEntryById(TIFF.TAG_SOFTWARE));
        assertInstanceOf(String[].class, read.getEntryById(TIFF.TAG_SOFTWARE).getValue(), "value not an string array");
        assertArrayEquals(strings, (String[]) read.getEntryById(TIFF.TAG_SOFTWARE).getValue());
    }

    @Test
    public void testComputeIFDSizeNested() throws IOException {
        TIFFEntry artist = new TIFFEntry(TIFF.TAG_SOFTWARE, TIFF.TYPE_ASCII, "TwelveMonkeys ImageIO");

        TIFFEntry subSubSubSubIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(artist)));
        TIFFEntry subSubSubIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(subSubSubSubIFD)));
        TIFFEntry subSubIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(subSubSubIFD)));
        TIFFEntry subIFD = new TIFFEntry(TIFF.TAG_SUB_IFD, TIFF.TYPE_LONG, new IFD(Collections.singletonList(subSubIFD)));

        List<Entry> entries = Collections.singletonList(subIFD);

        TIFFWriter writer = createWriter();

        ImageOutputStream stream = new NullImageOutputStream();
        writer.writeIFD(entries, stream);

        assertEquals(92, writer.computeIFDSize(entries)); // 92 = 5 * (2 + 12) + 22
        assertEquals(96, stream.getStreamPosition()); // 96 = 4 + 5 * (2 + 12) + 22
    }

    @Test
    void testWriteNestedExifIFD() throws IOException {
        String expectedUserComment = "This ia the expected user comment";
        String expectedDateTime = "2026:01:01 00:00:01";

        List<Entry> entries = new ArrayList<>();
        List<Entry> subDirectoryEntries = new ArrayList<>();
        subDirectoryEntries.add(new TIFFEntry(EXIF.TAG_USER_COMMENT, TIFF.TYPE_ASCII, expectedUserComment));
        entries.add(new TIFFEntry(TIFF.TAG_DATE_TIME, expectedDateTime));
        entries.add(new TIFFEntry(TIFF.TAG_EXIF_IFD, TIFF.TYPE_IFD, new IFD(subDirectoryEntries)));
        // NOTE! For the test, it is important that this tag is > Exif IFD and inside IDF0 (even if this is an Exif tag)
        entries.add(new TIFFEntry(EXIF.TAG_DATE_TIME_ORIGINAL, TIFF.TYPE_ASCII, expectedDateTime));

        IFD expectedSub = new IFD(subDirectoryEntries);
        IFD expected = new IFD(entries);

        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            // Write the TIFF w/Exif sub IFD
            try (ImageOutputStream stream = new MemoryCacheImageOutputStream(bytes)) {
                new TIFFWriter().write(expected, stream);
            }

            try (ImageInputStream stream = new ByteArrayImageInputStream(bytes.toByteArray())) {
                // Read the TIFF back, and compare content
                Directory directory = new TIFFReader().read(stream);

                Entry dateTimeEntry = directory.getEntryById(EXIF.TAG_DATE_TIME_ORIGINAL);
                assertNotNull(dateTimeEntry);
                assertEquals(expectedDateTime, dateTimeEntry.getValue());

                Entry exifEntry = directory.getEntryById(TIFF.TAG_EXIF_IFD);
                IFD exifIFD = (IFD) exifEntry.getValue();

                Entry userCommentEntry = exifIFD.getEntryById(EXIF.TAG_USER_COMMENT);
                assertNotNull(userCommentEntry);

                assertEquals(expectedUserComment, userCommentEntry.getValue());
                assertEquals(expectedSub, exifIFD);
                assertEquals(expected, ((CompoundDirectory) directory).getDirectory(0));
            }
        }
    }

    @Test
    public void testWriteIFDAndValuesOnWordBoundary() throws IOException {
        // See issue #1092, the IFD and values must begin on a word boundary
        ArrayList<Entry> entries = new ArrayList<>();
        entries.add(new TIFFEntry(TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1600));
        entries.add(new TIFFEntry(TIFF.TAG_DOCUMENT_NAME, TIFF.TYPE_ASCII, "Odd")); // 4 bytes, inline
        entries.add(new TIFFEntry(TIFF.TAG_SOFTWARE, TIFF.TYPE_ASCII, "TwelveMonkeys")); // 14 bytes
        entries.add(new TIFFEntry(TIFF.TAG_ARTIST, TIFF.TYPE_ASCII, "Harald K")); // 9 bytes
        entries.add(new TIFFEntry(TIFF.TAG_JPEG_TABLES, TIFF.TYPE_UNDEFINED, new byte[] {1, 2, 3, 4, 5})); // 5 bytes
        entries.add(new TIFFEntry(TIFF.TAG_COPYRIGHT, TIFF.TYPE_ASCII, "(C) 12")); // 7 bytes
        Directory directory = new IFD(entries);

        ByteArrayOutputStream output = new FastByteArrayOutputStream(1024);

        try (ImageOutputStream imageStream = ImageIO.createImageOutputStream(output)) {
            createWriter().write(directory, imageStream);
        }

        byte[] data = output.toByteArray();
        assertWordAligned(data, 4);

        Directory read = new TIFFReader().read(new ByteArrayImageInputStream(data));
        assertEquals(directory, ((CompoundDirectory) read).getDirectory(0));
    }

    @Test
    public void testWriteIFDAtOddStreamPositionOnWordBoundary() throws IOException {
        // See issue #1092, the IFD must begin on a word boundary, even if the data before it has odd length
        ArrayList<Entry> entries = new ArrayList<>();
        entries.add(new TIFFEntry(TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1600));
        entries.add(new TIFFEntry(TIFF.TAG_SOFTWARE, TIFF.TYPE_ASCII, "TwelveMonkeys")); // 14 bytes
        Directory directory = new IFD(entries);

        ByteArrayOutputStream output = new FastByteArrayOutputStream(1024);

        TIFFWriter writer = createWriter();
        try (ImageOutputStream imageStream = ImageIO.createImageOutputStream(output)) {
            writer.writeTIFFHeader(imageStream);
            writer.writeOffset(imageStream, 0); // IFD0 pointer, updated below
            imageStream.write(new byte[] {1, 2, 3}); // "Image data" of odd length

            long pointerOffset = imageStream.getStreamPosition();
            long ifdOffset = writer.writeIFD(entries, imageStream);
            writer.writeOffset(imageStream, 0); // No next IFD

            assertEquals(0, ifdOffset % 2, "IFD offset not on word boundary: " + ifdOffset);

            imageStream.seek(4);
            writer.writeOffset(imageStream, ifdOffset);
            assertEquals(11, pointerOffset);
        }

        byte[] data = output.toByteArray();
        assertWordAligned(data, 4);

        Directory read = new TIFFReader().read(new ByteArrayImageInputStream(data));
        assertEquals(directory, ((CompoundDirectory) read).getDirectory(0));
    }

    private static void assertWordAligned(final byte[] data, final int ifdPointerOffset) throws IOException {
        try (ImageInputStream input = new ByteArrayImageInputStream(data)) {
            input.setByteOrder(data[0] == 'I' ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
            input.seek(ifdPointerOffset);

            long ifdOffset = input.readUnsignedInt();
            assertEquals(0, ifdOffset % 2, "IFD offset not on word boundary: " + ifdOffset);

            input.seek(ifdOffset);
            int count = input.readUnsignedShort();

            for (int i = 0; i < count; i++) {
                int tag = input.readUnsignedShort();
                int type = input.readUnsignedShort();
                long valueCount = input.readUnsignedInt();
                long valueOffset = input.readUnsignedInt();

                if (TIFF.TYPE_LENGTHS[type] * valueCount > 4) {
                    assertEquals(0, valueOffset % 2, "Value offset for tag " + tag + " not on word boundary: " + valueOffset);
                }
            }
        }
    }

    private static final class NullImageOutputStream extends ImageOutputStreamImpl {
        @Override
        public void write(int b) {
            streamPos++;
        }

        @Override
        public void write(byte[] b, int off, int len) {
            streamPos += len;
        }

        @Override
        public int read() {
            throw new UnsupportedOperationException("Method read not implemented");
        }

        @Override
        public int read(byte[] b, int off, int len) {
            throw new UnsupportedOperationException("Method read not implemented");
        }
    }
}
