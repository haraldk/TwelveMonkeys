/*
 * Copyright (c) 2008, Harald Kuhr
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

package com.twelvemonkeys.image;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.awt.Transparency;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ComponentColorModel;
import java.awt.image.DataBuffer;
import java.awt.image.DirectColorModel;
import java.awt.image.ImagingOpException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.twelvemonkeys.image.ImageUtilTest.createImage;
import static org.junit.jupiter.api.Assertions.*;

/**
 * ResampleOpTestCase
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by $Author: haku $
 * @version $Id: //depot/branches/personal/haraldk/twelvemonkeys/release-2/twelvemonkeys-core/src/test/java/com/twelvemonkeys/image/ResampleOpTestCase.java#1 $
 */
public class ResampleOpTest {

    @Test
    void testCreateImage() {
        // Sanity test the create method
        BufferedImage image = createImage(79, 84);
        assertNotNull(image);
        assertEquals(79, image.getWidth());
        assertEquals(84, image.getHeight());
    }

    private void assertResample(final BufferedImage pImage, final int pWidth, final int pHeight, final int pFilterType) {
        BufferedImage result = new ResampleOp(pWidth, pHeight, pFilterType).filter(pImage, null);
        assertNotNull(result);
        assertEquals(pWidth, result.getWidth());
        assertEquals(pHeight, result.getHeight());

        result = new ResampleOp(pImage.getWidth(), pImage.getHeight(), pFilterType).filter(createImage(pWidth, pHeight), pImage);
        assertNotNull(result);
        assertEquals(pImage.getType(), result.getType());
        assertSame(pImage, result);
        assertEquals(pImage.getWidth(), result.getWidth());
        assertEquals(pImage.getHeight(), result.getHeight());

        result = new ResampleOp(pImage.getWidth(), pImage.getHeight(), pFilterType).filter(createImage(pWidth, pHeight), createImage(pWidth, pHeight, pImage.getType()));
        assertNotNull(result);
        assertEquals(pImage.getType(), result.getType());
        assertEquals(pWidth, result.getWidth());
        assertEquals(pHeight, result.getHeight());
    }

    private void assertResampleBufferedImageTypes(final int pFilterType) {
        List<String> exceptions = new ArrayList<>();

        // Test all image types in BufferedImage
        for (int type = BufferedImage.TYPE_INT_ARGB; type <= BufferedImage.TYPE_BYTE_INDEXED; type++) {
            // TODO: Does not currently work with TYPE_BYTE_GRAY or TYPE_USHORT_GRAY
            // TODO: FixMe!
            if ((pFilterType == ResampleOp.FILTER_POINT || pFilterType == ResampleOp.FILTER_TRIANGLE) &&
                    (type == BufferedImage.TYPE_BYTE_GRAY || type == BufferedImage.TYPE_USHORT_GRAY)) {
                continue;
            }

            BufferedImage image = createImage(10, 10, type);
            try {
                assertResample(image, 15, 5, pFilterType);
            }
            catch (ImagingOpException e) {
                // NOTE: It is currently allowed for filters to throw this exception, and it is PLATFORM DEPENDENT...
                System.err.println("WARNING: " + e.getMessage() + ", image: " + image);
                //e.printStackTrace();
            }
            catch (Throwable t) {
                exceptions.add(t + ": " + image);
            }
        }

        assertEquals(Collections.EMPTY_LIST, exceptions, "Filter threw exceptions: ");
    }

    // 1x1
    @Test
    void testResample1x1Point() {
        assertResample(createImage(1, 1), 10, 11, ResampleOp.FILTER_POINT);
    }

    @Test
    void testResample1x1Box() {
        assertResample(createImage(1, 1), 10, 11, ResampleOp.FILTER_BOX);
    }

    @Test
    void testResample1x1Triangle() {
        assertResample(createImage(1, 1), 19, 13, ResampleOp.FILTER_TRIANGLE);
    }

    @Test
    void testResample1x1Lanczos() {
        assertResample(createImage(1, 1), 7, 49, ResampleOp.FILTER_LANCZOS);
    }

    @Test
    void testResample1x1Gaussian() {
        assertResample(createImage(1, 1), 11, 34, ResampleOp.FILTER_GAUSSIAN);
    }

    @Test
    void testResample1x1Sinc() {
        assertResample(createImage(1, 1), 2, 8, ResampleOp.FILTER_BLACKMAN_SINC);
    }

    // 2x2
    @Test
    void testResample2x2Point() {
        assertResample(createImage(2, 2), 10, 11, ResampleOp.FILTER_POINT);
    }

    @Test
    void testResample2x2Box() {
        assertResample(createImage(2, 2), 10, 11, ResampleOp.FILTER_BOX);
    }

    @Test
    void testResample2x2Triangle() {
        assertResample(createImage(2, 2), 19, 13, ResampleOp.FILTER_TRIANGLE);
    }

    @Test
    void testResample2x2Lanczos() {
        assertResample(createImage(2, 2), 7, 49, ResampleOp.FILTER_LANCZOS);
    }

    @Test
    void testResample2x2Gaussian() {
        assertResample(createImage(2, 2), 11, 34, ResampleOp.FILTER_GAUSSIAN);
    }

    @Test
    void testResample2x2Sinc() {
        assertResample(createImage(2, 2), 2, 8, ResampleOp.FILTER_BLACKMAN_SINC);
    }

    // 3x3
    @Test
    void testResample3x3Point() {
        assertResample(createImage(3, 3), 10, 11, ResampleOp.FILTER_POINT);
    }

    @Test
    void testResample3x3Box() {
        assertResample(createImage(3, 3), 10, 11, ResampleOp.FILTER_BOX);
    }

    @Test
    void testResample3x3Triangle() {
        assertResample(createImage(3, 3), 19, 13, ResampleOp.FILTER_TRIANGLE);
    }

    @Test
    void testResample3x3Lanczos() {
        assertResample(createImage(3, 3), 7, 49, ResampleOp.FILTER_LANCZOS);
    }

    @Test
    void testResample3x3Gaussian() {
        assertResample(createImage(3, 3), 11, 34, ResampleOp.FILTER_GAUSSIAN);
    }

    @Test
    void testResample3x3Sinc() {
        assertResample(createImage(3, 3), 2, 8, ResampleOp.FILTER_BLACKMAN_SINC);
    }

    // 4x4
    @Test
    void testResample4x4Point() {
        assertResample(createImage(4, 4), 10, 11, ResampleOp.FILTER_POINT);
    }

    @Test
    void testResample4x4Box() {
        assertResample(createImage(4, 4), 10, 11, ResampleOp.FILTER_BOX);
    }

    @Test
    void testResample4x4Triangle() {
        assertResample(createImage(4, 4), 19, 13, ResampleOp.FILTER_TRIANGLE);
    }

    @Test
    void testResample4x4Lanczos() {
        assertResample(createImage(4, 4), 7, 49, ResampleOp.FILTER_LANCZOS);
    }

    @Test
    void testResample4x4Gaussian() {
        assertResample(createImage(4, 4), 11, 34, ResampleOp.FILTER_GAUSSIAN);
    }

    @Test
    void testResample4x4Sinc() {
        assertResample(createImage(4, 4), 2, 8, ResampleOp.FILTER_BLACKMAN_SINC);
    }

    // 20x20
    @Test
    void testResample20x20Point() {
        assertResample(createImage(20, 20), 10, 11, ResampleOp.FILTER_POINT);
    }

    @Test
    void testResample20x20Box() {
        assertResample(createImage(20, 20), 10, 11, ResampleOp.FILTER_BOX);
    }

    @Test
    void testResample20x20Triangle() {
        assertResample(createImage(20, 20), 19, 13, ResampleOp.FILTER_TRIANGLE);
    }

    @Test
    void testResample20x20Lanczos() {
        assertResample(createImage(20, 20), 7, 49, ResampleOp.FILTER_LANCZOS);
    }

    @Test
    void testResample20x20Gaussian() {
        assertResample(createImage(20, 20), 11, 34, ResampleOp.FILTER_GAUSSIAN);
    }

    @Test
    void testResample20x20Sinc() {
        assertResample(createImage(20, 20), 2, 8, ResampleOp.FILTER_BLACKMAN_SINC);
    }

    // 200x160
    @Test
    void testResample200x160Point() {
        assertResample(createImage(200, 160), 10, 11, ResampleOp.FILTER_POINT);
    }

    @Test
    void testResample200x160Box() {
        assertResample(createImage(200, 160), 10, 11, ResampleOp.FILTER_BOX);
    }

    @Test
    void testResample200x160Triangle() {
        assertResample(createImage(200, 160), 19, 13, ResampleOp.FILTER_TRIANGLE);
    }

    @Test
    void testResample200x160Lanczos() {
        assertResample(createImage(200, 160), 7, 49, ResampleOp.FILTER_LANCZOS);
    }

    @Test
    void testResample200x160Gaussian() {
        assertResample(createImage(200, 160), 11, 34, ResampleOp.FILTER_GAUSSIAN);
    }

    @Test
    void testResample200x160Sinc() {
        assertResample(createImage(200, 160), 2, 8, ResampleOp.FILTER_BLACKMAN_SINC);
    }

    // Test 10x10 -> 15x5 with different algorithms and types
    @Test
    void testResamplePoint() {
        assertResampleBufferedImageTypes(ResampleOp.FILTER_POINT);
    }

    @Test
    void testResampleBox() {
        assertResampleBufferedImageTypes(ResampleOp.FILTER_BOX);
    }

    @Test
    void testResampleTriangle() {
        assertResampleBufferedImageTypes(ResampleOp.FILTER_TRIANGLE);
    }

    @Test
    void testResampleLanczos() {
        assertResampleBufferedImageTypes(ResampleOp.FILTER_LANCZOS);
    }

    // https://github.com/haraldk/TwelveMonkeys/issues/195
    @Test
    void testAIOOBEHeight() {
        BufferedImage myImage = new BufferedImage(100, 354, BufferedImage.TYPE_INT_ARGB);

        for (int i = 19; i > 0; i--) {
            ResampleOp resampler = new ResampleOp(100, i, ResampleOp.FILTER_LANCZOS);
            BufferedImage resizedImage = resampler.filter(myImage, null);
            assertNotNull(resizedImage);
        }
    }

    // https://github.com/haraldk/TwelveMonkeys/issues/195
    @Test
    void testAIOOBEWidth() {
        BufferedImage myImage = new BufferedImage(2832, 283, BufferedImage.TYPE_INT_ARGB);

        for (int i = 145; i > 143; i--) {
            ResampleOp resampler = new ResampleOp(i, 14, ResampleOp.FILTER_LANCZOS);
            BufferedImage resizedImage = resampler.filter(myImage, null);
            assertNotNull(resizedImage);
        }
    }

    // At x = 3 the Catrom weights are [-1, 9, 9, -1] / 16, so the middle samples may overshoot.
    private static int[] resampleStripe(BufferedImage source, int[] edge, int[] middle) {
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                source.getRaster().setPixel(x, y, x == 0 || x == 3 ? edge : middle);
            }
        }

        BufferedImage result = new ResampleOp(8, 4, ResampleOp.FILTER_CATROM).filter(source, null);
        return result.getRaster().getPixel(3, 1, (int[]) null);
    }

    @Test
    void clampsPremultipliedColorsToAlpha() {
        BufferedImage source = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB_PRE);

        assertArrayEquals(new int[] {128, 0, 0, 128}, resampleStripe(source, new int[] {0, 0, 0, 128}, new int[] {128, 0, 0, 128}));
        assertArrayEquals(new int[] {0, 0, 0, 0}, resampleStripe(source, new int[] {0, 0, 0, 255}, new int[] {16, 0, 0, 16}));
    }

    @Test
    void clampsOnlyAfterBothPasses() {
        BufferedImage source = new BufferedImage(4, 4, BufferedImage.TYPE_4BYTE_ABGR_PRE);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                int red = y == 1 && (x == 1 || x == 2) ? 128 : 0;
                int green = y == 1 || y == 2 ? 128 : 0;
                source.getRaster().setPixel(x, y, new int[] {red, green, 64, 128});
            }
        }

        BufferedImage result = new ResampleOp(8, 8, ResampleOp.FILTER_CATROM).filter(source, null);

        // Clamping the horizontal red sample (144) too early would give 72 instead of 81.
        assertArrayEquals(new int[] {81, 128, 64, 128}, result.getRaster().getPixel(3, 3, (int[]) null));
    }

    @Test
    void preservesStraightAndOpaqueColors() {
        BufferedImage straight = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        BufferedImage opaque = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);

        assertArrayEquals(new int[] {144, 0, 0, 128}, resampleStripe(straight, new int[] {0, 0, 0, 128}, new int[] {128, 0, 0, 128}));
        assertArrayEquals(new int[] {144, 0, 0}, resampleStripe(opaque, new int[] {0, 0, 0}, new int[] {128, 0, 0}));
    }

    @Test
    void clampsPremultipliedGray() {
        ColorSpace gray = ColorSpace.getInstance(ColorSpace.CS_GRAY);
        ComponentColorModel model = new ComponentColorModel(gray, true, true, Transparency.TRANSLUCENT, DataBuffer.TYPE_USHORT);
        BufferedImage source = new BufferedImage(model, model.createCompatibleWritableRaster(4, 4), true, null);

        assertArrayEquals(new int[] {45000, 45000}, resampleStripe(source, new int[] {0, 45000}, new int[] {45000, 45000}));
    }

    @Test
    void scalesAlphaToColorDepth() {
        ColorSpace rgb = ColorSpace.getInstance(ColorSpace.CS_sRGB);
        DirectColorModel rgb10a2 = new DirectColorModel(rgb, 32, 0x3ff00000, 0xffc00, 0x3ff, 0xc0000000, true, DataBuffer.TYPE_INT);
        BufferedImage source = new BufferedImage(rgb10a2, rgb10a2.createCompatibleWritableRaster(4, 4), true, null);
        assertArrayEquals(new int[] {341, 144, 72, 1}, resampleStripe(source, new int[] {0, 0, 0, 1}, new int[] {341, 128, 64, 1}));

        DirectColorModel rgb565a8 = new DirectColorModel(rgb, 24, 0xf800, 0x7e0, 0x1f, 0xff0000, true, DataBuffer.TYPE_INT);
        BufferedImage white = new BufferedImage(rgb565a8, rgb565a8.createCompatibleWritableRaster(4, 4), true, null);
        white.setRGB(0, 0, 0x80ffffff);
        int[] pixel = white.getRaster().getPixel(0, 0, (int[]) null);
        assertArrayEquals(pixel, resampleStripe(white, pixel, pixel));
    }

    @Test
    void preservesInputAlpha() {
        for (int imageType = BufferedImage.TYPE_INT_RGB; imageType <= BufferedImage.TYPE_BYTE_INDEXED; imageType++) {
            BufferedImage source = new BufferedImage(10, 10, imageType);
            BufferedImage scaled = new ResampleOp(100, 100, ResampleOp.FILTER_LANCZOS).filter(source, null);

            assertNotNull(scaled);
            assertEquals(100, scaled.getWidth());
            assertEquals(100, scaled.getHeight());
            assertEquals(source.getColorModel().hasAlpha(), scaled.getColorModel().hasAlpha(), String.format("Alpha input/output differs for type: %s", imageType));
        }
    }

    @Test
    void preservesInputAlphaFastResample() {
        for (int imageType = BufferedImage.TYPE_INT_RGB; imageType <= BufferedImage.TYPE_BYTE_INDEXED; imageType++) {
            BufferedImage source = new BufferedImage(1, 1, imageType);

            // Resamples with unspecified filter + size smaller than min filter radius -> fastResample
            BufferedImage scaled = new ResampleOp(100, 100).filter(source, null);

            assertNotNull(scaled);
            assertEquals(100, scaled.getWidth());
            assertEquals(100, scaled.getHeight());
            assertEquals(source.getColorModel().hasAlpha(), scaled.getColorModel().hasAlpha(), String.format("Alpha input/output differs for type: %s", imageType));
        }
    }

    @Test
    void allowsResampleToLargerOutput() {
        for (int imageType = BufferedImage.TYPE_INT_RGB; imageType <= BufferedImage.TYPE_BYTE_INDEXED; imageType++) {
            BufferedImage source = new BufferedImage(10, 10, imageType);
            BufferedImage dest = new BufferedImage(40, 40, imageType);

            // dest is larger than scaled result
            BufferedImage scaled = new ResampleOp(20, 20, ResampleOp.FILTER_LANCZOS).filter(source, dest);

            assertSame(dest, scaled);
        }
    }

    @Test
    void allowsResampleToSmallerOutput() {
        for (int imageType = BufferedImage.TYPE_INT_RGB; imageType <= BufferedImage.TYPE_BYTE_INDEXED; imageType++) {
            BufferedImage source = new BufferedImage(40, 40, imageType);
            BufferedImage dest = new BufferedImage(10, 10, imageType);

            // dest is smaller than scaled result
            BufferedImage scaled = new ResampleOp(20, 20, ResampleOp.FILTER_LANCZOS).filter(source, dest);

            assertSame(dest, scaled);
        }
    }

    @Disabled("Not for general unit testing")
    @Test
    void testTime() {
        int iterations = 1000;
        for (int i = 0; i < iterations; i++) {
            assertResample(createImage(50, 50), 33, 33, ResampleOp.FILTER_LANCZOS);
        }
        long start = System.currentTimeMillis();
        for (int i = 0; i < iterations; i++) {
            assertResample(createImage(512, 512), 145, 145, ResampleOp.FILTER_LANCZOS);
        }
        long end = System.currentTimeMillis();
        System.out.printf("time: %d ms, avg %s ms%n", end - start, (end - start) / (double) iterations);
    }
}

