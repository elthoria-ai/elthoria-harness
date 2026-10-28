package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class FateChartOutcome {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String question;
    private String outcome;
    private int roll; // Dice roll result
}