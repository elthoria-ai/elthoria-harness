package ai.elthoria.models.initiative;

import javax.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import ai.elthoria.models.npc.NPCEncounter;
import ai.elthoria.models.dto.InitiativeTrackerDTO;
import ai.elthoria.models.dto.InitiativeEntryDTO;
import java.util.List;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.time.LocalDateTime;

@Entity
@Table(name = "initiative_tracker")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiativeTracker {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @OneToOne
    @JoinColumn(name = "encounter_id")
    private NPCEncounter encounter;

    /**
     * Owning campaign. Null is retained only for legacy browser-session trackers;
     * campaign-scoped APIs and MCP tools never expose or mutate null-owned rows.
     */
    @Column(name = "game_id")
    private Long gameId;
    
    @Column(name = "current_turn")
    private int currentTurn;
    
    @Column(name = "round_number")
    @Builder.Default
    private int roundNumber = 1;
    
    @Column(name = "is_active")
    @Builder.Default
    private boolean isActive = true;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "tracker", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("totalInitiative DESC, id ASC")
    @JsonManagedReference
    @Builder.Default
    private List<InitiativeEntry> entries = new ArrayList<>();

    /** Persisted effect high-water mark; rewinding initiative must not age effects twice. */
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "effects_processed_through_round")
    private Integer effectsProcessedThroughRound;

    /** Preserve the original public constructor without exposing internal effect bookkeeping. */
    public InitiativeTracker(Long id, NPCEncounter encounter, Long gameId, int currentTurn,
                             int roundNumber, boolean isActive, LocalDateTime createdAt,
                             LocalDateTime updatedAt, List<InitiativeEntry> entries) {
        this(id, encounter, gameId, currentTurn, roundNumber, isActive, createdAt, updatedAt, entries, null);
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (entries == null) {
            entries = new ArrayList<>();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void advanceTurn() {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        
        currentTurn++;
        if (currentTurn >= entries.size()) {
            currentTurn = 0;
            roundNumber++;
        }
        
        // Handle multiple turns per character
        InitiativeEntry currentEntry = entries.get(currentTurn);
        if (currentEntry.getTurnNumber() >= currentEntry.getTotalTurns()) {
            currentEntry.setTurnNumber(1);
        } else {
            currentEntry.setTurnNumber(currentEntry.getTurnNumber() + 1);
        }
    }

    public void previousTurn() {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        
        currentTurn--;
        if (currentTurn < 0) {
            currentTurn = entries.size() - 1;
            if (roundNumber > 1) {
                roundNumber--;
            }
        }
        
        // Handle multiple turns per character
        InitiativeEntry currentEntry = entries.get(currentTurn);
        if (currentEntry.getTurnNumber() <= 1) {
            currentEntry.setTurnNumber(currentEntry.getTotalTurns());
        } else {
            currentEntry.setTurnNumber(currentEntry.getTurnNumber() - 1);
        }
    }

    public void addEntry(InitiativeEntry entry) {
        if (entries == null) {
            entries = new ArrayList<>();
        }
        entries.add(entry);
        entry.setTracker(this);
    }

    public void removeEntry(InitiativeEntry entry) {
        if (entries != null) {
            entries.remove(entry);
            entry.setTracker(null);
        }
    }



    public InitiativeTrackerDTO mapToDTO() {
        return mapToDTO(true);
    }

    public InitiativeTrackerDTO mapToDTO(boolean includeIds) {
        InitiativeTrackerDTO dto = InitiativeTrackerDTO.builder()
                .id(includeIds ? this.id : 0)
                .gameId(this.gameId)
                .currentTurn(this.currentTurn)
                .roundNumber(this.roundNumber)
                .isActive(this.isActive)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .encounter(this.encounter != null ? this.encounter.mapToDTO() : null)
                .build();

        if (this.entries != null) {
            List<InitiativeEntryDTO> entryDTOs = this.entries.stream()
                    .map(entry -> {
                        InitiativeEntryDTO entryDTO = entry.mapToDTO();
                        entryDTO.setTracker(dto);
                        return entryDTO;
                    })
                    .collect(Collectors.toList());
            dto.setEntries(entryDTOs);
        }

        return dto;
    }
}