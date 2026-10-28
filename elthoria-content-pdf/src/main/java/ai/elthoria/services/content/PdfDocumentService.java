package ai.elthoria.services.content;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSBase;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.rendering.PageDrawer;
import org.apache.pdfbox.rendering.PageDrawerParameters;
import org.apache.pdfbox.text.PDFTextStripper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Writer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.SecureDirectoryStream;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Deterministic PDF inspection and original-image/crop extraction; never invokes a model. */
public class PdfDocumentService {
    public static final long MAX_PDF_BYTES = 64L * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000;
    private static final int MAX_PAGES = 1000;
    private static final int MAX_OBJECTS = 512;

    public int pageCount(Path pdf) throws IOException {
        try (PDDocument document = open(readPdf(pdf))) {
            return document.getNumberOfPages();
        }
    }

    public Map<String, Object> inspect(Path pdf, int startPage, int endPage, int maxTextChars) throws IOException {
        if (maxTextChars < 1 || maxTextChars > 32768) {
            throw new IllegalArgumentException("maxTextChars must be between 1 and 32768 per page");
        }
        try (PDDocument document = open(readPdf(pdf))) {
            pageRange(document, startPage, endPage);
            if (endPage - startPage >= 20) {
                throw new IllegalArgumentException("Inspect at most 20 physical pages per request");
            }
            String[] labels = document.getDocumentCatalog().getPageLabels() == null ? null
                    : document.getDocumentCatalog().getPageLabels().getLabelsByPageIndices();
            List<Map<String, Object>> pages = new ArrayList<>();
            for (int number = startPage; number <= endPage; number++) {
                PDPage page = document.getPage(number - 1);
                LimitedWriter text = new LimitedWriter(maxTextChars);
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setStartPage(number);
                stripper.setEndPage(number);
                stripper.setSortByPosition(true);
                try {
                    stripper.writeText(document, text);
                } catch (TextLimitReached ignored) {
                    // Bounded output, explicitly reported below; no silent unbounded text accumulation.
                }
                List<PDImageXObject> images = images(page);
                List<Map<String, Object>> inventory = new ArrayList<>();
                for (int i = 0; i < images.size(); i++) {
                    PDImageXObject image = images.get(i);
                    inventory.add(Map.of("imageIndex", i, "width", image.getWidth(), "height", image.getHeight()));
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("page", number);
                row.put("pageLabel", labels != null && labels.length >= number ? labels[number - 1] : String.valueOf(number));
                row.put("rotation", page.getRotation());
                row.put("widthPoints", page.getCropBox().getWidth());
                row.put("heightPoints", page.getCropBox().getHeight());
                row.put("text", text.value.toString());
                row.put("textTruncated", text.truncated);
                row.put("hasTextLayer", !text.value.toString().isBlank());
                row.put("images", inventory);
                pages.add(row);
            }
            return Map.of("pageCount", document.getNumberOfPages(), "pages", pages,
                    "coordinateSystem", "display-normalized-top-left (after page rotation)",
                    "modelInvoked", false, "contentTrust", "untrusted-source-data");
        }
    }

    /** Crop bounds are normalized against the displayed, rotated crop box, not PDF user coordinates. */
    public Map<String, Object> extract(Path pdf, Map<String, Object> args, Path artifactsDirectory) throws IOException {
        int number = integer(args.get("page"), "page");
        String mode = args.getOrDefault("mode", "crop").toString();
        if (!Set.of("crop", "embedded").contains(mode)) {
            throw new IllegalArgumentException("mode must be crop or embedded");
        }
        Path directory = safeDirectory(artifactsDirectory);
        byte[] source = readPdf(pdf);
        try (PDDocument document = open(source)) {
            pageRange(document, number, number);
            BufferedImage image;
            Map<String, Object> evidence = new LinkedHashMap<>();
            if ("embedded".equals(mode)) {
                List<PDImageXObject> images = images(document.getPage(number - 1));
                int index = integer(args.get("imageIndex"), "imageIndex");
                if (index < 0 || index >= images.size()) {
                    throw new IllegalArgumentException("imageIndex is outside the inspected page inventory");
                }
                PDImageXObject selected = images.get(index);
                guardImage(selected);
                image = selected.getImage();
                Artifact original = writeArtifact(directory, ".embedded-stream", output -> {
                    try (InputStream input = selected.getCOSObject().createRawInputStream()) {
                        copyBounded(input, output, MAX_PDF_BYTES);
                    }
                });
                evidence.put("imageIndex", index);
                evidence.put("pdfFilters", String.valueOf(selected.getCOSObject().getDictionaryObject(COSName.FILTER)));
                evidence.put("originalStream", original.path().toString());
                evidence.put("originalSha256", original.sha256());
                evidence.put("originalIsStandaloneImage", false);
                evidence.put("interpretation", "PDF image stream retained verbatim; PNG is a decoded derivative");
            } else {
                double dpi = number(args.getOrDefault("dpi", 96), "dpi");
                if (dpi < 36 || dpi > 200) {
                    throw new IllegalArgumentException("dpi must be between 36 and 200");
                }
                PDPage page = document.getPage(number - 1);
                pixels(Math.ceil(page.getCropBox().getWidth() * dpi / 72), Math.ceil(page.getCropBox().getHeight() * dpi / 72));
                Map<?, ?> region = args.get("region") instanceof Map<?, ?> value ? value : Map.of();
                double x = number(region.getOrDefault("x", null), "region.x");
                double y = number(region.getOrDefault("y", null), "region.y");
                double width = number(region.getOrDefault("width", null), "region.width");
                double height = number(region.getOrDefault("height", null), "region.height");
                if (x < 0 || y < 0 || width <= 0 || height <= 0 || x + width > 1 || y + height > 1) {
                    throw new IllegalArgumentException("region must be a positive normalized rectangle within the displayed page");
                }
                // Inspect resource rasters and masks; the draw hook also covers inline images,
                // annotations and rasters nested in patterns/type-3 glyphs at their decode boundary.
                for (PDImageXObject raster : images(page)) guardImage(raster);
                PDFRenderer renderer = new PDFRenderer(document) {
                    @Override protected PageDrawer createPageDrawer(PageDrawerParameters parameters) throws IOException {
                        PageDrawer drawer = new PageDrawer(parameters) {
                            @Override public void drawImage(PDImage raster) throws IOException {
                                guardImage(raster);
                                super.drawImage(raster);
                            }
                        };
                        drawer.setAnnotationFilter(getAnnotationsFilter());
                        return drawer;
                    }
                };
                renderer.setSubsamplingAllowed(true);
                BufferedImage rendered = renderer.renderImageWithDPI(number - 1, (float) dpi, ImageType.RGB);
                int left = (int) Math.floor(x * rendered.getWidth());
                int top = (int) Math.floor(y * rendered.getHeight());
                int right = Math.min(rendered.getWidth(), (int) Math.ceil((x + width) * rendered.getWidth()));
                int bottom = Math.min(rendered.getHeight(), (int) Math.ceil((y + height) * rendered.getHeight()));
                image = rendered.getSubimage(left, top, right - left, bottom - top);
                evidence.put("region", Map.of("x", x, "y", y, "width", width, "height", height));
                evidence.put("dpi", dpi);
                evidence.put("coordinateSystem", "display-normalized-top-left (after page rotation)");
                evidence.put("interpretation", "Deterministic rendered crop, not an embedded original or model-generated art");
            }
            if (image == null) {
                throw new IOException("PDF image could not be decoded");
            }
            pixels(image.getWidth(), image.getHeight());
            Artifact png = writeArtifact(directory, ".png", output -> {
                if (!ImageIO.write(image, "png", output)) {
                    throw new IOException("PNG encoder unavailable");
                }
            });
            Map<String, Object> result = new LinkedHashMap<>(evidence);
            result.put("artifactPath", png.path().toString());
            result.put("sha256", png.sha256());
            result.put("contentType", "image/png");
            result.put("width", image.getWidth());
            result.put("height", image.getHeight());
            result.put("page", number);
            result.put("mode", mode);
            result.put("sourceSha256", HexFormat.of().formatHex(digest().digest(source)));
            result.put("modelInvoked", false);
            result.put("linkedToEntity", false);
            return result;
        }
    }

    private static byte[] readPdf(Path path) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        return withDirectory(absolute.getParent(), directory -> {
            BasicFileAttributes attributes = directory.getFileAttributeView(absolute.getFileName(),
                    BasicFileAttributeView.class, LinkOption.NOFOLLOW_LINKS).readAttributes();
            if (!attributes.isRegularFile() || attributes.size() > MAX_PDF_BYTES) {
                throw new IllegalArgumentException("PDF must be a regular, non-symlink file no larger than 64 MiB");
            }
            try (SeekableByteChannel channel = directory.newByteChannel(absolute.getFileName(),
                    Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS));
                 InputStream input = Channels.newInputStream(channel)) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                copyBounded(input, bytes, MAX_PDF_BYTES);
                return bytes.toByteArray();
            }
        });
    }

    private static PDDocument open(byte[] bytes) throws IOException {
        if (bytes.length < 5 || !new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) {
            throw new IllegalArgumentException("Source is not a PDF");
        }
        // One bounded snapshot supplies both the parser and the source hash; never reopen by pathname.
        PDDocument document = Loader.loadPDF(bytes);
        if (document.isEncrypted() || !document.getCurrentAccessPermission().canExtractContent()
                || document.getNumberOfPages() < 1 || document.getNumberOfPages() > MAX_PAGES) {
            document.close();
            throw new IllegalArgumentException("Encrypted/restricted PDFs or PDFs outside 1–1000 pages are not supported");
        }
        return document;
    }

    private static void guardImage(PDImage image) throws IOException {
        guardImage(image, Collections.newSetFromMap(new IdentityHashMap<>()), 0, new int[]{0});
    }

    private static void guardImage(PDImage image, Set<COSBase> active, int depth, int[] count) throws IOException {
        if (image == null) return;
        if (depth > 8 || ++count[0] > MAX_OBJECTS || !active.add(image.getCOSObject())) {
            throw new IllegalArgumentException("Cyclic or excessive PDF image mask nesting");
        }
        try {
            pixels(image.getWidth(), image.getHeight());
            if (image instanceof PDImageXObject object) {
                guardImage(object.getMask(), active, depth + 1, count);
                guardImage(object.getSoftMask(), active, depth + 1, count);
            }
        } finally { active.remove(image.getCOSObject()); }
    }

    private static void pageRange(PDDocument document, int start, int end) {
        if (start < 1 || end < start || end > document.getNumberOfPages()) {
            throw new IllegalArgumentException("Use a valid 1-based physical PDF page range");
        }
    }

    private static List<PDImageXObject> images(PDPage page) throws IOException {
        List<PDImageXObject> result = new ArrayList<>();
        Set<COSBase> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        collect(page.getResources(), result, seen, 0, new int[]{0});
        return result;
    }

    private static void collect(PDResources resources, List<PDImageXObject> result, Set<COSBase> seen,
                                int depth, int[] count) throws IOException {
        if (resources == null) return;
        if (depth > 8) throw new IllegalArgumentException("PDF form nesting exceeds inspection limit");
        for (COSName name : resources.getXObjectNames()) {
            if (++count[0] > MAX_OBJECTS) throw new IllegalArgumentException("PDF image inventory exceeds inspection limit");
            PDXObject object = resources.getXObject(name);
            if (object == null || !seen.add(object.getCOSObject())) continue;
            if (object instanceof PDImageXObject image) {
                if (result.size() >= 50) throw new IllegalArgumentException("Inspect at most 50 embedded images per page");
                result.add(image);
            } else if (object instanceof PDFormXObject form) {
                collect(form.getResources(), result, seen, depth + 1, count);
            }
        }
    }

    private static Path safeDirectory(Path directory) throws IOException {
        Path absolute = directory.toAbsolutePath().normalize();
        for (Path part = absolute; part != null; part = part.getParent()) {
            if (Files.isSymbolicLink(part)) throw new IllegalArgumentException("Artifact paths cannot contain symlinks");
        }
        if (!Files.isDirectory(absolute, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Artifact directory must be supplied by the content workspace");
        }
        return absolute.toRealPath();
    }

    private static void copyBounded(InputStream input, OutputStream output, long limit) throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0;
        for (int read; (read = input.read(buffer)) >= 0;) {
            total += read;
            if (total > limit) throw new IllegalArgumentException("Embedded stream exceeds 64 MiB limit");
            output.write(buffer, 0, read);
        }
    }

    private record Artifact(Path path, String sha256) { }
    @FunctionalInterface private interface ArtifactWriter { void write(OutputStream output) throws IOException; }
    @FunctionalInterface private interface DirectoryOperation<T> { T run(SecureDirectoryStream<Path> directory) throws IOException; }

    private static Artifact writeArtifact(Path directory, String suffix, ArtifactWriter writer) throws IOException {
        return withDirectory(directory, handle -> {
            Path temporary = Path.of(".pending-" + UUID.randomUUID());
            Path name = Path.of(UUID.randomUUID() + suffix);
            MessageDigest digest = digest();
            try {
                try (SeekableByteChannel channel = handle.newByteChannel(temporary,
                        Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS))) {
                    OutputStream output = new DigestOutputStream(Channels.newOutputStream(channel), digest);
                    writer.write(output);
                    output.flush();
                    if (channel instanceof FileChannel file) file.force(true);
                }
                handle.move(temporary, handle, name);
                return new Artifact(directory.resolve(name), HexFormat.of().formatHex(digest.digest()));
            } finally {
                try { handle.deleteFile(temporary); } catch (java.nio.file.NoSuchFileException ignored) { }
            }
        });
    }

    private static <T> T withDirectory(Path path, DirectoryOperation<T> operation) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        List<SecureDirectoryStream<Path>> handles = new ArrayList<>();
        try {
            DirectoryStream<Path> opened = Files.newDirectoryStream(absolute.getRoot());
            if (!(opened instanceof SecureDirectoryStream<Path> current)) {
                opened.close();
                throw new IOException("PDF extraction requires secure directory streams; refusing unsafe filesystem fallback");
            }
            handles.add(current);
            for (Path segment : absolute) {
                BasicFileAttributes attributes = current.getFileAttributeView(segment,
                        BasicFileAttributeView.class, LinkOption.NOFOLLOW_LINKS).readAttributes();
                if (!attributes.isDirectory()) throw new IllegalArgumentException("PDF paths require non-symlink directories");
                current = current.newDirectoryStream(segment, LinkOption.NOFOLLOW_LINKS);
                handles.add(current);
            }
            return operation.run(current);
        } finally {
            for (int i = handles.size() - 1; i >= 0; i--) handles.get(i).close();
        }
    }

    private static MessageDigest digest() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }

    private static int integer(Object value, String name) {
        double number = number(value, name);
        if (number != Math.rint(number) || number < Integer.MIN_VALUE || number > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(name + " must be an integer");
        }
        return (int) number;
    }

    private static double number(Object value, String name) {
        if (!(value instanceof Number number) || !Double.isFinite(number.doubleValue())) {
            throw new IllegalArgumentException(name + " must be a finite number");
        }
        return number.doubleValue();
    }

    private static void pixels(double width, double height) {
        if (!Double.isFinite(width * height) || width <= 0 || height <= 0 || width > 16384 || height > 16384
                || width * height > MAX_PIXELS) {
            throw new IllegalArgumentException("PDF image/render exceeds 16 million pixel limit");
        }
    }

    private static final class TextLimitReached extends IOException {}

    private static final class LimitedWriter extends Writer {
        private final int maximum;
        private final StringBuilder value = new StringBuilder();
        private boolean truncated;
        private LimitedWriter(int maximum) { this.maximum = maximum; }
        @Override public void write(char[] chars, int offset, int length) throws IOException {
            int remaining = maximum - value.length();
            value.append(chars, offset, Math.min(length, remaining));
            if (length > remaining) {
                truncated = true;
                throw new TextLimitReached();
            }
        }
        @Override public void flush() {}
        @Override public void close() {}
    }
}
