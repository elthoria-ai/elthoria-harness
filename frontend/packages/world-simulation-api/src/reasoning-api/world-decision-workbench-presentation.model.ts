import type { WorldSimulationDecisionWorkbench } from '../contracts/world-decision-workbench.model';
import type { WorldSimulationInspectionScope } from './world-narrative-candidate-read';
import { captureWorldDecisionWorkbenchScope } from './world-decision-workbench-read';

export type WorldDecisionWorkbenchStatus = 'idle' | 'loading' | 'ready' | 'error';
export type WorldDecisionWorkbenchView = 'choices' | 'consequences' | 'outlook';
export type WorldDecisionChoiceFilter = 'all' | 'direct' | 'leads' | 'priority';

export interface WorldDecisionWorkbenchWorkflowState {
  readonly scope: WorldSimulationInspectionScope | null;
  readonly simulationId: number | null;
  readonly status: WorldDecisionWorkbenchStatus;
  readonly workbench?: WorldSimulationDecisionWorkbench;
  readonly error?: string;
}

export interface WorldDecisionActionIntent {
  readonly choiceId: string; readonly label: string; readonly actionId: string; readonly targetId: string | null;
  readonly branchKey?: string; readonly sourceEventIds?: readonly string[];
  readonly sourcePressurePacketIds?: readonly string[]; readonly sourceSituationIds?: readonly string[];
}

export function createInitialWorldDecisionWorkbenchWorkflowState(
  scope: WorldSimulationInspectionScope | null = null
): WorldDecisionWorkbenchWorkflowState {
  let captured: WorldSimulationInspectionScope | null = null;
  if (scope !== null) {
    try { captured = captureWorldDecisionWorkbenchScope(scope); } catch { /* Fail closed. */ }
  }
  return Object.freeze({ scope: captured, simulationId: captured?.simulationId ?? null, status: 'idle' });
}
