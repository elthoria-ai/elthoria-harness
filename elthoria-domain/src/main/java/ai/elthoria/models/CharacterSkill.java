package ai.elthoria.models;

import javax.persistence.*;

import ai.elthoria.models.dto.CharacterSkillDTO;
import lombok.*;
import org.hibernate.annotations.BatchSize;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "character_skills")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CharacterSkill implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "character_id")
    private RPGCharacter character;

    @Enumerated(EnumType.STRING)
    private SkillType skillType;

    @Column(name = "notes", length = 5000)
    private String notes;

    @Column(name = "ranks")
    private int ranks;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "character_skill_id")
    @BatchSize(size = 50)
    @Builder.Default
    private Set<UnifiedBonus> bonuses = new HashSet<>();

    public CharacterSkillDTO mapToDTO() {
        return this.mapToDTO(true);
    }

    public CharacterSkillDTO mapToDTO(boolean includeIds) {
        CharacterSkillDTO.CharacterSkillDTOBuilder builder = CharacterSkillDTO.builder()
                .character(this.character != null ? this.character.mapToDTO(includeIds) : null)
                .skillType(this.skillType)
                .notes(this.notes)
                .ranks(this.ranks);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
