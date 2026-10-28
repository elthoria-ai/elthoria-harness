package ai.elthoria.models;

import ai.elthoria.models.dto.ModifierDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Entity
@Table(name = "modifiers")
@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Modifier {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_setting_id")
    private DefaultSetting defaultSetting;

    @Column()
    @Enumerated(EnumType.STRING)
    private ModificationType modificationType;

    @Column()
    private int amount;

    @Column(name = "is_trait_based")
    private boolean isTraitBased;

    public static Modifier mapToEntity(ModifierDTO dto) {
        if (dto == null) return null;
        
        return Modifier.builder()
                .id(dto.getId())
                .modificationType(dto.getModificationType())
                .amount(dto.getAmount())
                .isTraitBased(dto.isTraitBased())
                .build();
        // Note: defaultSetting needs to be set separately due to the ID-only reference in DTO
    }

    public ModifierDTO mapToDTO() {
        return mapToDTO(false);
    }

    public ModifierDTO mapToDTO(boolean includeIds) {
        ModifierDTO.ModifierDTOBuilder builder = ModifierDTO.builder()
                .modificationType(this.modificationType)
                .amount(this.amount)
                .isTraitBased(this.isTraitBased)
                .defaultSettingId(this.defaultSetting != null ? this.defaultSetting.getId() : null);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DefaultSetting getDefaultSetting() {
        return defaultSetting;
    }

    public void setDefaultSetting(DefaultSetting defaultSetting) {
        this.defaultSetting = defaultSetting;
    }

    public ModificationType getModificationType() {
        return modificationType;
    }

    public void setModificationType(ModificationType modificationType) {
        this.modificationType = modificationType;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public boolean isTraitBased() {
        return isTraitBased;
    }

    public void setTraitBased(boolean traitBased) {
        isTraitBased = traitBased;
    }

    public void updateFromDTO(ModifierDTO dto) {
        this.modificationType = dto.getModificationType();
        this.amount = dto.getAmount();
        this.isTraitBased = dto.isTraitBased();
        // Note: We don't update defaultSetting here as it should be managed by the parent
        // DefaultSetting class to maintain proper bidirectional relationships
    }
}