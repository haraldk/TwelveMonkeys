package com.twelvemonkeys.imageio.plugins.psd;

import com.twelvemonkeys.imageio.util.ImageWriterAbstractTest;

import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.spi.ImageWriterSpi;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * PSDImageWriterTest.
 *
 * @author <a href="mailto:harald.kuhr@gmail.com">Harald Kuhr</a>
 * @author last modified by $Author: haraldk$
 * @version $Id: PSDImageWriterTest.java,v 1.0 05/05/2021 haraldk Exp$
 */
public class PSDImageWriterTest extends ImageWriterAbstractTest<PSDImageWriter> {
    @Override
    protected ImageWriterSpi createProvider() {
        return new PSDImageWriterSpi();
    }

    @Override
    protected List<? extends RenderedImage> getTestData() {
        return Arrays.asList(
                new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB),
                new BufferedImage(301, 199, BufferedImage.TYPE_INT_ARGB),
                new BufferedImage(299, 201, BufferedImage.TYPE_3BYTE_BGR),
                new BufferedImage(160, 90, BufferedImage.TYPE_4BYTE_ABGR),
                new BufferedImage(90, 160, BufferedImage.TYPE_BYTE_GRAY),
                new BufferedImage(30, 20, BufferedImage.TYPE_USHORT_GRAY),
                new BufferedImage(30, 20, BufferedImage.TYPE_BYTE_BINARY),
                new BufferedImage(30, 20, BufferedImage.TYPE_BYTE_INDEXED)
        );
    }

    @Test
    public void testWriteReadBack() throws IOException {
        assertWritten(drawSomething(new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB)));
    }

    @Test
    public void testWriteSubimage() throws IOException {
        BufferedImage image = drawSomething(new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB));

        assertWritten(image.getSubimage(10, 5, 20, 15));
    }

    private void assertWritten(final BufferedImage image) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ImageWriter writer = createWriter();

        try (ImageOutputStream stream = ImageIO.createImageOutputStream(buffer)) {
            writer.setOutput(stream);
            writer.write(image);
        }
        finally {
            writer.dispose();
        }

        BufferedImage written = ImageIO.read(new ByteArrayInputStream(buffer.toByteArray()));

        assertNotNull(written);
        assertEquals(image.getWidth(), written.getWidth());
        assertEquals(image.getHeight(), written.getHeight());

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                assertEquals(String.format("#%08x", image.getRGB(x, y)), String.format("#%08x", written.getRGB(x, y)), x + ", " + y);
            }
        }
    }
}
