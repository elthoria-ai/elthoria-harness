package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DeadlineState {

    private String id;

    /** Agent or faction id that owns the deadline. */
    private String ownerId;

    private String targetId;

    @Builder.Default
    private int originalDeadlineWeek = 0;

    @Builder.Default
    private int currentDeadlineWeek = 0;

    @Builder.Default
    private double pressure = 0.3;

    @Builder.Default
    private double flexibility = 0.3;

    @Builder.Default
    private double visibility = 0.5;

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    private Integer lastChangedWeek;
}
