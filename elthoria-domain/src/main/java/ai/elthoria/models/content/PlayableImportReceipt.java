package ai.elthoria.models.content;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import javax.persistence.PostLoad;
import javax.persistence.PostPersist;
import javax.persistence.Transient;
import org.springframework.data.domain.Persistable;

/** Immutable create-only catalog identity and provenance receipt; committed with the catalog row. */
@Entity
@Table(name = "playable_import_receipts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_playable_import_idempotency", columnNames = "idempotency_key")
})
public class PlayableImportReceipt implements Persistable<String> {
    @Transient
    private boolean newReceipt = true;
    @Id
    @Column(name = "identity_key", length = 64, nullable = false, updatable = false)
    private String identityKey;

    @Column(name = "idempotency_key", length = 96, nullable = false, updatable = false)
    private String idempotencyKey;

    @Column(name = "receipt_json", nullable = false, updatable = false)
    @Lob
    private String receiptJson;

    protected PlayableImportReceipt() { }

    public PlayableImportReceipt(String identityKey, String idempotencyKey, String receiptJson) {
        this.identityKey = identityKey;
        this.idempotencyKey = idempotencyKey;
        this.receiptJson = receiptJson;
    }

    // Explicit persist (not merge) makes racing create-only imports fail their unique identity
    // constraint instead of adopting an existing receipt after a second gameplay row is inserted.
    @Override public String getId() { return identityKey; }
    @Override public boolean isNew() { return newReceipt; }
    @PostLoad @PostPersist private void persisted() { newReceipt = false; }

    public String getIdentityKey() { return identityKey; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getReceiptJson() { return receiptJson; }
}
