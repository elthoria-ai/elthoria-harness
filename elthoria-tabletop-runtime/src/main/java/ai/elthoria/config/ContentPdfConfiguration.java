package ai.elthoria.config;

import ai.elthoria.services.content.PdfDocumentService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Host registration for the optional, Spring-independent PDF harness module. */
@Configuration(proxyBeanMethods = false)
public class ContentPdfConfiguration {

    @Bean
    public PdfDocumentService pdfDocumentService() {
        return new PdfDocumentService();
    }
}
