package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Thread;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ThreadDTO {
    private long id;
    private String name;
    private String description;
    private String status;
    @JsonBackReference("campaign-thread")

    public Thread mapToEntity() {
        return mapToEntity(true);
    }

    public Thread mapToEntity(boolean includeIds) {
        Thread.ThreadBuilder builder = Thread.builder()
                .name(this.name)
                .description(this.description)
                .status(this.status);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
