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

package com.twelvemonkeys.imageio.plugins.tiff;

import com.twelvemonkeys.imageio.color.ColorSpaces;
import com.twelvemonkeys.imageio.metadata.tiff.TIFF;
import com.twelvemonkeys.imageio.stream.ByteArrayImageInputStream;
import com.twelvemonkeys.imageio.util.ImageReaderAbstractTest;

import javax.imageio.IIOException;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.event.IIOReadWarningListener;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.spi.ImageReaderSpi;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.color.*;
import java.awt.image.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.MatcherAssert.assertThat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.AdditionalMatchers.and;
import static org.mockito.Mockito.*;

/**
 * TIFFImageReaderTest
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by $Author: haraldk$
 * @version $Id: TIFFImageReaderTest.java,v 1.0 08.05.12 15:25 haraldk Exp$
 */
public class TIFFImageReaderTest extends ImageReaderAbstractTest<TIFFImageReader> {

    @Override
    protected ImageReaderSpi createProvider() {
        return new TIFFImageReaderSpi();
    }

    @Override
    protected List<TestData> getTestData() {
        return Arrays.asList(
                new TestData(getClassLoaderResource("/tiff/balloons.tif"), new Dimension(640, 480)), // RGB, uncompressed
                new TestData(getClassLoaderResource("/tiff/sm_colors_pb.tif"), new Dimension(64, 64)), // RGB, PackBits compressed
                new TestData(getClassLoaderResource("/tiff/sm_colors_tile.tif"), new Dimension(64, 64)), // RGB, uncompressed, tiled
                new TestData(getClassLoaderResource("/tiff/sm_colors_pb_tile.tif"), new Dimension(64, 64)), // RGB, PackBits compressed, tiled
                new TestData(getClassLoaderResource("/tiff/galaxy.tif"), new Dimension(965, 965)), // RGB, LZW compressed
                new TestData(getClassLoaderResource("/tiff/quad-lzw.tif"), new Dimension(512, 384)), // RGB, Old spec (reversed) LZW compressed, tiled
                new TestData(getClassLoaderResource("/tiff/bali.tif"), new Dimension(725, 489)), // Palette-based, LZW compressed
                new TestData(getClassLoaderResource("/tiff/f14.tif"), new Dimension(640, 480)), // Gray, uncompressed
                new TestData(getClassLoaderResource("/tiff/house.tif"), new Dimension(512, 512)), // Gray + extra sample, uncompressed
                new TestData(getClassLoaderResource("/tiff/marbles.tif"), new Dimension(1419, 1001)), // RGB, LZW compressed w/predictor
                new TestData(getClassLoaderResource("/tiff/lzw-full-12-bit-table.tif"), new Dimension(874, 1240)), // Gray, LZW compressed, w/predictor
                new TestData(getClassLoaderResource("/tiff/chifley_logo.tif"), new Dimension(591, 177)), // CMYK, uncompressed
                new TestData(getClassLoaderResource("/tiff/ycbcr-cat.tif"), new Dimension(250, 325)), // YCbCr, LZW compressed
                new TestData(getClassLoaderResource("/tiff/quad-jpeg.tif"), new Dimension(512, 384)), // YCbCr, JPEG compressed, striped
                new TestData(getClassLoaderResource("/tiff/smallliz.tif"), new Dimension(160, 160)), // YCbCr, Old-Style JPEG compressed (full JFIF stream)
                new TestData(getClassLoaderResource("/tiff/zackthecat.tif"), new Dimension(234, 213)), // YCbCr, Old-Style JPEG compressed (tables, no JFIF stream)
                new TestData(getClassLoaderResource("/tiff/test-single-gray-compression-type-2.tiff"), new Dimension(1728, 1146)), // Gray, CCITT type 2 compressed
                new TestData(getClassLoaderResource("/tiff/cramps-tile.tif"), new Dimension(800, 607)), // Gray/WhiteIsZero, uncompressed, striped & tiled...
                new TestData(getClassLoaderResource("/tiff/lzw-long-strings-sample.tif"), new Dimension(316, 173)), // RGBA, LZW compressed w/predictor
                new TestData(getClassLoaderResource("/tiff/cmyk_jpeg_no_profile.tif"), new Dimension(150, 63)), // CMYK, JPEG compressed, no ICC profile
                new TestData(getClassLoaderResource("/tiff/cmyk_jpeg.tif"), new Dimension(100, 100)), // CMYK, JPEG compressed, with ICC profile
                new TestData(getClassLoaderResource("/tiff/grayscale-alpha.tiff"), new Dimension(248, 351)), // Gray + unassociated alpha
                new TestData(getClassLoaderResource("/tiff/signed-integral-8bit.tif"), new Dimension(439, 167)), // Gray, 8 bit *signed* integral
                new TestData(getClassLoaderResource("/tiff/floatingpoint-16bit.tif"), new Dimension(151, 151)), // RGB, 16 bit floating point
                new TestData(getClassLoaderResource("/tiff/floatingpoint-32bit.tif"), new Dimension(300, 100)), // RGB, 32 bit floating point
                new TestData(getClassLoaderResource("/tiff/floatingpoint-64bit.tif"), new Dimension(64, 46)), // Gray, 64 bit floating point
                new TestData(getClassLoaderResource("/tiff/shapes_lzw_predictor3.tif"), new Dimension(128, 72)), // RGB, 32 bit floating point, LZW w/predictor
                new TestData(getClassLoaderResource("/tiff/general-cmm-error.tif"), new Dimension(1181, 860)), // RGB, LZW compression with broken/incompatible ICC profile
                new TestData(getClassLoaderResource("/tiff/lzw-rgba-padded-icc.tif"), new Dimension(19, 11)), // RGBA, LZW compression with padded ICC profile
                new TestData(getClassLoaderResource("/tiff/lzw-rgba-4444.tif"), new Dimension(64, 64)), // RGBA, LZW compression with UINT 4/4/4/4 + gray 2/2
                new TestData(getClassLoaderResource("/tiff/lzw-buffer-overflow.tif"), new Dimension(5, 49)), // RGBA, LZW compression, will throw IOOBE if small buffer
                new TestData(getClassLoaderResource("/tiff/lzw-colormap-iiobe.tif"), new Dimension(2550, 3300)), // RGBA, LZW compression, will throw IOOBE if small buffer
                new TestData(getClassLoaderResource("/tiff/scan-mono-iccgray.tif"), new Dimension(2408, 3436)), // B/W, PackBits w/gray ICC profile
                new TestData(getClassLoaderResource("/tiff/planar-striped-lzw.tif"), new Dimension(229, 229)), // RGB 8 bit/sample, planar, LZW compression
                new TestData(getClassLoaderResource("/tiff/colormap-with-extrasamples.tif"), new Dimension(10, 10)), // Palette, 8 bit/sample, 2 samples/pixel, extra samples, LZW
                new TestData(getClassLoaderResource("/tiff/indexed-unspecified-extrasamples.tif"), new Dimension(98, 106)), // Palette, 8 bit/sample, 2 samples/pixel, extra samples
                new TestData(getClassLoaderResource("/tiff/packbits-fillorder-2.tif"), new Dimension(3508, 2481)), // B/W, PackBits, FillOrder 2
                // CCITT
                new TestData(getClassLoaderResource("/tiff/ccitt/group3_1d.tif"), new Dimension(6, 4)), // B/W, CCITT T4 1D
                new TestData(getClassLoaderResource("/tiff/ccitt/group3_1d_fill.tif"), new Dimension(6, 4)), // B/W, CCITT T4 1D
                new TestData(getClassLoaderResource("/tiff/ccitt/group3_2d.tif"), new Dimension(6, 4)), // B/W, CCITT T4 2D
                new TestData(getClassLoaderResource("/tiff/ccitt/group3_2d_fill.tif"), new Dimension(6, 4)), // B/W, CCITT T4 2D
                new TestData(getClassLoaderResource("/tiff/ccitt/group3_2d_lsb2msb.tif"), new Dimension(6, 4)), // B/W, CCITT T4 2D, LSB
                new TestData(getClassLoaderResource("/tiff/ccitt/group4.tif"), new Dimension(6, 4)), // B/W, CCITT T6 1D
                new TestData(getClassLoaderResource("/tiff/ccitt/testfax4.tif"), new Dimension(2453, 3369)), // B/W, CCITT T6, from libtiff test suite
                new TestData(getClassLoaderResource("/tiff/ccitt_tolessrows.tif"), new Dimension(6, 6)), // CCITT, metadata claiming 6 rows, stream contains only 4
                new TestData(getClassLoaderResource("/tiff/fivepages-scan-causingerrors.tif"), new Dimension(2480, 3518)), // B/W, CCITT T4
                new TestData(getClassLoaderResource("/tiff/CCITTgetNextChangingElement.tif"), new Dimension(2402,195)),
                new TestData(getClassLoaderResource("/tiff/ccitt-too-many-changes.tif"), new Dimension(24,153)),
                new TestData(getClassLoaderResource("/tiff/ccitt/G32DS.tif"), new Dimension(2464,3248)), // B/W, FillOrder Right to Left
                // CIELab
                new TestData(getClassLoaderResource("/tiff/ColorCheckerCalculator.tif"), new Dimension(798, 546)), // CIELab 8 bit/sample
                // Gray
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-02.tif"), new Dimension(73, 43)), // Gray 2 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-04.tif"), new Dimension(73, 43)), // Gray 4 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-06.tif"), new Dimension(73, 43)), // Gray 6 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-08.tif"), new Dimension(73, 43)), // Gray 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-10.tif"), new Dimension(73, 43)), // Gray 10 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-12.tif"), new Dimension(73, 43)), // Gray 12 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-14.tif"), new Dimension(73, 43)), // Gray 14 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-16.tif"), new Dimension(73, 43)), // Gray 16 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-24.tif"), new Dimension(73, 43)), // Gray 24 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-32.tif"), new Dimension(73, 43)), // Gray 32 bit/sample
                // Palette
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-02.tif"), new Dimension(73, 43)), // Palette 2 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-04.tif"), new Dimension(73, 43)), // Palette 4 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-08.tif"), new Dimension(73, 43)), // Palette 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-16.tif"), new Dimension(73, 43)), // Palette 16 bit/sample
                // RGB Interleaved (PlanarConfiguration: 1)
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-02.tif"), new Dimension(73, 43)), // RGB 2 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-04.tif"), new Dimension(73, 43)), // RGB 4 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-08.tif"), new Dimension(73, 43)), // RGB 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-10.tif"), new Dimension(73, 43)), // RGB 10 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-12.tif"), new Dimension(73, 43)), // RGB 12 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-14.tif"), new Dimension(73, 43)), // RGB 14 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-16.tif"), new Dimension(73, 43)), // RGB 16 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-24.tif"), new Dimension(73, 43)), // RGB 24 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-32.tif"), new Dimension(73, 43)), // RGB 32 bit/sample
                // RGB Planar (PlanarConfiguration: 2)
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-08.tif"), new Dimension(73, 43)), // RGB 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-10.tif"), new Dimension(73, 43)), // RGB 10 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-12.tif"), new Dimension(73, 43)), // RGB 12 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-14.tif"), new Dimension(73, 43)), // RGB 14 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-16.tif"), new Dimension(73, 43)), // RGB 16 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-24.tif"), new Dimension(73, 43)), // RGB 24 bit/sample
                // RGB Interleaved Floating point..!? We can read this one, but the samples are not normalized, so colors are way too bright...
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-32.tif"), new Dimension(73, 43)),  // RGB 32 bit FP samples (!)
                // Separated (CMYK) Interleaved (PlanarConfiguration: 1)
                new TestData(getClassLoaderResource("/tiff/depth/flower-separated-contig-08.tif"), new Dimension(73, 43)), // CMYK 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-separated-contig-16.tif"), new Dimension(73, 43)), // CMYK 16 bit/sample
                // Separated (CMYK) Planar (PlanarConfiguration: 2)
                new TestData(getClassLoaderResource("/tiff/depth/flower-separated-planar-08.tif"), new Dimension(73, 43)), // CMYK 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-separated-planar-16.tif"), new Dimension(73, 43)),  // CMYK 16 bit/sample
                // JPEG Lossless
                new TestData(getClassLoaderResource("/tiff/jpeg-lossless-8bit-gray.tif"), new Dimension(512, 512)),  // Lossless JPEG Gray, 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/jpeg-lossless-12bit-gray.tif"), new Dimension(512, 512)),  // Lossless JPEG Gray, 12 bit/sample
                new TestData(getClassLoaderResource("/tiff/jpeg-lossless-16bit-gray.tif"), new Dimension(512, 512)),  // Lossless JPEG Gray, 16 bit/sample
                new TestData(getClassLoaderResource("/tiff/jpeg-lossless-24bit-rgb.tif"), new Dimension(512, 512)),  // Lossless JPEG RGB, 8 bit/sample
                // Custom PIXTIFF ZIP (Compression: 50013)
                new TestData(getClassLoaderResource("/tiff/pixtiff/40-8bit-gray-zip.tif"), new Dimension(801, 1313)),  // ZIP Gray, 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/part.tif"), new Dimension(50, 50)), // Gray/BlackIsZero, uncompressed, striped signed int (SampleFormat 2)
                // Planar YCbCr full chroma
                new TestData(getClassLoaderResource("/tiff/lab-a-8.tiff"), new Dimension(589, 340)), // Lab + Alpha, uncompressed, striped
                new TestData(getClassLoaderResource("/tiff/lab-a-16.tiff"), new Dimension(589, 340)), // Lab + Alpha, 16 bit uncompressed, striped
                // Planar YCbCr full chroma
                new TestData(getClassLoaderResource("/tiff/planar-yuv444-jpeg-uncompressed.tif"), new Dimension(256, 64)), // YCbCr, JPEG coefficients, uncompressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv444-jpeg-lzw.tif"), new Dimension(256, 64)), // YCbCr, JPEG coefficients, LZW compressed, striped
                // Planar YCbCr subsampled
                new TestData(getClassLoaderResource("/tiff/planar-yuv422-bt601-uncompressed.tif"), new Dimension(256, 64)), // YCbCr, Rec.601 coefficients, uncompressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv422-bt601-lzw.tif"), new Dimension(256, 64)), // YCbCr, Rec.601 coefficients,LZW compressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv422-jpeg-uncompressed.tif"), new Dimension(256, 64)), // YCbCr, JPEG coefficients, uncompressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv422-jpeg-lzw.tif"), new Dimension(256, 64)), // YCbCr, JPEG coefficients,LZW compressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv420-jpeg-uncompressed.tif"), new Dimension(256, 64)), // YCbCr, JPEG coefficients, uncompressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv420-jpeg-lzw.tif"), new Dimension(256, 64)), // YCbCr, JPEG coefficients,LZW compressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv410-jpeg-uncompressed.tif"), new Dimension(256, 64)), // YCbCr, JPEG coefficients, uncompressed, striped
                new TestData(getClassLoaderResource("/tiff/planar-yuv410-jpeg-lzw.tif"), new Dimension(256, 64)) // YCbCr, JPEG coefficients,LZW compressed, striped
        );
    }

    @Override
    protected List<TestData> getTestDataForAffineTransformOpCompatibility() {
        return Arrays.asList(
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-02.tif"), new Dimension(73, 43)), // Gray 2 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-04.tif"), new Dimension(73, 43)), // Gray 4 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-06.tif"), new Dimension(73, 43)), // Gray 6 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-08.tif"), new Dimension(73, 43)), // Gray 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-10.tif"), new Dimension(73, 43)), // Gray 10 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-12.tif"), new Dimension(73, 43)), // Gray 12 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-14.tif"), new Dimension(73, 43)), // Gray 14 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-16.tif"), new Dimension(73, 43)), // Gray 16 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-24.tif"), new Dimension(73, 43)), // Gray 24 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-minisblack-32.tif"), new Dimension(73, 43)), // Gray 32 bit/sample
                // Palette
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-02.tif"), new Dimension(73, 43)), // Palette 2 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-04.tif"), new Dimension(73, 43)), // Palette 4 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-08.tif"), new Dimension(73, 43)), // Palette 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-palette-16.tif"), new Dimension(73, 43)), // Palette 16 bit/sample
                // RGB Interleaved (PlanarConfiguration: 1)
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-02.tif"), new Dimension(73, 43)), // RGB 2 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-04.tif"), new Dimension(73, 43)), // RGB 4 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-08.tif"), new Dimension(73, 43)), // RGB 8 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-10.tif"), new Dimension(73, 43)), // RGB 10 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-12.tif"), new Dimension(73, 43)), // RGB 12 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-14.tif"), new Dimension(73, 43)), // RGB 14 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-16.tif"), new Dimension(73, 43)), // RGB 16 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-24.tif"), new Dimension(73, 43)), // RGB 24 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-32.tif"), new Dimension(73, 43)), // RGB 32 bit/sample
                // RGB Planar (PlanarConfiguration: 2)
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-08.tif"), new Dimension(73, 43)) // RGB 8 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-10.tif"), new Dimension(73, 43)), // RGB 10 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-12.tif"), new Dimension(73, 43)), // RGB 12 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-14.tif"), new Dimension(73, 43)), // RGB 14 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-16.tif"), new Dimension(73, 43)), // RGB 16 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-24.tif"), new Dimension(73, 43)), // RGB 24 bit/sample
//                 // RGB Interleaved Floating point..!? We can read this one, but the samples are not normalized, so colors are way too bright...
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-32.tif"), new Dimension(73, 43)),  // RGB 32 bit FP samples (!)
//                 // Separated (CMYK) Interleaved (PlanarConfiguration: 1)
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-separated-contig-08.tif"), new Dimension(73, 43)), // CMYK 8 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-separated-contig-16.tif"), new Dimension(73, 43)), // CMYK 16 bit/sample
//                 // Separated (CMYK) Planar (PlanarConfiguration: 2)
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-separated-planar-08.tif"), new Dimension(73, 43)), // CMYK 8 bit/sample
//                 new TestData(getClassLoaderResource("/tiff/depth/flower-separated-planar-16.tif"), new Dimension(73, 43))  // CMYK 16 bit/sample
         );
    }

    private List<TestData> getUnsupportedTestData() {
        return Arrays.asList(
                // RGB Planar (PlanarConfiguration: 2)
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-02.tif"), new Dimension(73, 43)), // RGB 2 bit/sample
                new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-04.tif"), new Dimension(73, 43)) // RGB 4 bit/sample
        );
    }

    @Override
    protected List<String> getFormatNames() {
        return Arrays.asList("tiff", "TIFF");
    }

    @Override
    protected List<String> getSuffixes() {
        return Arrays.asList("tif", "tiff");
    }

    @Override
    protected List<String> getMIMETypes() {
        return Collections.singletonList("image/tiff");
    }


    @Test
    public void testReadWithSourceRegionParamEqualImageTiled() throws IOException {
        assertReadWithSourceRegionParamEqualImage(
                new Rectangle(23, 23, 15, 15),
                new TestData(getClassLoaderResource("/tiff/sm_colors_pb_tile.tif"), new Dimension(64, 64)),
                0
        );
    }

    // TODO: Should test USHORT & INT datatypes

    @Test
    public void testReadWithSourceRegionParamEqualImageJPEG() throws IOException {
        // The tiles are 512 x 16, make sure we read across tiles
        assertReadWithSourceRegionParamEqualImage(
                new Rectangle(71, 71, 17, 21),
                new TestData(getClassLoaderResource("/tiff/quad-jpeg.tif"), new Dimension(512, 384)),
                0
        );
    }

    // TODO: Test YCbCr colors

    @Test
    public void testReadOldStyleJPEGGrayscale() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/grayscale-old-style-jpeg.tiff"), new Dimension(600, 600));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertNotNull(image);
            assertEquals(testData.getDimension(0), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), contains("Old-style JPEG"));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), and(contains("JPEGInterchangeFormat"), contains("Offsets")));
        }
    }

    @Test
    public void testReadOldStyleJPEGIncorrectJPEGInterchangeFormatLength() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/old-style-jpeg-bogus-jpeginterchangeformatlength.tif"), new Dimension(1632, 2328));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertNotNull(image);
            assertEquals(testData.getDimension(0), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), contains("Old-style JPEG"));
        }
    }

    @Test
    public void testReadOldStyleJPEGInconsistentMetadata() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/old-style-jpeg-inconsistent-metadata.tif"), new Dimension(2483, 3515));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertNotNull(image);
            assertEquals(testData.getDimension(0), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), and(contains("Old-style JPEG"), contains("tables")));
        }
    }

    @Test
    public void testReadOldStyleWangMultiStrip() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/old-style-jpeg-multiple-strips.tif"), new Dimension(1571, 2339));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertNotNull(image);
            assertEquals(testData.getDimension(0), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), and(contains("Old-style JPEG"), contains("tables")));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), and(contains("Incorrect StripOffsets/TileOffsets"), contains("SOS marker")));
        }
    }

    @Test
    public void testReadOldStyleWangMultiStrip2() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/662260-color.tif"), new Dimension(1600, 1200));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(1);

            assertNotNull(image);
            assertEquals(testData.getDimension(0), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), and(contains("Old-style JPEG"), contains("tables")));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), and(contains("Incorrect StripOffsets/TileOffsets"), contains("SOS marker")));
        }
    }

    @Test
    public void testReadIncompatibleICCProfileIgnoredWithWarning() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/rgb-with-embedded-cmyk-icc.tif"), new Dimension(1500, 1500));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertNotNull(image);
            assertEquals(testData.getDimension(0), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), contains("ICC"));
        }
    }

    @Test
    public void testReadYCbCrJPEGAssumedRGB() throws IOException {
        // Problematic test data, which is YCbCr encoded (as correctly specified by the PhotometricInterpretation tag,
        // but the JPEGImageReader will detect the data as RGB due to non-subsampled data and SOF ids).
        TestData testData = new TestData(getClassLoaderResource("/tiff/xerox-jpeg-ycbcr-weird-coefficients.tif"), new Dimension(2482, 3520));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(new Rectangle(8, 8));
            BufferedImage image = reader.read(0, param);

            assertNotNull(image);
            assertEquals(new Dimension(8, 8), new Dimension(image.getWidth(), image.getHeight()));

            // The pixel at x, y should be white(-ish), not red!
            // NOTE: The image contains some weird custom YCbCr coefficients, which are roughly
            // 0.299, 0.587, 0.144, instead of the standard 0.299, 0.587, 0.114 (the last/blue coefficient differs).
            // This will make the background bright purple, rather than pure white as it would have been
            // with standard coefficients. Could be a typo/bug in the encoder or intentional.
            // Some/most software ignores the custom coefficients, and decodes the image as white background...
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int argb = image.getRGB(x, y);
                    assertEquals(0xff, (argb >>> 24) & 0xff, "Alpha");
                    assertEquals(0xff, (argb >> 16) & 0xff, "Red");
                    assertEquals(0xff, (argb >> 8) & 0xff, 13, "Green"); // Depending on coeffs
                    assertEquals(0xff, argb & 0xff, "Blue");
                }
            }
        }
    }

    @Test
    public void testReadRGBJPEGAssumedYCbCr() throws IOException {
        // Problematic test data, which is RGB encoded (as correctly specified by the PhotometricInterpretation tag,
        // but the JPEGImageReader will detect the data as YCbCr).
        // There is also bogus YCbCrSubSampling fields in the TIFF structure.
        TestData testData = new TestData(getClassLoaderResource("/tiff/twain-rgb-jpeg-with-bogus-ycbcr-subsampling.tif"), new Dimension(850, 1100));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(new Rectangle(8, 8));
            BufferedImage image = reader.read(0, param);

            assertNotNull(image);
            assertEquals(new Dimension(8, 8), new Dimension(image.getWidth(), image.getHeight()));

            // The pixel at x, y should be white, not pink!
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int argb = image.getRGB(x, y);
                    assertEquals(0xff, (argb >>> 24) & 0xff, "Alpha");
                    assertEquals(0xff, (argb >> 16) & 0xff, "Red");
                    assertEquals(0xff, (argb >> 8) & 0xff, "Green");
                    assertEquals(0xff, argb & 0xff, "Blue");
                }
            }
        }
    }

    @Test
    public void testReadJPEGRasterCaseWithSrcRegion() throws IOException {
        // Problematic test data, which is YCbCr encoded (as correctly specified by the PhotometricInterpretation tag,
        // but the JPEGImageReader will detect the data as RGB due to non-subsampled data and SOF ids).
        TestData testData = new TestData(getClassLoaderResource("/tiff/xerox-jpeg-ycbcr-weird-coefficients.tif"), new Dimension(2482, 3520));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(new Rectangle(8, 8));
            BufferedImage image = reader.read(0, param);

            assertNotNull(image);
            assertEquals(new Dimension(8, 8), new Dimension(image.getWidth(), image.getHeight()));
        }
    }

    @Test
    public void testColorMap8Bit() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/scan-lzw-8bit-colormap.tiff"), new Dimension(2550, 3300));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(new Rectangle(8, 8));
            BufferedImage image = reader.read(0, param);

            assertNotNull(image);
            assertEquals(new Dimension(8, 8), new Dimension(image.getWidth(), image.getHeight()));
            assertEquals(0xffffffff, image.getRGB(0, 0)); // The pixel at 0, 0 should be white, not black
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), contains("ColorMap"));
        }
    }

    @Test
    public void testBadICCProfile() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/general-cmm-error.tif"), new Dimension(1181, 864));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(new Rectangle(8, 8));
            BufferedImage image = reader.read(0, param);

            assertNotNull(image);
            assertEquals(new Dimension(8, 8), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), contains("ICC profile"));
        }
    }

    @Test
    public void testPlanarEqualInterleavedRGB() throws IOException {
        TestData expectedData = new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-08.tif"), new Dimension(73, 43));
        TestData testData = new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-08.tif"), new Dimension(73, 43));

        try (ImageInputStream expectedStream = expectedData.getInputStream(); ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();

            reader.setInput(expectedStream);
            BufferedImage expected = reader.read(0, null);

            reader.setInput(stream);
            BufferedImage actual = reader.read(0, null);

            assertImageDataEquals("", expected, actual);
        }
    }

    @Test
    public void testPlanarEqualInterleavedRGB16() throws IOException {
        TestData expectedData = new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-contig-16.tif"), new Dimension(73, 43));
        TestData testData = new TestData(getClassLoaderResource("/tiff/depth/flower-rgb-planar-16.tif"), new Dimension(73, 43));

        try (ImageInputStream expectedStream = expectedData.getInputStream(); ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();

            reader.setInput(expectedStream);
            BufferedImage expected = reader.read(0, null);

            reader.setInput(stream);
            BufferedImage actual = reader.read(0, null);

            assertImageDataEquals("", expected, actual);
        }
    }

    @Test
    public void testPlanarEqualInterleavedSeparated() throws IOException {
        TestData expectedData = new TestData(getClassLoaderResource("/tiff/depth/flower-separated-contig-08.tif"), new Dimension(73, 43));
        TestData testData = new TestData(getClassLoaderResource("/tiff/depth/flower-separated-planar-08.tif"), new Dimension(73, 43));

        try (ImageInputStream expectedStream = expectedData.getInputStream(); ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();

            reader.setInput(expectedStream);
            BufferedImage expected = reader.read(0, null);

            reader.setInput(stream);
            BufferedImage actual = reader.read(0, null);

            assertImageDataEquals("", expected, actual);
        }
    }

    @Test
    public void testPlanarEqualInterleavedSeparated16() throws IOException {
        TestData expectedData = new TestData(getClassLoaderResource("/tiff/depth/flower-separated-contig-16.tif"), new Dimension(73, 43));
        TestData testData = new TestData(getClassLoaderResource("/tiff/depth/flower-separated-planar-16.tif"), new Dimension(73, 43));

        try (ImageInputStream expectedStream = expectedData.getInputStream(); ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();

            reader.setInput(expectedStream);
            BufferedImage expected = reader.read(0, null);

            reader.setInput(stream);
            BufferedImage actual = reader.read(0, null);

            assertImageDataEquals("", expected, actual);
        }
    }

    @Test
    public void testPhotometricInterpretationFallback() throws IOException {
        String[] files = {
                "/tiff/guessPhotometric/group4.tif",
                "/tiff/guessPhotometric/flower-rgb-contig-08.tif",
                "/tiff/guessPhotometric/flower-separated-planar-08.tif"
        };

        final int[] results = {
                TIFFBaseline.PHOTOMETRIC_WHITE_IS_ZERO,
                TIFFBaseline.PHOTOMETRIC_RGB,
                TIFFExtension.PHOTOMETRIC_SEPARATED
        };

        for (int i = 0; i < files.length; i++) {
            final AtomicBoolean foundWarning = new AtomicBoolean(false);
            final int expectedResult = results[i];

            try (ImageInputStream iis = ImageIO.createImageInputStream(getClassLoaderResource(files[i]))) {
                TIFFImageReader reader = createReader();

                reader.setInput(iis);
                reader.addIIOReadWarningListener(new IIOReadWarningListener() {
                    @Override
                    public void warningOccurred(ImageReader source, String warning) {
                        if (warning.equals("Missing PhotometricInterpretation, determining fallback: " + expectedResult)) {
                            foundWarning.set(true);
                        }
                    }
                });
                reader.read(0);
            }
            assertTrue(foundWarning.get(), "no correct guess for PhotometricInterpretation: " + results[i]);
        }
    }

    @Test
    public void testReadBogusByteCounts() throws IOException {
        ImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/CCITT-G4-300dpi-StripByteCounts0.tif"))) {
            reader.setInput(stream);

            ImageReadParam param = reader.getDefaultReadParam();

            BufferedImage image = null;
            try {
                // Get the crop mark on the page
                param.setSourceRegion(new Rectangle(95, 105, 100, 100));
                image = reader.read(0, param);
            }
            catch (IOException e) {
                failBecause("Image could not be read", e);
            }

            assertNotNull(image);
            assertEquals(100, image.getWidth());
            assertEquals(100, image.getHeight());

            // We have cropped a crop mark, should be black on white
            for (int y = 0; y < 26; y++) {
                for (int x = 0; x < 67; x++) {
                    assertRGBEquals("Expected black " + x + "," +  y, 0xff000000, image.getRGB(x, y), 0);
                }
                // Skip one column due to fuzzy edges
                for (int x = 68; x < 100; x++) {
                    assertRGBEquals("Expected white " + x + "," +  y, 0xffffffff, image.getRGB(x, y), 0);
                }
            }
            // Skip one row due to fuzzy edges
            for (int y = 27; y < 71; y++) {
                for (int x = 0; x < 23; x++) {
                    assertRGBEquals("Expected black " + x + "," +  y, 0xff000000, image.getRGB(x, y), 0);
                }
                // Skip one column due to fuzzy edges
                for (int x = 24; x < 100; x++) {
                    assertRGBEquals("Expected white " + x + "," +  y, 0xffffffff, image.getRGB(x, y), 0);
                }
            }
            for (int y = 71; y < 100; y++) {
                for (int x = 0; x < 100; x++) {
                    assertRGBEquals("Expected white " + x + "," +  y, 0xffffffff, image.getRGB(x, y), 0);
                }
            }
        }
    }

    @Test
    public void testReadTooFewStripOffsets() throws IOException {
        TIFFImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(createTwoStripTIFF(1, 1))) {
            reader.setInput(stream);

            assertThrows(IIOException.class, () -> reader.read(0));
        }
    }

    @Test
    public void testReadTooFewStripByteCounts() throws IOException {
        TIFFImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(createTwoStripTIFF(2, 1))) {
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertEquals(new Dimension(4, 2), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener).warningOccurred(eq(reader), contains("StripByteCounts"));
        }
    }

    @Test
    public void testReadZeroRowsPerStrip() throws IOException {
        TIFFImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(createSingleStripTIFF(0))) {
            reader.setInput(stream);

            assertThrows(IIOException.class, () -> reader.read(0));
        }
    }

    @Test
    public void testReadIllegalTileSize() throws IOException {
        TIFFImageReader reader = createReader();

        int[][] tileSizes = {{0, 2}, {4, 0}, {0x80000000, 2}, {4, 0x80000000}};
        for (int[] tileSize : tileSizes) {
            try (ImageInputStream stream = new ByteArrayImageInputStream(createSingleTileTIFF(tileSize[0], tileSize[1]))) {
                reader.setInput(stream);

                assertThrows(IIOException.class, () -> reader.read(0), String.format("%08x x %08x", tileSize[0], tileSize[1]));
            }
        }
    }

    @Test
    public void testReadUnexpectedTagValueType() throws IOException {
        TIFFImageReader reader = createReader();

        int[] tags = {
                TIFF.TAG_IMAGE_WIDTH, TIFF.TAG_IMAGE_HEIGHT, TIFF.TAG_BITS_PER_SAMPLE, TIFF.TAG_COMPRESSION,
                TIFF.TAG_PHOTOMETRIC_INTERPRETATION, TIFF.TAG_STRIP_OFFSETS, TIFF.TAG_SAMPLES_PER_PIXEL,
                TIFF.TAG_ROWS_PER_STRIP, TIFF.TAG_STRIP_BYTE_COUNTS
        };

        for (int tag : tags) {
            try (ImageInputStream stream = new ByteArrayImageInputStream(asAsciiEntry(createSingleStripTIFF(2), tag))) {
                reader.setInput(stream);

                assertThrows(IIOException.class, () -> reader.read(0), "Tag " + tag);
            }
        }
    }

    @Test
    public void testReadAlternativeTagValueType() throws IOException {
        // The spec allows both SHORT and LONG for several of these tags, so don't require one or the other
        TIFFImageReader reader = createReader();

        int[] shortTags = {
                TIFF.TAG_IMAGE_WIDTH, TIFF.TAG_IMAGE_HEIGHT, TIFF.TAG_BITS_PER_SAMPLE, TIFF.TAG_COMPRESSION,
                TIFF.TAG_PHOTOMETRIC_INTERPRETATION, TIFF.TAG_SAMPLES_PER_PIXEL, TIFF.TAG_ROWS_PER_STRIP
        };

        for (int tag : shortTags) {
            assertReadsAsGray4x2(reader, retypeEntry(createSingleStripTIFF(2), tag, TIFF.TYPE_LONG), tag);
        }

        for (int tag : new int[] {TIFF.TAG_STRIP_OFFSETS, TIFF.TAG_STRIP_BYTE_COUNTS}) {
            assertReadsAsGray4x2(reader, retypeEntry(createSingleStripTIFF(2), tag, TIFF.TYPE_SHORT), tag);
        }
    }

    private static void assertReadsAsGray4x2(final TIFFImageReader reader, final byte[] tiff, final int tag) throws IOException {
        try (ImageInputStream stream = new ByteArrayImageInputStream(tiff)) {
            reader.setInput(stream);

            BufferedImage image = reader.read(0);

            assertEquals(4, image.getWidth(), "Tag " + tag);
            assertEquals(2, image.getHeight(), "Tag " + tag);
        }
    }

    @Test
    public void testReadTagValueBeyondEOF() throws IOException {
        // The metadata reader stores an EOFException as the value of entries it could not read
        TIFFImageReader reader = createReader();

        byte[] tiff = createSingleStripTIFF(2);
        ByteBuffer buffer = ByteBuffer.wrap(tiff).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort(12, TIFF.TYPE_LONG).putInt(14, 2).putInt(18, 0x7fff); // ImageWidth, value out of bounds

        try (ImageInputStream stream = new ByteArrayImageInputStream(tiff)) {
            reader.setInput(stream);

            assertThrows(IIOException.class, () -> reader.read(0));
        }
    }

    @Test
    public void testReadUnexpectedColorMapType() throws IOException {
        TIFFImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(createSingleStripTIFFWithAsciiTag(TIFFBaseline.PHOTOMETRIC_PALETTE, TIFFBaseline.COMPRESSION_NONE, TIFF.TAG_COLOR_MAP))) {
            reader.setInput(stream);

            assertThrows(IIOException.class, () -> reader.read(0));
        }
    }

    @Test
    public void testReadUnexpectedJPEGTablesType() throws IOException {
        TIFFImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(createSingleStripTIFFWithAsciiTag(TIFFBaseline.PHOTOMETRIC_BLACK_IS_ZERO, TIFFExtension.COMPRESSION_JPEG, TIFF.TAG_JPEG_TABLES))) {
            reader.setInput(stream);

            assertThrows(IIOException.class, () -> reader.read(0));
        }
    }

    @Test
    public void testReadUnexpectedICCProfileType() throws IOException {
        TIFFImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(createSingleStripTIFFWithAsciiTag(TIFFBaseline.PHOTOMETRIC_BLACK_IS_ZERO, TIFFBaseline.COMPRESSION_NONE, TIFF.TAG_ICC_PROFILE))) {
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertEquals(new Dimension(4, 2), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), contains("ICC profile"));
        }
    }

    // 4x2 8 bit, single strip, with an extra ASCII typed tag appended to the IFD
    private static byte[] createSingleStripTIFFWithAsciiTag(int photometric, int compression, int tag) {
        ByteBuffer buffer = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put((byte) 'I').put((byte) 'I').putShort((short) 42).putInt(8);
        buffer.putShort((short) 10);
        putEntry(buffer, TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1, 4);
        putEntry(buffer, TIFF.TAG_IMAGE_HEIGHT, TIFF.TYPE_SHORT, 1, 2);
        putEntry(buffer, TIFF.TAG_BITS_PER_SAMPLE, TIFF.TYPE_SHORT, 1, 8);
        putEntry(buffer, TIFF.TAG_COMPRESSION, TIFF.TYPE_SHORT, 1, compression);
        putEntry(buffer, TIFF.TAG_PHOTOMETRIC_INTERPRETATION, TIFF.TYPE_SHORT, 1, photometric);
        putEntry(buffer, TIFF.TAG_STRIP_OFFSETS, TIFF.TYPE_LONG, 1, 128);
        putEntry(buffer, TIFF.TAG_SAMPLES_PER_PIXEL, TIFF.TYPE_SHORT, 1, 1);
        putEntry(buffer, TIFF.TAG_ROWS_PER_STRIP, TIFF.TYPE_SHORT, 1, 2);
        putEntry(buffer, TIFF.TAG_STRIP_BYTE_COUNTS, TIFF.TYPE_LONG, 1, 8);
        putEntry(buffer, tag, TIFF.TYPE_ASCII, 4, 0x00636261); // "abc"
        buffer.putInt(0);

        return buffer.array();
    }

    // Rewrites the entry for the given tag as ASCII, leaving the rest of the IFD intact
    private static byte[] asAsciiEntry(byte[] tiff, int tag) {
        int offset = entryOffset(tiff, tag);
        ByteBuffer buffer = ByteBuffer.wrap(tiff).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort(offset + 2, TIFF.TYPE_ASCII).putInt(offset + 4, 4).putInt(offset + 8, 0x00636261); // "abc"

        return tiff;
    }

    // Rewrites the type of the entry for the given tag, leaving count and value intact.
    // NOTE: Only valid for little endian values that fit in the smaller of the two types.
    private static byte[] retypeEntry(byte[] tiff, int tag, short type) {
        ByteBuffer.wrap(tiff).order(ByteOrder.LITTLE_ENDIAN).putShort(entryOffset(tiff, tag) + 2, type);

        return tiff;
    }

    private static int entryOffset(byte[] tiff, int tag) {
        ByteBuffer buffer = ByteBuffer.wrap(tiff).order(ByteOrder.LITTLE_ENDIAN);

        for (int i = 0, entryCount = buffer.getShort(8) & 0xffff; i < entryCount; i++) {
            int offset = 10 + i * 12;

            if ((buffer.getShort(offset) & 0xffff) == tag) {
                return offset;
            }
        }

        throw new IllegalArgumentException("No such tag: " + tag);
    }

    // 4x2 8 bit gray, single strip
    private static byte[] createSingleStripTIFF(int rowsPerStrip) {
        ByteBuffer buffer = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put((byte) 'I').put((byte) 'I').putShort((short) 42).putInt(8);
        buffer.putShort((short) 9);
        putEntry(buffer, TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1, 4);
        putEntry(buffer, TIFF.TAG_IMAGE_HEIGHT, TIFF.TYPE_SHORT, 1, 2);
        putEntry(buffer, TIFF.TAG_BITS_PER_SAMPLE, TIFF.TYPE_SHORT, 1, 8);
        putEntry(buffer, TIFF.TAG_COMPRESSION, TIFF.TYPE_SHORT, 1, TIFFBaseline.COMPRESSION_NONE);
        putEntry(buffer, TIFF.TAG_PHOTOMETRIC_INTERPRETATION, TIFF.TYPE_SHORT, 1, TIFFBaseline.PHOTOMETRIC_BLACK_IS_ZERO);
        putEntry(buffer, TIFF.TAG_STRIP_OFFSETS, TIFF.TYPE_LONG, 1, 128);
        putEntry(buffer, TIFF.TAG_SAMPLES_PER_PIXEL, TIFF.TYPE_SHORT, 1, 1);
        putEntry(buffer, TIFF.TAG_ROWS_PER_STRIP, TIFF.TYPE_SHORT, 1, rowsPerStrip);
        putEntry(buffer, TIFF.TAG_STRIP_BYTE_COUNTS, TIFF.TYPE_LONG, 1, 8);
        buffer.putInt(0);

        return buffer.array();
    }

    // 4x2 8 bit gray, single tile
    private static byte[] createSingleTileTIFF(int tileWidth, int tileHeight) {
        ByteBuffer buffer = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put((byte) 'I').put((byte) 'I').putShort((short) 42).putInt(8);
        buffer.putShort((short) 10);
        putEntry(buffer, TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1, 4);
        putEntry(buffer, TIFF.TAG_IMAGE_HEIGHT, TIFF.TYPE_SHORT, 1, 2);
        putEntry(buffer, TIFF.TAG_BITS_PER_SAMPLE, TIFF.TYPE_SHORT, 1, 8);
        putEntry(buffer, TIFF.TAG_COMPRESSION, TIFF.TYPE_SHORT, 1, TIFFBaseline.COMPRESSION_NONE);
        putEntry(buffer, TIFF.TAG_PHOTOMETRIC_INTERPRETATION, TIFF.TYPE_SHORT, 1, TIFFBaseline.PHOTOMETRIC_BLACK_IS_ZERO);
        putEntry(buffer, TIFF.TAG_SAMPLES_PER_PIXEL, TIFF.TYPE_SHORT, 1, 1);
        putEntry(buffer, TIFF.TAG_TILE_WIDTH, TIFF.TYPE_LONG, 1, tileWidth);
        putEntry(buffer, TIFF.TAG_TILE_HEIGTH, TIFF.TYPE_LONG, 1, tileHeight);
        putEntry(buffer, TIFF.TAG_TILE_OFFSETS, TIFF.TYPE_LONG, 1, 160);
        putEntry(buffer, TIFF.TAG_TILE_BYTE_COUNTS, TIFF.TYPE_LONG, 1, 8);
        buffer.putInt(0);

        return buffer.array();
    }

    // 4x2 8 bit gray, RowsPerStrip 1 (two strips)
    private static byte[] createTwoStripTIFF(int offsetCount, int byteCountCount) {
        ByteBuffer buffer = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put((byte) 'I').put((byte) 'I').putShort((short) 42).putInt(8);
        buffer.putShort((short) 9);
        putEntry(buffer, TIFF.TAG_IMAGE_WIDTH, TIFF.TYPE_SHORT, 1, 4);
        putEntry(buffer, TIFF.TAG_IMAGE_HEIGHT, TIFF.TYPE_SHORT, 1, 2);
        putEntry(buffer, TIFF.TAG_BITS_PER_SAMPLE, TIFF.TYPE_SHORT, 1, 8);
        putEntry(buffer, TIFF.TAG_COMPRESSION, TIFF.TYPE_SHORT, 1, TIFFBaseline.COMPRESSION_NONE);
        putEntry(buffer, TIFF.TAG_PHOTOMETRIC_INTERPRETATION, TIFF.TYPE_SHORT, 1, TIFFBaseline.PHOTOMETRIC_BLACK_IS_ZERO);
        putEntry(buffer, TIFF.TAG_STRIP_OFFSETS, TIFF.TYPE_LONG, offsetCount, offsetCount == 1 ? 128 : 200);
        putEntry(buffer, TIFF.TAG_SAMPLES_PER_PIXEL, TIFF.TYPE_SHORT, 1, 1);
        putEntry(buffer, TIFF.TAG_ROWS_PER_STRIP, TIFF.TYPE_SHORT, 1, 1);
        putEntry(buffer, TIFF.TAG_STRIP_BYTE_COUNTS, TIFF.TYPE_LONG, byteCountCount, byteCountCount == 1 ? 4 : 208);
        buffer.putInt(0);

        buffer.position(200);
        buffer.putInt(128).putInt(132); // StripOffsets
        buffer.putInt(4).putInt(4); // StripByteCounts

        return buffer.array();
    }

    private static void putEntry(ByteBuffer buffer, int tag, short type, int count, int value) {
        buffer.putShort((short) tag).putShort(type).putInt(count);

        if (type == TIFF.TYPE_SHORT) {
            buffer.putShort((short) value).putShort((short) 0);
        }
        else {
            buffer.putInt(value);
        }
    }

    @Test
    public void testReadIncorrectCompressionRLEAsG3() throws IOException {
        TestData testData = new TestData(getClassLoaderResource("/tiff/incorrect-compression-rle-as-g3.tif"), new Dimension(1700, 32));

        try (ImageInputStream stream = testData.getInputStream()) {
            TIFFImageReader reader = createReader();
            reader.setInput(stream);

            IIOReadWarningListener warningListener = mock(IIOReadWarningListener.class);
            reader.addIIOReadWarningListener(warningListener);

            BufferedImage image = reader.read(0);

            assertNotNull(image);
            assertEquals(testData.getDimension(0), new Dimension(image.getWidth(), image.getHeight()));
            verify(warningListener, atLeastOnce()).warningOccurred(eq(reader), and(contains("compression type"), contains("does not match")));
        }
    }

    @Test
    public void testReadMultipleExtraSamples() throws IOException {
        ImageReader reader = createReader();
        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/pack.tif"))) {
            reader.setInput(stream);

            ImageReadParam param = reader.getDefaultReadParam();

            BufferedImage image = null;
            try {
                param.setSourceRegion(new Rectangle(192, 64));
                image = reader.read(0, param);
            }
            catch (IOException e) {
                failBecause("Image could not be read", e);
            }

            assertNotNull(image);
            assertEquals(192, image.getWidth());
            assertEquals(64, image.getHeight());

            assertEquals(0x00, image.getRGB(0, 0)); // Should be all transparent
            assertEquals(0xff, (image.getRGB(150, 50) & 0xff000000) >>> 24, 2); // For some reason, it's not all transparent
        }
    }

    @Test
    public void testAlphaRasterForMultipleExtraSamples() throws IOException {
        ImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/extra-channels.tif"))) {
            reader.setInput(stream);

            BufferedImage image = reader.read(0);
            assertNotNull(image);

            assertEquals(0x00, image.getRGB(0, 0));
            assertEquals(0xf5, (image.getRGB(50, 50) & 0xff000000) >>> 24);

            int[] alpha = new int[1];
            WritableRaster alphaRaster = image.getAlphaRaster();
            assertEquals(0x00, alphaRaster.getPixel(0, 0, alpha)[0]);
            assertEquals(0xf5,  alphaRaster.getPixel(50, 50, alpha)[0]);
        }
    }
	
    @Test
    public void testMinIsWhiteWithProfile() throws IOException {
        ImageReader reader = createReader();
        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/ccitt/min-is-white-with-profile.tif"))) {
            reader.setInput(stream);

            BufferedImage image = reader.read(0);
            assertNotNull(image);

            assertEquals(0xFFFFFFFF, image.getRGB(0, 0));
            assertEquals(0xFFFFFFFF, image.getRGB(50, 50));
        }
    }

    @Test
    public void testReadCMYKExtraSamples() throws IOException {
        ImageReader reader = createReader();
        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/cmyk-with-non-alpha-extra-channel.tiff"))) {
            reader.setInput(stream);

            ImageReadParam param = reader.getDefaultReadParam();

            BufferedImage image = null;
            try {
                image = reader.read(0, param);
            }
            catch (IOException e) {
                failBecause("Image could not be read", e);
            }

            assertNotNull(image);
            assertEquals(160, image.getWidth());
            assertEquals(227, image.getHeight());

            // This TIFF does not contain an ICC profile, making the RGB result depend on the platforms "Generic CMYK" profile
            ColorSpace genericCMYK = ColorSpaces.getColorSpace(ColorSpaces.CS_GENERIC_CMYK);
            ComponentColorModel cmyk = new ComponentColorModel(genericCMYK, false, false, Transparency.OPAQUE, DataBuffer.TYPE_BYTE);
            // Input (0,0): -41, 104, 37, 1 (C, M, Y, K)
            int expected = cmyk.getRGB(new byte[]{-41, 104, 37, 1});

            assertRGBEquals("Wrong RGB (0,0)", expected, image.getRGB(0, 0), 4);
            assertRGBEquals("Wrong RGB (159,226)", expected, image.getRGB(159, 226), 4);
        }
    }

    @Test
    public void testReadWithSubsampleParamPixelsBinary() throws IOException {
        ImageReader reader = createReader();
        TestData data = new TestData(getClassLoaderResource("/tiff/ccitt/group3_2d.tif"), new Dimension(6, 4));
        reader.setInput(data.getInputStream());

        ImageReadParam param = reader.getDefaultReadParam();

        BufferedImage image = null;
        BufferedImage subsampled = null;
        try {
            image = reader.read(0, param);

            param.setSourceSubsampling(2, 2, 0, 0);
            subsampled = reader.read(0, param);
        }
        catch (IOException e) {
            failBecause("Image could not be read", e);
        }

        assertSubsampledImageDataEquals("Subsampled image data does not match expected", image, subsampled, param);
    }

    @Test
    public void testReadWithSubsampleParamPixelsJPEG() throws IOException {
        // Tiled "new style" JPEG
        ImageReader reader = createReader();
        TestData data = new TestData(getClassLoaderResource("/tiff/quad-jpeg.tif"), new Dimension(512, 384));
        reader.setInput(data.getInputStream());

        ImageReadParam param = reader.getDefaultReadParam();

        BufferedImage image = null;
        BufferedImage subsampled = null;
        try {
            image = reader.read(0, param);

            param.setSourceSubsampling(2, 2, 0, 0);
            subsampled = reader.read(0, param);
        }
        catch (IOException e) {
            failBecause("Image could not be read", e);
        }

        assertSubsampledImageDataEquals("Subsampled image data does not match expected", image, subsampled, param);
    }

    @Test
    public void testReadWithSubsampleParamPixelsOldJPEG() throws IOException {
        ImageReader reader = createReader();
        TestData data = new TestData(getClassLoaderResource("/tiff/smallliz.tif"), new Dimension(160, 160));
        reader.setInput(data.getInputStream());

        ImageReadParam param = reader.getDefaultReadParam();

        BufferedImage image = null;
        BufferedImage subsampled = null;
        try {
            image = reader.read(0, param);

            param.setSourceSubsampling(2, 2, 0, 0);
            subsampled = reader.read(0, param);
        }
        catch (IOException e) {
            failBecause("Image could not be read", e);
        }

        assertSubsampledImageDataEquals("Subsampled image data does not match expected", image, subsampled, param);
    }

    @Test
    public void testReadWithSubsampleParamPixelsTiled() throws IOException {
        ImageReader reader = createReader();
        TestData data = new TestData(getClassLoaderResource("/tiff/cramps-tile.tif"), new Dimension(800, 607));
        reader.setInput(data.getInputStream());

        ImageReadParam param = reader.getDefaultReadParam();

        BufferedImage image = null;
        BufferedImage subsampled = null;
        try {
            image = reader.read(0, param);

            param.setSourceSubsampling(2, 2, 0, 0);
            subsampled = reader.read(0, param);
        }
        catch (IOException e) {
            failBecause("Image could not be read", e);
        }

        assertSubsampledImageDataEquals("Subsampled image data does not match expected", image, subsampled, param);
    }

    @Test
    public void testReadLittleEndian4444ARGB() throws IOException {
        ImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/little-endian-rgba-4444.tiff"))) {
            reader.setInput(stream);

            BufferedImage image = null;
            try {
                image = reader.read(0);
            }
            catch (IOException e) {
                failBecause("Image could not be read", e);
            }

            assertNotNull(image);
            assertEquals(589, image.getWidth());
            assertEquals(340, image.getHeight());

            assertRGBEquals("Red", 0xffff1111, image.getRGB(124, 42), 4);
            assertRGBEquals("Green", 0xff66ee11, image.getRGB(476, 100), 4);
            assertRGBEquals("Yellow", 0xffffff00, image.getRGB(312, 186), 4);
            assertRGBEquals("Blue", 0xff1155dd, image.getRGB(366, 192), 4);
        }
    }

    @Test
    public void testReadUnsupported() throws IOException {
        ImageReader reader = createReader();

        for (TestData data : getUnsupportedTestData()) {
            reader.setInput(data.getInputStream());

            for (int i = 0; i < data.getImageCount(); i++) {
                try {
                    reader.read(i);
                    fail("Sample should be moved from unsupported to normal test case: " + data);
                }
                catch (IIOException e) {
                    assertThat(e.getMessage().toLowerCase(), containsString("unsupported"));
                }
                catch (Exception e) {
                    failBecause(String.format("Image %s index %s could not be read: %s", data.getInput(), i, e), e);
                }
            }
        }
    }

    @Test
    public void testStreamMetadataNonNull() throws IOException {
        ImageReader reader = createReader();

        for (TestData data : getTestData()) {
            reader.setInput(data.getInputStream());

            try {
                IIOMetadata streamMetadata = reader.getStreamMetadata();
                assertNotNull(streamMetadata);
                assertThat(streamMetadata, instanceOf(TIFFStreamMetadata.class));
            }
            catch (Exception e) {
                failBecause(String.format("Image %s could not be read: %s", data.getInput(), e), e);
            }
        }
    }

    @Test
    public void testStreamMetadataII() throws IOException {
        ImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/ccitt_tolessrows.tif"))) {
            reader.setInput(stream);
            TIFFStreamMetadata streamMetadata = (TIFFStreamMetadata) reader.getStreamMetadata();
            assertEquals(ByteOrder.LITTLE_ENDIAN, streamMetadata.byteOrder);
        }
    }

    @Test
    public void testStreamMetadataMM() throws IOException {
        ImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/sm_colors_pb.tif"))) {
            reader.setInput(stream);
            TIFFStreamMetadata streamMetadata = (TIFFStreamMetadata) reader.getStreamMetadata();
            assertEquals(ByteOrder.BIG_ENDIAN, streamMetadata.byteOrder);
        }
    }

    @Test
    public void testReadRasterGeotiff() throws IOException {
        ImageReader reader = createReader();
        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/geotiff.tif"))) {
            reader.setInput(stream);
            Raster rawRaster = reader.readRaster(0, null);
            float[][] rawSquare = new float[][]{
                    {6.577552E37f, 7.7754113E37f, 2.7962851E38f, 2.47137E38f, 2.0926236E38f},
                    {3.2861367E38f, 2.6394106E38f, 2.455175E38f, 5.1006574E37f, 2.1506686E38f},
                    {2.2375272E38f, 5.031465E37f, 1.8041708E38f, 2.9073664E38f, 2.2908213E38f},
                    {1.255763E38f, 4.7818833E37f, 1.3102714E38f, 1.2462358E38f, 1.812381E36f},
                    {1.5521211E38f, 1.5415674E38f, 2.8042234E38f, 1.0238707E38f, 1.5704234E38f},
            };
            for (int x = 0; x < rawSquare.length; x++) {
                for (int y = 0; y < rawSquare[x].length; y++) {
                    assertEquals(rawSquare[x][y], rawRaster.getSampleFloat(x, y, 0), 0.0001);
                }
            }
        }
    }

    @Test
    public void testReadRaster() throws IOException {
        ImageReader reader = createReader();

        for (TestData data : getTestData()) {
            reader.setInput(data.getInputStream());

            for (int i = 0; i < data.getImageCount(); i++) {
                Raster raster = null;

                try {
                    raster = reader.readRaster(i, null);
                }
                catch (Exception e) {
                    failBecause(String.format("Image %s index %s could not be read: %s", data.getInput(), i, e), e);
                }

                assertNotNull(raster, String.format("Raster %s index %s was null!", data.getInput(), i));

                assertEquals(
                        data.getDimension(i).width,
                        raster.getWidth(),
                        String.format("Raster %s index %s has wrong width: %s", data.getInput(), i, raster.getWidth())
                );
                assertEquals(
                        data.getDimension(i).height, raster.getHeight(),
                        String.format("Raster %s index %s has wrong height: %s", data.getInput(), i, raster.getHeight())
                );
            }
        }
    }

    @Test
    void testVerifiedPNGvsCCITT()  throws IOException {
        BufferedImage verified = ImageIO.read(getClassLoaderResource("/tiff/ccitt/testfax4.png"));

        ImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/tiff/ccitt/testfax4.tif"))) {
            reader.setInput(stream);

            BufferedImage actual = reader.read(0);

            assertImageDataEquals("Image data differs", verified, actual);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testMaxExpansionRatio() {
        assertEquals(2048, TIFFImageReader.maxExpansionRatio(TIFFBaseline.COMPRESSION_CCITT_MODIFIED_HUFFMAN_RLE));
        assertEquals(2048, TIFFImageReader.maxExpansionRatio(TIFFExtension.COMPRESSION_CCITT_T4));
        assertEquals(2048, TIFFImageReader.maxExpansionRatio(TIFFExtension.COMPRESSION_CCITT_T6));
        assertEquals(512, TIFFImageReader.maxExpansionRatio(TIFFBaseline.COMPRESSION_NONE));
        assertEquals(512, TIFFImageReader.maxExpansionRatio(TIFFExtension.COMPRESSION_LZW));
        assertEquals(512, TIFFImageReader.maxExpansionRatio(TIFFExtension.COMPRESSION_DEFLATE));
    }

    @Test
    public void testReadHighExpansionRatioCCITTT6() throws IOException {
        int width = 1600;
        int height = 1200;
        byte[] tiffBytes = createSolidCCITTT6TIFF(width, height);
        long decodedBytes = ((long) width * height) / 8;
        assertTrue(decodedBytes > (long) tiffBytes.length * 512, "Expected ratio > 512:1, bytes=" + tiffBytes.length);
        assertTrue(decodedBytes <= (long) tiffBytes.length * 2048, "Expected ratio <= 2048:1, bytes=" + tiffBytes.length);

        ImageReader reader = createReader();
        try (ImageInputStream stream = new ByteArrayImageInputStream(tiffBytes)) {
            reader.setInput(stream);
            BufferedImage image = reader.read(0);
            assertEquals(width, image.getWidth());
            assertEquals(height, image.getHeight());
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testReadExcessiveExpansionRatioCCITTT6Rejected() throws IOException {
        byte[] tiffBytes = createSolidCCITTT6TIFF(8192, 8192);
        long decodedBytes = (8192L * 8192L) / 8;
        assertTrue(decodedBytes > (long) tiffBytes.length * 2048, "Expected ratio > 2048:1, bytes=" + tiffBytes.length);

        ImageReader reader = createReader();
        try (ImageInputStream stream = new ByteArrayImageInputStream(tiffBytes)) {
            reader.setInput(stream);
            assertThrows(IIOException.class, () -> reader.read(0));
        }
        finally {
            reader.dispose();
        }
    }

    private static byte[] createSolidCCITTT6TIFF(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_BINARY);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageWriter writer = new TIFFImageWriterSpi().createWriterInstance();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(out);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionType("CCITT T.6");
            writer.write(null, new IIOImage(image, null, null), param);
        }
        finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }
}
