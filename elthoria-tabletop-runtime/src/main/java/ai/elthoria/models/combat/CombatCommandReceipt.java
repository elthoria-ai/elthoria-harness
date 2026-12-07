package ai.elthoria.models.combat;

import ai.elthoria.models.initiative.InitiativeTracker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.ForeignKey;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.JoinColumn;
import javax.persistence.Lob;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/**
 * Durable command ledger, not an authoritative combat snapshot.
 * Receipts retain the original committed response for replay and live until their tracker is deleted.
 */
@Entity
@Table(name = "combat_command_receipts",
        uniqueConstraints = @UniqueConstraint(name = "uk_combat_receipt_tracker_command",
                columnNames = {"tracker_id", "command_key"}),
        indexes = @Index(name = "idx_combat_receipt_tracker_turn",
                columnList = "tracker_id, turn_key, id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CombatCommandReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tracker_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_combat_receipt_tracker"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private InitiativeTracker tracker;

    @Column(name = "command_key", nullable = false, length = 128)
    private String commandKey;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Column(name = "turn_key", nullable = false, length = 200)
    private String turnKey;

    /** Spent action enum name; null for END_TURN commands. */
    @Column(name = "action_type", length = 32)
    private String actionType;

    /** Original committed command result, never regenerated from current combat state. */
    @Lob
    @Column(name = "result_json", nullable = false)
    private String resultJson;
}
