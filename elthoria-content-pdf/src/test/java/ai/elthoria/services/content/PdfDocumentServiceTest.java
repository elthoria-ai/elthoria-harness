package ai.elthoria.services.content;

import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDInlineImage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PdfDocumentServiceTest {
    @TempDir Path temporary;
    private final PdfDocumentService service = new PdfDocumentService();

    @Test
    void inspectsPhysicalPagesAndBoundsUntrustedText() throws Exception {
        Path pdf = fixture(false);
        Map<String, Object> inspected = service.inspect(pdf, 1, 1, 5);
        assertEquals(1, inspected.get("pageCount"));
        assertEquals(false, inspected.get("modelInvoked"));
        Map<?, ?> page = (Map<?, ?>) ((List<?>) inspected.get("pages")).get(0);
        assertEquals(1, page.get("page"));
        assertEquals(5, page.get("text").toString().length());
        assertEquals(true, page.get("textTruncated"));
        assertEquals(1, ((List<?>) page.get("images")).size());
        assertThrows(IllegalArgumentException.class, () -> service.inspect(pdf, 0, 1, 100));
        assertThrows(IllegalArgumentException.class, () -> service.inspect(pdf, 1, 2, 100));
    }

    @Test
    void cropsRotatedDisplayCoordinatesWithoutGeneratingArt() throws Exception {
        Path pdf = fixture(true);
        Map<String, Object> artifact = service.extract(pdf, Map.of("page", 1, "mode", "crop", "dpi", 72,
                "region", Map.of("x", 0, "y", 0, "width", 0.5, "height", 1)), temporary);
        assertEquals(50, artifact.get("width"));
        assertEquals(200, artifact.get("height"));
        BufferedImage decoded = ImageIO.read(Path.of(artifact.get("artifactPath").toString()).toFile());
        assertNotNull(decoded);
        assertEquals(50, decoded.getWidth());
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                Files.readAllBytes(Path.of(artifact.get("artifactPath").toString())))), artifact.get("sha256"));
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                Files.readAllBytes(pdf))), artifact.get("sourceSha256"));
        assertEquals(false, artifact.get("linkedToEntity"));
    }

    @Test
    void retainsEmbeddedRawStreamAndDecodedDerivative() throws Exception {
        Map<String, Object> artifact = service.extract(fixture(false),
                Map.of("page", 1, "mode", "embedded", "imageIndex", 0), temporary);
        assertTrue(Files.size(Path.of(artifact.get("originalStream").toString())) > 0);
        assertEquals(false, artifact.get("originalIsStandaloneImage"));
        assertEquals(10, artifact.get("width"));
        BufferedImage image = ImageIO.read(Path.of(artifact.get("artifactPath").toString()).toFile());
        assertEquals(Color.RED.getRGB(), image.getRGB(0, 0));
        assertThrows(IllegalArgumentException.class, () -> service.extract(fixture(false),
                Map.of("page", 1, "mode", "embedded", "imageIndex", 99), temporary));
    }

    @Test
    void refusesInvalidNumericBoundsAndSymlinkOutput() throws Exception {
        Path pdf = fixture(false);
        assertThrows(IllegalArgumentException.class, () -> service.extract(pdf,
                Map.of("page", 1.5, "mode", "embedded", "imageIndex", 0), temporary));
        assertThrows(IllegalArgumentException.class, () -> service.extract(pdf,
                Map.of("page", 1, "dpi", 300, "region", Map.of("x", 0, "y", 0, "width", 1, "height", 1)), temporary));
        assertThrows(IllegalArgumentException.class, () -> service.extract(pdf,
                Map.of("page", 1, "region", Map.of("x", 0.9, "y", 0, "width", 0.5, "height", 1)), temporary));
        Path link = temporary.resolve("linked-output");
        Files.createSymbolicLink(link, temporary);
        assertThrows(IllegalArgumentException.class, () -> service.extract(pdf,
                Map.of("page", 1, "mode", "embedded", "imageIndex", 0), link));
    }

    @Test
    void rejectsNonPdfAndExcessiveRenderDimensions() throws Exception {
        Path text = temporary.resolve("not.pdf");
        Files.writeString(text, "not a PDF");
        assertThrows(IllegalArgumentException.class, () -> service.pageCount(text));
        Path giant = temporary.resolve("giant.pdf");
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage(new PDRectangle(10000, 10000)));
            document.save(giant.toFile());
        }
        assertThrows(IllegalArgumentException.class, () -> service.extract(giant, Map.of("page", 1, "dpi", 200,
                "region", Map.of("x", 0, "y", 0, "width", 1, "height", 1)), temporary));
    }

    @Test
    void rejectsOversizedAndCyclicMasksBeforeDecodeInBothModes() throws Exception {
        for (COSName maskName : List.of(COSName.MASK, COSName.SMASK)) {
            for (boolean cyclic : List.of(false, true)) {
                Path pdf = temporary.resolve(maskName.getName() + "-" + cyclic + ".pdf");
                try (PDDocument document = new PDDocument()) {
                    PDPage page = new PDPage(new PDRectangle(100, 100));
                    document.addPage(page);
                    PDImageXObject image = LosslessFactory.createFromImage(document,
                            new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB));
                    PDImageXObject mask = LosslessFactory.createFromImage(document,
                            new BufferedImage(1, 1, BufferedImage.TYPE_BYTE_GRAY));
                    if (cyclic) mask.getCOSObject().setItem(maskName, image.getCOSObject());
                    else { mask.setWidth(5000); mask.setHeight(5000); }
                    image.getCOSObject().setItem(maskName, mask.getCOSObject());
                    try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                        stream.drawImage(image, 0, 0);
                    }
                    document.save(pdf.toFile());
                }
                assertThrows(IllegalArgumentException.class, () -> service.extract(pdf,
                        Map.of("page", 1, "mode", "embedded", "imageIndex", 0), temporary));
                assertThrows(IllegalArgumentException.class, () -> service.extract(pdf,
                        Map.of("page", 1, "region", Map.of("x", 0, "y", 0, "width", 1, "height", 1)), temporary));
            }
        }
    }

    @Test
    void rejectsInlineImageRasterDimensionsAtRendererDecodeBoundary() throws Exception {
        Path pdf = temporary.resolve("inline.pdf");
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(new PDRectangle(100, 100));
            document.addPage(page);
            COSDictionary parameters = new COSDictionary();
            parameters.setInt(COSName.WIDTH, 5000);
            parameters.setInt(COSName.HEIGHT, 5000);
            parameters.setInt(COSName.BITS_PER_COMPONENT, 8);
            parameters.setItem(COSName.COLORSPACE, COSName.DEVICEGRAY);
            PDInlineImage image = new PDInlineImage(parameters, new byte[]{0}, null);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.drawImage(image, 0, 0, 10, 10);
            }
            document.save(pdf.toFile());
        }
        assertThrows(IllegalArgumentException.class, () -> service.extract(pdf,
                Map.of("page", 1, "region", Map.of("x", 0, "y", 0, "width", 1, "height", 1)), temporary));
    }

    @Test
    void rejectsSourceSymlinksIncludingAncestorDirectories() throws Exception {
        Path pdf = fixture(false);
        Path link = temporary.resolve("source-link.pdf");
        Files.createSymbolicLink(link, pdf);
        assertThrows(IllegalArgumentException.class, () -> service.pageCount(link));
        Path directoryLink = temporary.resolve("source-directory-link");
        Files.createSymbolicLink(directoryLink, temporary);
        assertThrows(IllegalArgumentException.class, () -> service.inspect(directoryLink.resolve(pdf.getFileName()), 1, 1, 100));
    }

    private Path fixture(boolean rotate) throws Exception {
        Path path = temporary.resolve("source-" + rotate + ".pdf");
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(new PDRectangle(200, 100));
            page.setRotation(rotate ? 90 : 0);
            document.addPage(page);
            BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < 10; x++) for (int y = 0; y < 10; y++) image.setRGB(x, y, Color.RED.getRGB());
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(10, 70);
                stream.showText("A source class table");
                stream.endText();
                stream.drawImage(LosslessFactory.createFromImage(document, image), 10, 10);
            }
            document.save(path.toFile());
        }
        return path;
    }
}
