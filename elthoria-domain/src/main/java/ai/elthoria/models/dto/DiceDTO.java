package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.BonusDice;
import ai.elthoria.models.Dice;

import javax.persistence.CascadeType;
import javax.persistence.OneToMany;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DiceDTO {
    private long id;
    private int number;
    private Dice.DiceType type;
    private List<BonusDiceDTO> bonusDice = new ArrayList<>();

    public Dice mapToEntity() {
        return mapToEntity(true);
    }


    public Dice mapToEntity(boolean includeIds) {
        return Dice.builder()
                .diceId(includeIds ? this.id : 0)
                .number(this.number)
                .type(this.type)
                .bonusDice(this.bonusDice != null ?
                        this.bonusDice.stream().map(bd -> bd.mapToEntity(includeIds)).collect(Collectors.toList())
                         : new ArrayList<>())
                .build();
    }

    public void updateFromEntity(Dice entity) {
        this.id = entity.getDiceId();
        this.number = entity.getNumber();
        this.type = entity.getType();
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static DiceDTO fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Dice value cannot be null or empty");
        }

        value = value.toLowerCase().trim();
        String[] parts = value.split("d");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid dice format. Expected format: NdM (e.g., 1d10)");
        }

        try {
            int number = Integer.parseInt(parts[0]);
            Dice.DiceType type = Dice.DiceType.fromValue("d" + parts[1]);
            return DiceDTO.builder()
                    .number(number)
                    .type(type)
                    .build();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number format in dice string: " + value);
        }
    }

}

