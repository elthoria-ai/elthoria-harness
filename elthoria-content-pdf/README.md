# Elthoria Content PDF

An optional harness module for deterministic PDF inspection, embedded-image stream
retention, and rendered crops. Add `org.example:elthoria-content-pdf` explicitly
only when a host needs PDF support; it brings Apache PDFBox **3.0.6** and its
transitive dependencies. The module has no game, JPA, or Spring runtime dependency
and never invokes a model. JUnit is test-scoped only.

The public class remains `ai.elthoria.services.content.PdfDocumentService` for
compatibility with existing callers. Construct it with `new PdfDocumentService()`;
`pageCount`, `inspect`, and `extract` retain their existing signatures and behavior.
The legacy package name does not imply a dependency on the game application.

## Host registration

There is no Spring component stereotype or auto-configuration in this module.
A Spring host registers the service itself, for example:

```java
@Configuration(proxyBeanMethods = false)
public class ContentPdfConfiguration {
    @Bean
    public PdfDocumentService pdfDocumentService() {
        return new PdfDocumentService();
    }
}
```

The game provides this configuration in `ai.elthoria.config`, under its existing
`ai.elthoria` component scan. Its bean name remains `pdfDocumentService`, so
constructor injection and direct construction in game tests need no changes.
Other hosts may use any lifecycle/container they choose.

## Safety and tests

The original bounded parsing/rendering, untrusted-text reporting, source and
artifact hashing, symlink rejection, and secure artifact writes are unchanged.
Hosts must supply an existing non-symlink artifact directory on a filesystem
supporting `SecureDirectoryStream`; there is deliberately no unsafe fallback.

`PdfDocumentServiceTest` retains the focused bounds, rotated crops, embedded
streams, artifact hashes, oversized/cyclic image masks, inline raster, and source
and output symlink regressions. It generates its PDF/image fixtures in temporary
directories, so no game fixtures or external test resources are required.
