package ai.elthoria.application.adapter;

import ai.elthoria.application.port.InteractiveMcpPort;
import ai.elthoria.contracts.integration.InteractiveMcpPlanRequest;
import ai.elthoria.contracts.integration.InteractiveMcpPlanResponse;
import ai.elthoria.contracts.integration.InteractiveMcpPlanStep;
import ai.elthoria.services.agent.InteractiveMcpService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that maps the legacy interactive MCP planner into
 * versioned application contracts.
 */
@Service
@RequiredArgsConstructor
public class InteractiveMcpAdapter implements InteractiveMcpPort {

    private final InteractiveMcpService interactiveMcpService;

    @Override
    public InteractiveMcpPlanResponse generatePlan(InteractiveMcpPlanRequest request) {
        InteractiveMcpService.PlanRequest legacyRequest = new InteractiveMcpService.PlanRequest();
        legacyRequest.setGoal(request.goal());
        legacyRequest.setCampaignId(request.campaignId());
        legacyRequest.setContext(request.context());

        return toContract(interactiveMcpService.generatePlan(legacyRequest));
    }

    @Override
    public String getInteractiveMcpSystemPrompt() {
        return interactiveMcpService.getInteractiveMcpSystemPrompt();
    }

    private InteractiveMcpPlanResponse toContract(InteractiveMcpService.PlanResponse response) {
        if (response == null) {
            return null;
        }

        List<InteractiveMcpPlanStep> steps = response.getSteps() == null
                ? List.of()
                : response.getSteps().stream().map(this::toContract).toList();
        return new InteractiveMcpPlanResponse(
                response.isSuccess(),
                response.getMessage(),
                steps,
                response.getPlanId()
        );
    }

    private InteractiveMcpPlanStep toContract(InteractiveMcpService.PlanStep step) {
        return new InteractiveMcpPlanStep(
                step.getId(),
                step.getToolName(),
                step.getToolDescription(),
                step.getCategory(),
                step.getParameters(),
                step.getExpectedResult(),
                step.getAffectedEntities(),
                step.isCanUndo(),
                step.getUndoDescription(),
                step.getStatus(),
                step.getResult(),
                step.getError()
        );
    }
}
