package ai.elthoria.audit;

import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RulesAuditResultDTO {
    private Long characterId;
    private String characterName;
    private int characterLevel;
    private String characterClasses;

    @Builder.Default
    private List<AuditFinding> errors = new ArrayList<>();
    @Builder.Default
    private List<AuditFinding> warnings = new ArrayList<>();
    @Builder.Default
    private List<AuditFinding> infos = new ArrayList<>();

    private int errorCount;
    private int warningCount;
    private int infoCount;
    private boolean hasErrors;
    private boolean hasWarnings;

    private Instant auditedAt;

    public static RulesAuditResultDTO fromFindings(Long characterId, String characterName,
                                                     int characterLevel, String characterClasses,
                                                     List<AuditFinding> findings) {
        List<AuditFinding> errors = findings.stream()
                .filter(f -> f.getSeverity() == FindingSeverity.ERROR)
                .collect(Collectors.toList());
        List<AuditFinding> warnings = findings.stream()
                .filter(f -> f.getSeverity() == FindingSeverity.WARNING)
                .collect(Collectors.toList());
        List<AuditFinding> infos = findings.stream()
                .filter(f -> f.getSeverity() == FindingSeverity.INFO)
                .collect(Collectors.toList());

        return RulesAuditResultDTO.builder()
                .characterId(characterId)
                .characterName(characterName)
                .characterLevel(characterLevel)
                .characterClasses(characterClasses)
                .errors(errors)
                .warnings(warnings)
                .infos(infos)
                .errorCount(errors.size())
                .warningCount(warnings.size())
                .infoCount(infos.size())
                .hasErrors(!errors.isEmpty())
                .hasWarnings(!warnings.isEmpty())
                .auditedAt(Instant.now())
                .build();
    }
}
