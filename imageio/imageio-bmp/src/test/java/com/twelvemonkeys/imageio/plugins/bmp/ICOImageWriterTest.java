package com.twelvemonkeys.imageio.plugins.bmp;

import com.twelvemonkeys.imageio.util.ImageWriterAbstractTest;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.imageio.spi.ImageWriterSpi;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static com.twelvemonkeys.imageio.util.ImageReaderAbstractTest.assertRGBEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * ICOImageWriterTest.
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by : harald.kuhr$
 * @version : ICOImageWriterTest.java,v 1.0 25/06/2020 harald.kuhr Exp$
 */
public class ICOImageWriterTest extends ImageWriterAbstractTest<ICOImageWriter> {
    @Override
    protected ImageWriterSpi createProvider() {
        return new ICOImageWriterSpi();
    }

    @Override
    protected List<? extends RenderedImage> getTestData() {
        return Arrays.asList(
                new BufferedImage(8, 8, BufferedImage.TYPE_4BYTE_ABGR),
                new BufferedImage(16, 16, BufferedImage.TYPE_4BYTE_ABGR),
                new BufferedImage(32, 32, BufferedImage.TYPE_4BYTE_ABGR),
                new BufferedImage(64, 64, BufferedImage.TYPE_4BYTE_ABGR),
                new BufferedImage(128, 128, BufferedImage.TYPE_4BYTE_ABGR)
        );
    }

    @Test
    public void testWriteKeepsColors() throws IOException {
        assertColorsKept(32, 32);
        assertColorsKept(32, 16);
        assertColorsKept(16, 32);
    }

    private void assertColorsKept(int width, int height) throws IOException {
        BufferedImage original = new BufferedImage(width, height, BufferedImage.TYPE_4BYTE_ABGR);
        original.setRGB(0, 0, 0xffff0000);
        original.setRGB(width - 1, 0, 0xff00ff00);
        original.setRGB(0, height - 1, 0xff0000ff);
        original.setRGB(width - 1, height - 1, 0xff204080);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            ICOImageWriter writer = createWriter();
            writer.setOutput(output);
            writer.write(original);
            writer.dispose();
        }

        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            ICOImageReader reader = new ICOImageReader(new ICOImageReaderSpi());
            reader.setInput(input);
            BufferedImage image = reader.read(0);
            reader.dispose();

            assertEquals(width, image.getWidth());
            assertEquals(height, image.getHeight());
            assertRGBEquals("Red differs", 0xffff0000, image.getRGB(0, 0), 0);
            assertRGBEquals("Green differs", 0xff00ff00, image.getRGB(width - 1, 0), 0);
            assertRGBEquals("Blue differs", 0xff0000ff, image.getRGB(0, height - 1), 0);
            assertRGBEquals("Mixed color differs", 0xff204080, image.getRGB(width - 1, height - 1), 0);
        }
    }
}
