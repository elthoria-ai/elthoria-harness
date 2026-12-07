package ai.elthoria.config;

import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.lang.reflect.Type;

public class LenientJsonHttpMessageConverter extends MappingJackson2HttpMessageConverter {

    private boolean isJsonMediaType(MediaType mediaType) {
        return mediaType == null || mediaType.getSubtype().contains("json");
    }

    @Override
    public boolean canRead(Class<?> clazz, MediaType mediaType) {
        return isJsonMediaType(mediaType);
    }

    /**
     * Override the 3-arg canRead that Spring's RequestResponseBodyMethodProcessor
     * actually calls. The base class checks Jackson's canDeserialize() which fails
     * on DTOs with mismatched @JsonManagedReference/@JsonBackReference annotations.
     * We skip that check and let deserialization fail at read-time with a clear error
     * instead of rejecting the content type entirely.
     */
    @Override
    public boolean canRead(Type type, Class<?> contextClass, MediaType mediaType) {
        return isJsonMediaType(mediaType);
    }

    @Override
    public boolean canWrite(Class<?> clazz, MediaType mediaType) {
        return isJsonMediaType(mediaType);
    }
}