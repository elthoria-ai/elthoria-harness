package ai.elthoria.audit;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditFinding {
    private FindingSeverity severity;
    private FindingCategory category;
    private String code;
    private String message;
    private String detail;

    private boolean repairAvailable;
    private String repairDescription;

    private Long subjectId;
    private String subjectName;

    public static AuditFinding error(FindingCategory category, String code, String message, String detail) {
        return AuditFinding.builder()
                .severity(FindingSeverity.ERROR)
                .category(category)
                .code(code)
                .message(message)
                .detail(detail)
                .build();
    }

    public static AuditFinding warning(FindingCategory category, String code, String message, String detail) {
        return AuditFinding.builder()
                .severity(FindingSeverity.WARNING)
                .category(category)
                .code(code)
                .message(message)
                .detail(detail)
                .build();
    }

    public static AuditFinding info(FindingCategory category, String code, String message, String detail) {
        return AuditFinding.builder()
                .severity(FindingSeverity.INFO)
                .category(category)
                .code(code)
                .message(message)
                .detail(detail)
                .build();
    }
}
