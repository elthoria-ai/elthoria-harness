import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;

/** Test-only authored PDF. Parent compiles against the candidate CLI (PDFBox 3).
 * java -cp <helper-classes>:<candidate-cli.jar> ProductContentPdfFixture <private-workspace>
 * Creates only qualification-authored.pdf, using real PDFBox; no model, download,
 * source PDF, offline database, or product/library artifact is created here.
 */
public final class ProductContentPdfFixture {
    public static void main(String[] args) throws Exception {
        PrintStream summary = System.out;
        System.setOut(System.err); // PDFBox diagnostics never share the fixed summary channel.
        if (args.length != 1) throw new IllegalArgumentException("Expected private workspace");
        Path workspace = Path.of(args[0]).toRealPath();
        Path home = Path.of(System.getProperty("user.home")).toRealPath();
        if (!workspace.getParent().equals(home.getParent()) || workspace.equals(home)
                || !workspace.toString().equals(System.getenv("KOMPILE_MCP_TRUSTED_WORKSPACE")))
            throw new IllegalArgumentException("Exact private sibling workspace required");
        Path target = workspace.resolve("qualification-authored.pdf");
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) throw new IllegalArgumentException("Never overwrite a PDF");
        try (PDDocument document = new PDDocument()) {
            for (int physical = 1; physical <= 2; physical++) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    stream.beginText();
                    stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 7);
                    stream.setLeading(9);
                    stream.newLineAtOffset(40, 750);
                    stream.showText(physical == 1 ? "Physical page 1: excluded authored fixture."
                            : "Physical page 2: authored qualification text, not gameplay rules.");
                    if (physical == 2) for (int line = 0; line < 55; line++) {
                        stream.newLine();
                        stream.showText("x".repeat(80));
                    }
                    stream.endText();
                }
            }
            try (var output = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                document.save(output);
            }
        }
        Files.setPosixFilePermissions(target, PosixFilePermissions.fromString("rw-------"));
        try (PDDocument document = Loader.loadPDF(target.toFile())) {
            PDFTextStripper text = new PDFTextStripper();
            text.setStartPage(2); text.setEndPage(2);
            if (document.getNumberOfPages() != 2 || !text.getText(document).contains(
                    "Physical page 2: authored qualification text, not gameplay rules."))
                throw new IllegalStateException("PDFBox authored fixture verification failed");
        }
        summary.println("authored-two-page-pdf-ready");
        summary.flush();
    }
}
