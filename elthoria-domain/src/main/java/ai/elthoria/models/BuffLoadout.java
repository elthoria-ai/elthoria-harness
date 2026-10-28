package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a saved configuration of buffs that can be quickly applied to characters.
 * A buff loadout contains a list of buffs that should be enabled when the loadout is applied.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "buff_loadouts")
@EqualsAndHashCode(exclude = {"entries", "game"})
public class BuffLoadout {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    @JsonIgnore
    private Game game;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "loadout", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("loadout-entries")
    @Builder.Default
    private List<BuffLoadoutEntry> entries = new ArrayList<>();

    /**
     * Add a buff to this loadout
     */
    public void addEntry(Buff buff, int sortOrder) {
        BuffLoadoutEntry entry = BuffLoadoutEntry.builder()
                .loadout(this)
                .buff(buff)
                .sortOrder(sortOrder)
                .build();
        entries.add(entry);
    }

    /**
     * Add a buff to this loadout at the end
     */
    public void addEntry(Buff buff) {
        int nextOrder = entries.isEmpty() ? 0 : entries.stream()
                .mapToInt(BuffLoadoutEntry::getSortOrder)
                .max()
                .orElse(0) + 1;
        addEntry(buff, nextOrder);
    }

    /**
     * Remove a buff from this loadout
     */
    public void removeEntry(Buff buff) {
        entries.removeIf(entry -> entry.getBuff().getId() == buff.getId());
    }

    /**
     * Clear all entries
     */
    public void clearEntries() {
        entries.clear();
    }

    /**
     * Update the relationships for all entries
     */
    public void updateRelationships() {
        for (BuffLoadoutEntry entry : entries) {
            entry.setLoadout(this);
        }
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
