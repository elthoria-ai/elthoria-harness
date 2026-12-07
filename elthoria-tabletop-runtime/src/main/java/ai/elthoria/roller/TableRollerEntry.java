package ai.elthoria.roller;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "table_roller_entries")
public class TableRollerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private int weight;

    @Column(name = "entry_value")
    private String entryValue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "table_roller_id")
    @JsonBackReference
    private TableRoller tableRoller;
}
