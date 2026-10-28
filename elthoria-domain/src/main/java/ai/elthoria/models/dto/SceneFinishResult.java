package ai.elthoria.models.dto;

/** Result of a Mythic GME scene finish roll. */
public class SceneFinishResult {
    public final boolean interruptionFate;
    public final boolean investigationSuccess;
    public final InvestigationResult investigationResult;

    public SceneFinishResult(boolean interruptionFate, boolean investigationSuccess,
                              InvestigationResult investigationResult) {
        this.interruptionFate = interruptionFate;
        this.investigationSuccess = investigationSuccess;
        this.investigationResult = investigationResult;
    }
}
