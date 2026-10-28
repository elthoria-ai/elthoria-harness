package ai.elthoria.models;

import ai.elthoria.models.dto.CharacterFeatDTO;
import lombok.*;

import javax.persistence.*;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "character_feats")
@EqualsAndHashCode(exclude = {"character","feat"})
@ToString(exclude = {"character","feat"})
public class CharacterFeat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.EAGER, cascade = {CascadeType.REFRESH})
    @JoinColumn(name = "character_id")
    private RPGCharacter character;

    @ManyToOne(fetch = FetchType.EAGER, cascade = {CascadeType.REFRESH})
    @JoinColumn(name = "feat_id")
    private Feat feat;

    @Column()
    @Builder.Default
    private boolean enabled = true;

    public CharacterFeatDTO mapToDTO() {
        return mapToDTO(true);
    }

    public CharacterFeatDTO mapToDTO(boolean includeIds) {
        CharacterFeatDTO.CharacterFeatDTOBuilder builder = CharacterFeatDTO.builder()
                .feat(this.feat != null ? this.feat.mapToDTO(includeIds) : null)
                .enabled(this.enabled);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}
