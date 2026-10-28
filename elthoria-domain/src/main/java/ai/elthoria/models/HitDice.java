package ai.elthoria.models;

import ai.elthoria.models.dto.HitDiceDTO;
import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.Objects;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "hit_dice")
public class HitDice {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stat_block_id")
    private StatBlock statBlock;

    @Column(name = "amount")
    private int amount;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "dice_id")
    private Dice dice;

    public static HitDice mapToEntity(HitDiceDTO dto) {
        if (dto == null) {
            return null;
        }
        
        return HitDice.builder()
                .id(dto.getId())
                .amount(dto.getAmount())
                .dice(dto.getDice() != null ? dto.getDice().mapToEntity() : null)
                .build();
    }

    public HitDiceDTO mapToDTO() {
        return mapToDTO(false);
    }

    public HitDiceDTO mapToDTO(boolean includeIds) {
        HitDiceDTO.HitDiceDTOBuilder builder = HitDiceDTO.builder()
                .amount(this.amount)
                .dice(this.dice != null ? this.dice.mapToDTO(includeIds) : null);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HitDice hitDice = (HitDice) o;
        return amount == hitDice.amount && Objects.equals(id, hitDice.id) && Objects.equals(dice, hitDice.dice);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, amount, dice);
    }

    @Override
    public String toString() {
        return "HitDice{" +
                "id=" + id +
                ", amount=" + amount +
                ", dice=" + dice +
                '}';
    }
}