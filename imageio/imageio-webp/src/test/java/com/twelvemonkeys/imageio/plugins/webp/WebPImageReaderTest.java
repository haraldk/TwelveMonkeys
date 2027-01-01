
package com.twelvemonkeys.imageio.plugins.webp;

import com.twelvemonkeys.imageio.stream.ByteArrayImageInputStream;
import com.twelvemonkeys.imageio.util.ImageReaderAbstractTest;

import javax.imageio.IIOException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.spi.ImageReaderSpi;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.*;
import java.awt.image.*;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;

import static java.util.Arrays.asList;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * WebPImageReaderTest
 */
public class WebPImageReaderTest extends ImageReaderAbstractTest<WebPImageReader> {

    @Override
    protected List<TestData> getTestData() {
        return asList(
                // Original Google WebP sample files
                new TestData(getClassLoaderResource("/webp/1.webp"), new Dimension(550, 368)),
                new TestData(getClassLoaderResource("/webp/5.webp"), new Dimension(1024, 752)),
                // Various samples from javavp8codec project
                new TestData(getClassLoaderResource("/webp/bug3.webp"), new Dimension(95, 95)),
                new TestData(getClassLoaderResource("/webp/segment01.webp"), new Dimension(160, 160)),
                new TestData(getClassLoaderResource("/webp/segment02.webp"), new Dimension(160, 160)),
                new TestData(getClassLoaderResource("/webp/segment03.webp"), new Dimension(160, 160)),
                new TestData(getClassLoaderResource("/webp/small_1x1.webp"), new Dimension(1, 1)),
                new TestData(getClassLoaderResource("/webp/small_1x13.webp"), new Dimension(1, 13)),
                new TestData(getClassLoaderResource("/webp/small_13x1.webp"), new Dimension(13, 1)),
                new TestData(getClassLoaderResource("/webp/small_31x13.webp"), new Dimension(31, 13)),
                new TestData(getClassLoaderResource("/webp/test.webp"), new Dimension(128, 128)),
                new TestData(getClassLoaderResource("/webp/very_short.webp"), new Dimension(63, 66)),
                // Lossless
                new TestData(getClassLoaderResource("/webp/1_webp_ll.webp"), new Dimension(400, 301)),
                new TestData(getClassLoaderResource("/webp/2_webp_ll.webp"), new Dimension(386, 395)),
                new TestData(getClassLoaderResource("/webp/2_webp_ll_alt.webp"), new Dimension(386, 395)),
                new TestData(getClassLoaderResource("/webp/2_webp_ll_noalpha.webp"), new Dimension(386, 395)),
                new TestData(getClassLoaderResource("/webp/3_webp_ll.webp"), new Dimension(800, 600)),
                new TestData(getClassLoaderResource("/webp/4_webp_ll.webp"), new Dimension(421, 163)),
                new TestData(getClassLoaderResource("/webp/5_webp_ll.webp"), new Dimension(300, 300)),
                // Extended format: Alpha + VP8
                new TestData(getClassLoaderResource("/webp/1_webp_a.webp"), new Dimension(400, 301)),
                new TestData(getClassLoaderResource("/webp/2_webp_a.webp"), new Dimension(386, 395)),
                new TestData(getClassLoaderResource("/webp/3_webp_a.webp"), new Dimension(800, 600)),
                new TestData(getClassLoaderResource("/webp/4_webp_a.webp"), new Dimension(421, 163)),
                new TestData(getClassLoaderResource("/webp/5_webp_a.webp"), new Dimension(300, 300)),
                // Extended format: Anim
                new TestData(getClassLoaderResource("/webp/animated-webp-supported.webp"), new Dimension(400, 400),
                        new Dimension(400, 400), new Dimension(400, 400), new Dimension(400, 394),
                        new Dimension(371, 394), new Dimension(394, 382), new Dimension(400, 388),
                        new Dimension(394, 383), new Dimension(394, 394), new Dimension(372, 394),
                        new Dimension(400, 400), new Dimension(320, 382)),
                // Alpha transparency and Alpha filtering
                new TestData(getClassLoaderResource("/webp/alpha_filter.webp"), new Dimension(1600, 1600)),
                // Lossy with grayscale ICC profile
                new TestData(getClassLoaderResource("/webp/incompatible-icc-gray.webp"), new Dimension(766, 1100)),
                // Predictor transform after a color indexing transform that packs pixels (lossless, and lossy with alpha)
                new TestData(getClassLoaderResource("/webp/color_indexing_predictor.webp"), new Dimension(32, 24)),
                new TestData(getClassLoaderResource("/webp/alpha_color_indexing_predictor.webp"), new Dimension(32, 24))
        );
    }

    @Override
    protected ImageReaderSpi createProvider() {
        return new WebPImageReaderSpi();
    }

    @Override
    protected List<String> getFormatNames() {
        return asList("webp", "WEBP");
    }

    @Override
    protected List<String> getSuffixes() {
        return asList("wbp", "webp");
    }

    @Override
    protected List<String> getMIMETypes() {
        return asList("image/webp", "image/x-webp");
    }

    @Test
    public void testReadAndApplyICCProfile() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/photo-iccp-adobergb.webp"))) {
            reader.setInput(stream);

            // We'll read a small portion of the image into a destination type that use sRGB
            ImageReadParam param = new ImageReadParam();
            param.setDestinationType(ImageTypeSpecifier.createFromBufferedImageType(BufferedImage.TYPE_3BYTE_BGR));
            param.setSourceRegion(new Rectangle(20, 20));

            BufferedImage image = reader.read(0, param);
            assertRGBEquals("RGB values differ, incorrect ICC profile or conversion?", 0xFFEA9600, image.getRGB(10, 10), 8);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testRec601ColorConversion() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/blue_tile.webp"))) {
            reader.setInput(stream);

            BufferedImage image = reader.read(0, null);
            assertRGBEquals("RGB values differ, incorrect Y'CbCr -> RGB conversion", 0xFF72AED5, image.getRGB(80, 80), 1);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testReadFromUnknownStreamLength() throws IOException {
        // See #672, image was not decoded and returned all black, when the stream length was unknown (-1).
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = new MemoryCacheImageInputStream(getClassLoaderResource("/webp/photo-iccp-adobergb.webp").openStream()) {
            @Override public long length() {
                return -1;
            }
        }) {
            reader.setInput(stream);

            // We'll read a small portion of the image into a destination type that use sRGB
            ImageReadParam param = new ImageReadParam();
            param.setDestinationType(ImageTypeSpecifier.createFromBufferedImageType(BufferedImage.TYPE_3BYTE_BGR));
            param.setSourceRegion(new Rectangle(10, 10, 20, 20));

            BufferedImage image = reader.read(0, param);
            assertRGBEquals("RGB values differ, image all black?", 0xFFEC9800, image.getRGB(5, 5), 8);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testReadAlphaTransparent() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/1_webp_a.webp"))) {
            reader.setInput(stream);
            BufferedImage image = reader.read(0);

            assertEquals(Transparency.TRANSLUCENT, image.getTransparency());

            assertRGBEquals("Expected transparent corner (0, 0)", 0x00000000, image.getRGB(0, 0) & 0xFF000000, 8);
            assertRGBEquals("Expected opaque center (200, 150)", 0xff9a4e01, image.getRGB(200, 150), 8);
            assertRGBEquals("Expected transparent corner (399, 0)", 0x00000000, image.getRGB(399, 0) & 0xFF000000, 8);
            assertRGBEquals("Expected transparent corner (0, 300)", 0x00000000, image.getRGB(0, 300) & 0xFF000000, 8);
            assertRGBEquals("Expected transparent corner (399, 300)", 0x00000000, image.getRGB(399, 300) & 0xFF000000, 8);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testAlphaSubsampling() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/alpha_filter.webp"))) {
            reader.setInput(stream);

            // Read the image using a subsampling factor of 2 
            ImageReadParam param = new ImageReadParam();
            param.setSourceSubsampling(2, 2, 0, 0);

            BufferedImage image = reader.read(0, param);

            assertRGBEquals("Expected transparent at (100, 265)", 0x00000000, image.getRGB(100, 265) & 0xFF000000, 8);
            assertRGBEquals("Expected transparent at (512, 320)", 0x00000000, image.getRGB(512, 320) & 0xFF000000, 8);
            assertRGBEquals("Expected opaque at (666, 444)", 0xFF000000, image.getRGB(666, 444) & 0xFF000000, 8);
            assertRGBEquals("Expected opaque corner (799, 799)", 0xFF000000, image.getRGB(699, 699) & 0xFF000000, 8);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testLosslessSourceRegionSubsampling() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/2_webp_ll_noalpha.webp"))) {
            reader.setInput(stream);

            // We'll read a small portion of the image using a subsampling factor of 2
            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(new Rectangle(100, 20, 200, 200));
            param.setSourceSubsampling(2, 2, 0, 0);

            BufferedImage image = reader.read(0, param);

            for (int x = 0; x < 23; x++) {
                assertRGBEquals("Expected white at (" + x + ", 0)", 0xFFFFFFFF, image.getRGB(x, 0), 0);
            }

            for (int x = 24; x < 29; x++) {
                assertRGBEquals("Expected black at (" + x + ", 0)", 0xFF000000, image.getRGB(x, 0), 0);
            }

            for (int x = 30; x < 64; x++) {
                assertRGBEquals("Expected grey at (" + x + ", 0)", 0xFFF1F1F1, image.getRGB(x, 0), 0);
            }

            for (int x = 66; x < 69; x++) {
                assertRGBEquals("Expected black at (" + x + ", 0)", 0xFF000000, image.getRGB(x, 0), 0);
            }

            for (int x = 70; x < 100; x++) {
                assertRGBEquals("Expected white at (" + x + ", 0)", 0xFFFFFFFF, image.getRGB(x, 0), 0);
            }
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testLosslessSourceRegionNoSubsampling() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/2_webp_ll_noalpha.webp"))) {
            reader.setInput(stream);

            // We'll read a small portion of the image without using subsampling
            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceRegion(new Rectangle(100, 20, 200, 200));

            BufferedImage image = reader.read(0, param);

            for (int x = 0; x < 45; x++) {
                assertRGBEquals("Expected white at (" + x + ", 0)", 0xFFFFFFFF, image.getRGB(x, 0), 0);
            }

            for (int x = 48; x < 58; x++) {
                assertRGBEquals("Expected black at (" + x + ", 0)", 0xFF000000, image.getRGB(x, 0), 0);
            }

            for (int x = 60; x < 128; x++) {
                assertRGBEquals("Expected grey at (" + x + ", 0)", 0xFFF1F1F1, image.getRGB(x, 0), 0);
            }

            for (int x = 131; x < 138; x++) {
                assertRGBEquals("Expected black at (" + x + ", 0)", 0xFF000000, image.getRGB(x, 0), 0);
            }

            for (int x = 140; x < 200; x++) {
                assertRGBEquals("Expected white at (" + x + ", 0)", 0xFFFFFFFF, image.getRGB(x, 0), 0);
            }
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testReadWithSubsampleParamPixelsAllData() throws IOException {
        for (TestData data : getTestData()) {
            assertSubsampledReadEquals(data, null, 2, 2, 0, 0);
            assertSubsampledReadEquals(data, null, 3, 5, 0, 0);
            // Larger than a macroblock
            assertSubsampledReadEquals(data, null, 17, 19, 0, 0);

            Dimension size = data.getDimension(0);
            if (size.width >= 32 && size.height >= 24) {
                assertSubsampledReadEquals(data, null, 3, 2, 1, 1);
                assertSubsampledReadEquals(data, null, 1, 5, 0, 4);
                assertSubsampledReadEquals(data, new Rectangle(3, 5, 21, 13), 2, 2, 0, 0);
                assertSubsampledReadEquals(data, new Rectangle(9, 7, 22, 16), 3, 4, 2, 1);
                // Lower right corner
                assertSubsampledReadEquals(data, new Rectangle(size.width - 18, size.height - 11, 18, 11), 5, 3, 1, 0);
            }
        }
    }

    private void assertSubsampledReadEquals(TestData data, Rectangle region, int xSub, int ySub, int xOff, int yOff) throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream input = data.getInputStream()) {
            reader.setInput(input);

            ImageReadParam param = reader.getDefaultReadParam();
            BufferedImage image = reader.read(0, param);

            if (region != null) {
                image = image.getSubimage(region.x, region.y, region.width, region.height);
            }

            param.setSourceRegion(region);
            param.setSourceSubsampling(xSub, ySub, xOff, yOff);

            String message = String.format("%s, region: %s, subsampling: %d/%d, offset: %d/%d", data, region, xSub, ySub, xOff, yOff);
            assertSubsampledImageDataEquals(message, image, reader.read(0, param), param);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    void testSubsampleLargeVP8FromRepositorySample() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/alpha_filter.webp"))) {
            reader.setInput(stream);

            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceSubsampling(8, 8, 0, 0);

            BufferedImage image = reader.read(0, param);

            assertEquals(200, image.getWidth());
            assertEquals(200, image.getHeight());
            assertEquals(Transparency.TRANSLUCENT, image.getTransparency());
            assertRGBEquals("Expected transparent area to stay transparent after subsampling", 0x00000000, image.getRGB(25, 66) & 0xFF000000, 8);
            assertRGBEquals("Expected opaque area to stay opaque after subsampling", 0xFF000000, image.getRGB(166, 111) & 0xFF000000, 8);
        }
        finally {
            reader.dispose();
        }
    }

    /**
     * This test compares alpha channel information that is decoded by the WebPImageReader with the known "good" alpha 
     * channel information. To generate the known "good" alpha channel information, we use the command line and libwebp,
     * e.g.
     * 
     * <pre>{@code
     * dwebp imageio/imageio-webp/src/test/resources/webp/lossless.transparent.webp -o /tmp/lossless.transparent.png
     * magick /tmp/lossless.transparent.png -alpha extract -depth 8 gray:/tmp/lossless.transparent-alpha.raw
     * shasum -a 256 /tmp/lossless.transparent-alpha.raw
     * }</pre>
     * 
     * @throws IOException
     */
    @Test
    public void testReadWriteTransparentWebP() throws IOException {
        WebPImageReader reader = createReader();
  
        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/lossless.transparent.webp"))) {
            reader.setInput(stream);

            // Read dimensions
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            assertEquals(1920, width, "Expected width of 1920");
            assertEquals(1477, height, "Expected height of 1477");

            // Read the full image and validate alpha output (exercises long LZ77 back-references).
            BufferedImage image = reader.read(0);
            assertNotNull(image, "Image should not be null");
            assertEquals(width, image.getWidth(), "Image width should match");
            assertEquals(height, image.getHeight(), "Image height should match");
            assertTrue(image.getColorModel().hasAlpha(), "Image should have alpha channel");
            assertEquals("79ffff20392a9cef308b317cbac9d3e57f78e26a4f49fb38b3f3b4dbc4e63c50",
                    sha256Alpha(image), "Alpha plane hash mismatch");
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testLosslessSimpleDistanceCodeOutsideAlphabet() throws IOException {
        // 82 byte 1 x 1 lossless image, where the distance tree is stored as a "simple code" holding
        // symbol 255. The distance alphabet has 40 symbols, and as a distance prefix 255 makes
        // lz77decode shift by 126, wrap, and index the DISTANCES table with a negative value.
        byte[] poc = Base64.getDecoder().decode(
                "UklGRkoAAABXRUJQVlA4TD4AAAAvAAAAAAAIEq2vi4j+AwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==");

        WebPImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(poc)) {
            reader.setInput(stream);

            IIOException exception = assertThrows(IIOException.class, () -> reader.read(0));
            assertTrue(exception.getMessage().contains("alphabet"), exception.getMessage());
        }
        finally {
            reader.dispose();
        }
    }
          
    @Test
    public void testLosslessPlaneDistanceCodeNarrowImage() throws IOException {
        // 1 x 2 lossless image, where the second pixel is a backward reference using distance code 80
        // (xi = -7, yi = 1). For width 1, xi + yi * width < 1, so the spec clamps the distance to 1
        // (copy the pixel above), libwebp decodes this as two identical pixels.
        byte[] data = Base64.getDecoder().decode("UklGRh4AAABXRUJQVlA4TBIAAAAvAEAAEACQEvq/WoEK2P8y+AA=");

        WebPImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(data)) {
            reader.setInput(stream);

            BufferedImage image = reader.read(0);
            assertEquals(1, image.getWidth());
            assertEquals(2, image.getHeight());
            assertRGBEquals("Unexpected pixel at (0, 0)", 0xff400080, image.getRGB(0, 0), 0);
            assertRGBEquals("Unexpected pixel at (0, 1)", 0xff400080, image.getRGB(0, 1), 0);
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testICCProfileSizeOutOfRange() throws IOException {
        // 166 byte image with an 'ICCP' chunk, where the profile header declares a size of 0xffffffff
        byte[] poc = Base64.getDecoder().decode(
                "UklGRp4AAABXRUJQVlA4WAoAAAAgAAAADwAADwAASUNDUIAAAAD/////AAAAAAAAAAAAAAAAUkdCIAAAAAAAAAAAAAAAAAAAAABhY3NwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==");

        WebPImageReader reader = createReader();

        try (ImageInputStream stream = new ByteArrayImageInputStream(poc)) {
            reader.setInput(stream);

            IIOException exception = assertThrows(IIOException.class, () -> reader.read(0));
            assertTrue(exception.getMessage().contains("ICCP"), exception.getMessage());
        }
        finally {
            reader.dispose();
        }
    }

    @Test
    public void testLosslessColorIndexOutsideColorTable() throws IOException {
        // #1361: indices >= color_table_size must decode as transparent black (0x00000000)
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(
                getClassLoaderResource("/webp/color_table_padding.webp"))) {

            reader.setInput(stream);
            assertColorTablePadding(reader.read(0));
        }
        finally {
            reader.dispose();
        }
    }

    /**
     * A color indexing transform with 16 colors or fewer packs several pixels into one, which makes the image
     * narrower. Transforms that come after it in the stream apply to the packed image, at the reduced width.
     * The expected value is from libwebp:
     *
     * <pre>{@code
     * dwebp imageio/imageio-webp/src/test/resources/webp/color_indexing_predictor.webp -pam -o /tmp/color_indexing_predictor.pam
     * tail -c 3072 /tmp/color_indexing_predictor.pam | shasum -a 256
     * }</pre>
     */
    @Test
    public void testLosslessPredictorAfterPackedColorIndexing() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/color_indexing_predictor.webp"))) {
            reader.setInput(stream);

            BufferedImage image = reader.read(0);
            assertEquals("798eefa14a2721122d856d954dac9d3925123fc1a64c0f7f32ad6334e8eb23b6",
                    sha256RGBA(image), "RGBA hash mismatch");
        }
        finally {
            reader.dispose();
        }
    }

    /**
     * Same as {@link #testLosslessPredictorAfterPackedColorIndexing()}, but for a lossless alpha channel in a lossy image.
     * The expected value is from libwebp:
     *
     * <pre>{@code
     * dwebp imageio/imageio-webp/src/test/resources/webp/alpha_color_indexing_predictor.webp -alpha -o /tmp/alpha_color_indexing_predictor.pgm
     * tail -c 768 /tmp/alpha_color_indexing_predictor.pgm | shasum -a 256
     * }</pre>
     */
    @Test
    public void testAlphaPredictorAfterPackedColorIndexing() throws IOException {
        WebPImageReader reader = createReader();

        try (ImageInputStream stream = ImageIO.createImageInputStream(getClassLoaderResource("/webp/alpha_color_indexing_predictor.webp"))) {
            reader.setInput(stream);

            BufferedImage image = reader.read(0);
            assertEquals("8af17425f46dd2b46fef378a5f9b55374ee049c09d33734f0aa3152b72a4f2fc",
                    sha256Alpha(image), "Alpha plane hash mismatch");
        }
        finally {
            reader.dispose();
        }
    }

    private void assertColorTablePadding(BufferedImage image) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int expected = x < 8 ? 0x00000000 : 0xFF000000;
                int mask = x < 8 ? 0xFFFFFFFF : 0xFF000000;

                assertRGBEquals(
                        "Unexpected pixel at (" + x + ", " + y + ")",
                        expected, image.getRGB(x, y) & mask, 0);
            }
        }
    }

    private static String sha256Alpha(BufferedImage image) {
        WritableRaster alphaRaster = image.getAlphaRaster();
        assertNotNull(alphaRaster, "Image should have alpha raster");

        int width = alphaRaster.getWidth();
        int height = alphaRaster.getHeight();
        int[] samples = alphaRaster.getSamples(0, 0, width, height, 0, (int[]) null);

        MessageDigest digest = sha256Digest();

        for (int sample : samples) {
            digest.update((byte) sample);
        }

        return toHex(digest.digest());
    }

    private static String sha256RGBA(BufferedImage image) {
        int width = image.getWidth();
        int[] pixels = image.getRGB(0, 0, width, image.getHeight(), null, 0, width);

        MessageDigest digest = sha256Digest();

        for (int argb : pixels) {
            digest.update((byte) (argb >> 16));
            digest.update((byte) (argb >> 8));
            digest.update((byte) argb);
            digest.update((byte) (argb >>> 24));
        }

        return toHex(digest.digest());
    }

    private static MessageDigest sha256Digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        }
        catch (NoSuchAlgorithmException e) {
            throw new AssertionError("SHA-256 not available", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            builder.append(Character.forDigit((b >>> 4) & 0x0f, 16));
            builder.append(Character.forDigit(b & 0x0f, 16));
        }
        return builder.toString();
    }
}
