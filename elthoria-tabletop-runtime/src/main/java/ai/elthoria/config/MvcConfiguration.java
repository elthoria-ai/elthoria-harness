package ai.elthoria.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.web.server.ErrorPage;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.server.ConfigurableServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.*;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.converter.support.AllEncompassingFormHttpMessageConverter;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;
import org.springframework.web.servlet.config.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Configuration
public class MvcConfiguration implements WebMvcConfigurer {

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.disable(SerializationFeature.WRITE_SELF_REFERENCES_AS_NULL);  // Change this
        mapper.enable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT);
        mapper.enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY);
        mapper.registerModule(new JavaTimeModule());
        // Write dates as ISO-8601 strings instead of arrays - required for Angular date pipe
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return mapper;
    }
    @Bean
    public CookieSerializer cookieSerializer() {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        serializer.setCookieName("CAMPAIGN-SESSION");
        serializer.setCookieMaxAge(3600); // 1 hour
        serializer.setUseSecureCookie(false); // Set to true in production
        return serializer;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // First try to serve static files
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true);
    }

    @Bean
    public WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> webServerFactoryCustomizer() {
        return factory -> factory.addErrorPages(new ErrorPage(HttpStatus.NOT_FOUND, "/index.html"));
    }

    @Override
    public void configureViewResolvers(ViewResolverRegistry registry) {
        registry.jsp();
    }



    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        // Start with a clean slate
        converters.clear();

        // Use the lenient JSON converter that bypasses Jackson's strict canDeserialize() checks.
        // The standard MappingJackson2HttpMessageConverter rejects content-type "application/json"
        // entirely when any DTO has a @JsonManagedReference/@JsonBackReference mismatch,
        // breaking all JSON POST/PUT endpoints.
        LenientJsonHttpMessageConverter jsonConverter = new LenientJsonHttpMessageConverter();
        jsonConverter.setSupportedMediaTypes(Arrays.asList(
                MediaType.APPLICATION_JSON,
                MediaType.valueOf("application/json;charset=UTF-8"),
                new MediaType("application", "*+json")
        ));
        jsonConverter.setObjectMapper(objectMapper());
        converters.add(jsonConverter);

        // Add other essential converters
        converters.add(new ByteArrayHttpMessageConverter());
        converters.add(new StringHttpMessageConverter());
        converters.add(new ResourceHttpMessageConverter());
        converters.add(new ResourceRegionHttpMessageConverter());
        converters.add(new AllEncompassingFormHttpMessageConverter());
    }

    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer
                .defaultContentType(MediaType.APPLICATION_JSON)
                .mediaType("json", MediaType.APPLICATION_JSON)
                .useRegisteredExtensionsOnly(false)
                .favorParameter(true)
                .ignoreAcceptHeader(true);
    }

    @Bean
    public MappingJackson2HttpMessageConverter jacksonMessageConverter() {
        LenientJsonHttpMessageConverter converter = new LenientJsonHttpMessageConverter();
        converter.setSupportedMediaTypes(Arrays.asList(
                new MediaType(MediaType.APPLICATION_JSON.getType(),
                        MediaType.APPLICATION_JSON.getSubtype(),
                        StandardCharsets.UTF_8),
                MediaType.APPLICATION_JSON
        ));
        converter.setObjectMapper(objectMapper());
        return converter;
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        // Remove existing JSON converters
        converters.removeIf(converter ->
                converter instanceof MappingJackson2HttpMessageConverter ||
                        converter.getSupportedMediaTypes().contains(MediaType.APPLICATION_JSON));

        // Add our custom converter first
        LenientJsonHttpMessageConverter converter = new LenientJsonHttpMessageConverter();
        converter.setSupportedMediaTypes(Arrays.asList(
                MediaType.APPLICATION_JSON,
                MediaType.valueOf("application/json;charset=UTF-8"),
                new MediaType("application", "*+json")
        ));
        converter.setObjectMapper(objectMapper());
        converters.add(0, converter);
    }
}