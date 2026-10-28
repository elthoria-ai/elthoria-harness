package ai.elthoria.models;

import ai.elthoria.models.dto.SpellSlotUsageDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.Map;
import java.util.HashMap;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "spell_slot_usage")
public class SpellSlotUsage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne
    @JoinColumn(name = "character_id")
    private RPGCharacter character;

    @ManyToOne
    @JoinColumn(name = "spellbook_id")
    private SpellBook spellBook;

    @ElementCollection
    @CollectionTable(name = "spell_slot_usage_slots",
            joinColumns = @JoinColumn(name = "spell_slot_usage_id"))
    @MapKeyColumn(name = "spell_level")
    @Column(name = "used_slots")
    private Map<Integer, Integer> usedSlots = new HashMap<>();

    public SpellSlotUsageDTO mapToDTO(boolean includeIds) {
        return SpellSlotUsageDTO.builder()
                .id(includeIds ? this.id : 0)
                .spellBook(this.spellBook != null ? this.spellBook.mapToDTO(includeIds) : null)
                .usedSlots(this.usedSlots)
                .build();
    }
}