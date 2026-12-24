/*
 * Copyright (c) 2024, Harald Kuhr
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

package com.twelvemonkeys.imageio.plugins.dds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.twelvemonkeys.imageio.stream.ByteArrayImageInputStream;
import com.twelvemonkeys.imageio.util.ImageReaderAbstractTest;

import javax.imageio.IIOException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataFormatImpl;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.spi.ImageReaderSpi;
import javax.imageio.stream.ImageInputStream;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.w3c.dom.NodeList;

public class DDSImageReaderTest extends ImageReaderAbstractTest<DDSImageReader> {
    @Override
    protected ImageReaderSpi createProvider() {
        return new DDSImageReaderSpi();
    }

    @Override
    protected List<TestData> getTestData() {
        Dimension dim256 = new Dimension(256, 256);
        Dimension dim128 = new Dimension(128, 128);
        Dimension dim64 = new Dimension(64, 64);
        Dimension dim32 = new Dimension(32, 32);
        Dimension dim16 = new Dimension(16, 16);
        Dimension dim8 = new Dimension(8, 8);
        Dimension dim4 = new Dimension(4, 4);
        Dimension dim2 = new Dimension(2, 2);
        Dimension dim1 = new Dimension(1, 1);

        return Arrays.asList(
                new TestData(getClassLoaderResource("/dds/dds_A1R5G5B5.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_A1R5G5B5_mipmap.dds"), dim256, dim128, dim64, dim32, dim16, dim8, dim4, dim2, dim1),
                new TestData(getClassLoaderResource("/dds/dds_A4R4G4B4.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_A4R4G4B4_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_A8B8G8R8.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_A8B8G8R8_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_A8R8G8B8.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_A8R8G8B8_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_DXT1.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_DXT1_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_DXT2.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_DXT2_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_DXT3.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_DXT3_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_DXT4.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_DXT4_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_DXT5.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_DXT5_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_R5G6B5.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_R5G6B5_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_R8G8B8.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_R8G8B8_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_X1R5G5B5.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_X1R5G5B5_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_X4R4G4B4.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_X4R4G4B4_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_X8B8G8R8.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_X8B8G8R8_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dds_X8R8G8B8.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dds_X8R8G8B8_mipmap.dds"), dim256, dim128, dim64),
                new TestData(getClassLoaderResource("/dds/dxt10_BC1_sRGB.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dxt10_BC2_sRGB.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dxt10_BC3_sRGB.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dxt10_B8G8R8A8.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dxt10_B8G8R8X8.dds"), dim256),
                new TestData(getClassLoaderResource("/dds/dxt10_R8G8B8A8.dds"), dim256)
        );
    }

    @Override
    protected List<String> getFormatNames() {
        return Arrays.asList("DDS", "dds");
    }

    @Override
    protected List<String> getSuffixes() {
        return Collections.singletonList("dds");
    }

    @Override
    protected List<String> getMIMETypes() {
        return Collections.singletonList("image/vnd-ms.dds");
    }

    @Test
    void metadataDXT5() throws IOException {
        ImageReader reader = createReader();

        try (ImageInputStream inputStream = ImageIO.createImageInputStream(getClassLoaderResource("/dds/dds_DXT5.dds"))) {
            reader.setInput(inputStream);

            IIOMetadata metadata = reader.getImageMetadata(0);
            IIOMetadataNode tree = (IIOMetadataNode) metadata.getAsTree(IIOMetadataFormatImpl.standardMetadataFormatName);

            NodeList compressionTypeNames = tree.getElementsByTagName("CompressionTypeName");
            assertEquals(1, compressionTypeNames.getLength());
            IIOMetadataNode compressionTypeName = (IIOMetadataNode) compressionTypeNames.item(0);
            assertEquals("DXT5", compressionTypeName.getAttribute("value"));

            NodeList losslesses = tree.getElementsByTagName("Lossless");
            assertEquals(1, losslesses.getLength());
            IIOMetadataNode lossless = (IIOMetadataNode) losslesses.item(0);
            assertEquals("FALSE", lossless.getAttribute("value"));

            NodeList bitsPerSamples = tree.getElementsByTagName("BitsPerSample");
            assertEquals(1, bitsPerSamples.getLength());
            IIOMetadataNode bitsPerSample = (IIOMetadataNode) bitsPerSamples.item(0);
            assertEquals("8 8 8 8", bitsPerSample.getAttribute("value"));

            NodeList alphas = tree.getElementsByTagName("Alpha");
            assertEquals(1, alphas.getLength());
            IIOMetadataNode alpha = (IIOMetadataNode) alphas.item(0);
            assertEquals("nonpremultiplied", alpha.getAttribute("value"));
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    void metadataRGB565() throws IOException {
        ImageReader reader = createReader();

        try (ImageInputStream inputStream = ImageIO.createImageInputStream(getClassLoaderResource("/dds/dds_R5G6B5.dds"))) {
            reader.setInput(inputStream);

            IIOMetadata metadata = reader.getImageMetadata(0);
            IIOMetadataNode tree = (IIOMetadataNode) metadata.getAsTree(IIOMetadataFormatImpl.standardMetadataFormatName);

            NodeList compressions = tree.getElementsByTagName("Compression");
            assertEquals(0, compressions.getLength());

            NodeList bitsPerSamples = tree.getElementsByTagName("BitsPerSample");
            assertEquals(1, bitsPerSamples.getLength());
            IIOMetadataNode bitsPerSample = (IIOMetadataNode) bitsPerSamples.item(0);
            assertEquals("5 6 5 0", bitsPerSample.getAttribute("value")); // or "5 6 5"

            NodeList alphas = tree.getElementsByTagName("Alpha");
            assertEquals(1, alphas.getLength());
            IIOMetadataNode alpha = (IIOMetadataNode) alphas.item(0);
            assertEquals("none", alpha.getAttribute("value"));
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    void readDXT3Alpha() throws IOException {
        // Single 4x4 block, alpha is 4 bits per pixel, first pixel in the least significant bits
        ByteBuffer dds = ByteBuffer.allocate(144).order(ByteOrder.LITTLE_ENDIAN);
        dds.putInt(DDS.MAGIC).putInt(DDS.HEADER_SIZE).putInt(0x1007).putInt(4).putInt(4);
        dds.position(76);
        dds.putInt(DDS.PIXELFORMAT_SIZE).putInt(0x4).putInt(DDSType.DXT3.fourCC());
        dds.position(128);
        dds.putLong(0xFEDCBA9876543210L);
        dds.putShort((short) 0xF800).putShort((short) 0).putInt(0); // All red

        ImageReader reader = createReader();

        try {
            reader.setInput(new ByteArrayImageInputStream(dds.array()));
            BufferedImage image = reader.read(0);

            for (int i = 0; i < 16; i++) {
                assertEquals((i * 17) << 24 | 0xFF0000, image.getRGB(i % 4, i / 4), "Pixel " + i);
            }
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    void readDimensionsTooLarge() throws IOException {
        // 65536 x 65536 DXT5, block data length overflows int to 0
        ByteBuffer dds = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN);
        dds.putInt(DDS.MAGIC).putInt(DDS.HEADER_SIZE).putInt(0x1007).putInt(65536).putInt(65536);
        dds.position(76);
        dds.putInt(DDS.PIXELFORMAT_SIZE).putInt(0x4).putInt(DDSType.DXT5.fourCC());

        ImageReader reader = createReader();

        try {
            reader.setInput(new ByteArrayImageInputStream(dds.array()));
            assertThrows(IIOException.class, () -> reader.read(0));
        }
        finally {
            reader.dispose();
        }
    }
}
