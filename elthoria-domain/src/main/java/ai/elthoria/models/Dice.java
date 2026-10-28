package ai.elthoria.models;

import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import lombok.*;
import ai.elthoria.models.dto.DiceDTO;

import javax.persistence.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@NoArgsConstructor
@AllArgsConstructor
@JsonDeserialize(using = Dice.DiceDeserializer.class)
@JsonSerialize(using = Dice.DiceSerializer.class)
@Entity
@Builder
@ToString(exclude = "bonusDice")  // Prevent circular reference issues
@EqualsAndHashCode(exclude = "bonusDice")
@Data
public class Dice {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dice_id")
    private long diceId;  //

    @Column(name = "number")
    private int number;

    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private DiceType type;


    @OneToMany(mappedBy = "dice", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BonusDice> bonusDice = new ArrayList<>();


    public Dice(int number, DiceType type) {
        this.number = number;
        this.type = type;
        this.bonusDice = new ArrayList<>();
    }

    public void addBonusDice(BonusDice bonusDice) {
        this.bonusDice.add(bonusDice);
        bonusDice.setDice(this);
    }

    public void removeBonusDice(BonusDice bonusDice) {
        this.bonusDice.remove(bonusDice);
        bonusDice.setDice(null);
    }

    public enum DiceType {
        D3(3),D4(4), D6(6), D8(8), D10(10), D12(12), D20(20);

        private final int sides;

        DiceType(int sides) {
            this.sides = sides;
        }

        public int getSides() {
            return sides;
        }

        @JsonValue
        public String toValue() {
            return name().toLowerCase();
        }

        @JsonCreator
        public static DiceType fromValue(String value) {
            if (value.startsWith("d")) {
                value = value.substring(1);
            }
            for (DiceType type : values()) {
                if (type.toValue().equals("d" + value) || type.name().equalsIgnoreCase(value)) {
                    return type;
                }
            }
            throw new IllegalArgumentException("Invalid dice type: " + value);
        }
    }

    public static class DiceDeserializer extends JsonDeserializer<Dice> {
        @Override
        public Dice deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String value = p.getValueAsString();
            // Handle null/empty gracefully for data migration compatibility
            if (value == null || value.trim().isEmpty()) {
                return null;
            }
            return fromString(value);
        }
    }

    public static class DiceSerializer extends JsonSerializer<Dice> {
        @Override
        public void serialize(Dice dice, JsonGenerator gen, SerializerProvider provider) throws IOException {
            if (dice == null || dice.getType() == null) {
                gen.writeNull();
            } else {
                gen.writeString(dice.getNumber() + "d" + dice.getType().getSides());
            }
        }
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static Dice fromString(String value) {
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
            DiceType type = DiceType.fromValue("d" + parts[1]);
            return new Dice(number, type);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number format in dice string: " + value);
        }
    }

    public int getMinValue() {
        return number;
    }

    public int getMaxValue() {
        return number * type.getSides();
    }

    public int roll() {
        Random random = new Random();
        int total = 0;
        for (int i = 0; i < number; i++) {
            total += random.nextInt(type.getSides()) + 1;
        }
        return total;
    }

    @Override
    public String toString() {
        return number + type.toValue();
    }



    public void updateFromDTO(DiceDTO dto) {
        this.number = dto.getNumber();
        this.type = dto.getType();
    }

    public DiceDTO mapToDTO() {
        return mapToDTO(true);
    }

    public DiceDTO mapToDTO(boolean includeIds) {
        DiceDTO.DiceDTOBuilder builder = DiceDTO.builder()
                .number(this.number)
                .type(this.type);

        if (includeIds) {
            builder.id(this.diceId);
        }

        return builder.build();
    }
}