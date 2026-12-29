/*
 * Copyright (c) 2015, Harald Kuhr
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

package com.twelvemonkeys.imageio.plugins.hdr;

import com.twelvemonkeys.imageio.stream.ByteArrayImageInputStream;
import com.twelvemonkeys.imageio.util.ImageReaderAbstractTest;

import org.junit.jupiter.api.Test;

import javax.imageio.IIOException;
import javax.imageio.ImageIO;
import javax.imageio.spi.ImageReaderSpi;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * HDRImageReaderTest
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by $Author: haraldk$
 * @version $Id: HDRImageReaderTest.java,v 1.0 03.07.14 22:28 haraldk Exp$
 */
public class HDRImageReaderTest extends ImageReaderAbstractTest<HDRImageReader> {
    @Override
    protected ImageReaderSpi createProvider() {
        return new HDRImageReaderSpi();
    }

    @Override
    protected List<TestData> getTestData() {
        return Collections.singletonList(
                new TestData(getClassLoaderResource("/hdr/memorial_o876.hdr"), new Dimension(512, 768))
        );
    }

    @Override
    protected List<TestData> getTestDataForAffineTransformOpCompatibility() {
        // HDR images uses floating point buffers...
        return emptyList();
    }

    @Override
    protected List<String> getFormatNames() {
        return Arrays.asList("HDR", "hdr", "RGBE", "rgbe");
    }

    @Override
    protected List<String> getSuffixes() {
        return Arrays.asList("hdr", "rgbe", "xyze");
    }

    @Override
    protected List<String> getMIMETypes() {
        return Collections.singletonList(
                "image/vnd.radiance"
        );
    }

    @Test
    public void testMalformedHeader() throws IOException {
        HDRImageReader reader = createReader();

        try {
            assertReadThrows(reader, EOFException.class, "#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n");
            assertReadThrows(reader, IIOException.class, "#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n\n-Y 1\n");
            assertReadThrows(reader, IIOException.class, "#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n\n-Y x +X 1\n");
            assertReadThrows(reader, IIOException.class, "#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n\n-Y 1 +X -1\n");
            assertReadThrows(reader, IIOException.class, "#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n\n-Y 0 +X 1\n");
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testReadHighExpansionRatio() throws IOException {
        // Single color image, using only runs of maximum length (127)
        int width = 127 * 8;
        int height = 16;

        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(("#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n\n-Y " + height + " +X " + width + "\n").getBytes(StandardCharsets.US_ASCII));

        for (int y = 0; y < height; y++) {
            data.write(new byte[] {2, 2, (byte) (width >> 8), (byte) width});

            for (int value : new int[] {128, 64, 0, 128}) {
                for (int x = 0; x < width; x += 127) {
                    data.write(128 + 127);
                    data.write(value);
                }
            }
        }

        HDRImageReader reader = createReader();

        try (ImageInputStream input = new ByteArrayImageInputStream(data.toByteArray())) {
            reader.setInput(input);

            BufferedImage image = reader.read(0);

            assertEquals(width, image.getWidth());
            assertEquals(height, image.getHeight());
            assertEquals(image.getRGB(0, 0), image.getRGB(width - 1, height - 1));
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testReadExcessiveExpansionRatioRejected() throws IOException {
        byte[] data = "#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n\n-Y 10000 +X 10000\n".getBytes(StandardCharsets.US_ASCII);

        HDRImageReader reader = createReader();

        try (ImageInputStream input = new ByteArrayImageInputStream(data)) {
            reader.setInput(input);

            assertThrows(IIOException.class, () -> reader.read(0));
        }
        finally {
            reader.dispose();
        }
    }

    private static void assertReadThrows(HDRImageReader reader, Class<? extends IOException> expected, String data) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data.getBytes(StandardCharsets.US_ASCII)))) {
            reader.setInput(input);

            assertThrows(expected, () -> reader.read(0));
        }
    }
}
