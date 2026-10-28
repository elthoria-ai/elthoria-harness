package ai.elthoria.models;

import ai.elthoria.models.dto.LorebookEntryDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/** A single keyed entry inside a Lorebook. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "lorebook_entries")
public class LorebookEntry {

    /** Controls where in the context this entry is injected. */
    public enum EntryPosition {
        BEFORE_CHAR,
        AFTER_CHAR_DEF,
        AFTER_CHAR,
        IN_CHAT,
        TOP_OF_CONTEXT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lorebook_id")
    private Long lorebookId;

    @Column(name = "entry_keys", length = 2000)
    private String keys;

    @Column(name = "secondary_keys", length = 2000)
    private String secondaryKeys;

    @Column(name = "content", length = 8000)
    private String content;

    @Column(name = "comment", length = 1000)
    private String comment;

    @Builder.Default
    @Column(name = "constant")
    private boolean constant = false;

    @Builder.Default
    @Column(name = "enabled")
    private boolean enabled = true;

    @Builder.Default
    @Column(name = "selective")
    private boolean selective = false;

    @Builder.Default
    @Column(name = "case_sensitive")
    private boolean caseSensitive = false;

    @Builder.Default
    @Column(name = "use_regex")
    private boolean useRegex = false;

    @Builder.Default
    @Column(name = "insertion_order")
    private int insertionOrder = 0;

    @Builder.Default
    @Column(name = "priority")
    private int priority = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "position")
    @Builder.Default
    private EntryPosition position = EntryPosition.AFTER_CHAR_DEF;

    @Builder.Default
    @Column(name = "depth")
    private int depth = 0;

    @Builder.Default
    @Column(name = "sticky")
    private int sticky = 0;

    @Builder.Default
    @Column(name = "cooldown")
    private int cooldown = 0;

    @Builder.Default
    @Column(name = "delay")
    private int delay = 0;

    @Builder.Default
    @Column(name = "probability")
    private int probability = 100;

    @Column(name = "inclusion_group", length = 255)
    private String inclusionGroup;

    @Builder.Default
    @Column(name = "group_weight")
    private int groupWeight = 1;

    @Builder.Default
    @Column(name = "last_triggered_message_index")
    private int lastTriggeredMessageIndex = -1;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public LorebookEntryDTO mapToDTO() {
        return LorebookEntryDTO.builder()
                .id(this.id)
                .lorebookId(this.lorebookId)
                .keys(this.keys)
                .secondaryKeys(this.secondaryKeys)
                .content(this.content)
                .comment(this.comment)
                .constant(this.constant)
                .enabled(this.enabled)
                .selective(this.selective)
                .caseSensitive(this.caseSensitive)
                .useRegex(this.useRegex)
                .insertionOrder(this.insertionOrder)
                .priority(this.priority)
                .position(this.position != null ? this.position.name() : EntryPosition.AFTER_CHAR_DEF.name())
                .depth(this.depth)
                .sticky(this.sticky)
                .cooldown(this.cooldown)
                .delay(this.delay)
                .probability(this.probability)
                .inclusionGroup(this.inclusionGroup)
                .groupWeight(this.groupWeight)
                .lastTriggeredMessageIndex(this.lastTriggeredMessageIndex)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .build();
    }
}
