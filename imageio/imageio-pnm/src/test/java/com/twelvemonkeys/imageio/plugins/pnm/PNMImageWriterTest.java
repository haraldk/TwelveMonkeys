package com.twelvemonkeys.imageio.plugins.pnm;

import com.twelvemonkeys.imageio.util.ImageWriterAbstractTest;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.spi.ImageWriterSpi;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PNMImageWriterTest extends ImageWriterAbstractTest<PNMImageWriter> {
    @Override
    protected ImageWriterSpi createProvider() {
        return new PNMImageWriterSpi();
    }

    @Override
    protected List<? extends RenderedImage> getTestData() {
        return Arrays.asList(
                new BufferedImage(100, 100, BufferedImage.TYPE_BYTE_BINARY),
                new BufferedImage(100, 100, BufferedImage.TYPE_3BYTE_BGR),
                new BufferedImage(100, 100, BufferedImage.TYPE_BYTE_GRAY),
                new BufferedImage(100, 100, BufferedImage.TYPE_USHORT_GRAY),
                new BufferedImage(100, 100, BufferedImage.TYPE_INT_BGR),
                new BufferedImage(10, 10, BufferedImage.TYPE_INT_BGR)
        );
    }

    @Test
    public void testWriteReadBack() throws IOException {
        for (int type : new int[] {BufferedImage.TYPE_BYTE_GRAY, BufferedImage.TYPE_3BYTE_BGR, BufferedImage.TYPE_USHORT_GRAY, BufferedImage.TYPE_INT_RGB}) {
            BufferedImage image = drawSomething(new BufferedImage(40, 30, type));

            assertWritten(image.getRaster(), new IIOImage(image, null, null));
        }
    }

    @Test
    public void testWriteSubimageByteGray() throws IOException {
        assertSubimageWritten(BufferedImage.TYPE_BYTE_GRAY);
    }

    @Test
    public void testWriteSubimage3ByteBGR() throws IOException {
        assertSubimageWritten(BufferedImage.TYPE_3BYTE_BGR);
    }

    @Test
    public void testWriteSubimageUShortGray() throws IOException {
        assertSubimageWritten(BufferedImage.TYPE_USHORT_GRAY);
    }

    @Test
    public void testWriteSubimageIntRGB() throws IOException {
        assertSubimageWritten(BufferedImage.TYPE_INT_RGB);
    }

    private void assertSubimageWritten(final int type) throws IOException {
        BufferedImage image = drawSomething(new BufferedImage(40, 30, type));
        BufferedImage subimage = image.getSubimage(10, 5, 20, 15);

        assertWritten(subimage.getRaster(), new IIOImage(subimage, null, null));

        // Child raster that keeps the coordinates of the parent
        Raster child = image.getRaster().createChild(10, 5, 20, 15, 10, 5, null);
        assertWritten(child, new IIOImage(child, null, null));
    }

    private void assertWritten(final Raster expected, final IIOImage image) throws IOException {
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
        assertEquals(expected.getWidth(), written.getWidth());
        assertEquals(expected.getHeight(), written.getHeight());
        assertArrayEquals(
                expected.getPixels(expected.getMinX(), expected.getMinY(), expected.getWidth(), expected.getHeight(), (int[]) null),
                written.getRaster().getPixels(0, 0, written.getWidth(), written.getHeight(), (int[]) null)
        );
    }
}