import { defer, Observable, throwError } from 'rxjs';
import { WORLD_REASONING_MAX_MCP_TEXT_CHARS } from './reasoning-size-budget';
import { catchError, map } from 'rxjs/operators';
import type { WorldSimulationDecisionWorkbench } from '../contracts/world-decision-workbench.model';
import type { WorldReasoningMcpTransport } from './world-narrative-candidate-mcp-read';
import type { WorldSimulationInspectionScope } from './world-narrative-candidate-read';
import {
  captureWorldDecisionWorkbenchScope, readWorldSimulationDecisionWorkbench, WorldDecisionWorkbenchReadError
} from './world-decision-workbench-read';
import type { WorldDecisionWorkbenchReadPort } from './world-decision-workbench-read';

export interface WorldDecisionWorkbenchMcpReadSourceOptions { readonly transport: WorldReasoningMcpTransport; }

export class WorldDecisionWorkbenchMcpReadSource implements WorldDecisionWorkbenchReadPort {
  readonly #transport: WorldReasoningMcpTransport;
  constructor(options: WorldDecisionWorkbenchMcpReadSourceOptions) { this.#transport = options.transport; }

  read(scope: WorldSimulationInspectionScope): Observable<WorldSimulationDecisionWorkbench> {
    try {
      const captured = captureWorldDecisionWorkbenchScope(scope);
      const args = Object.freeze({ campaign_id: captured.campaignId, simulation_id: captured.simulationId });
      return defer(() => this.#transport.callTool('get_world_decisions', args)).pipe(
        map(result => readWorldSimulationDecisionWorkbench(readPayload(result), captured)),
        catchError(error => throwError(() => error instanceof WorldDecisionWorkbenchReadError
          ? error : new WorldDecisionWorkbenchReadError('TRANSPORT_ERROR')))
      );
    } catch {
      return throwError(() => new WorldDecisionWorkbenchReadError('INVALID_SCOPE'));
    }
  }
}

function readPayload(value: unknown): unknown {
  try {
    const result = record(value);
    if (result['isError'] === true) throw new WorldDecisionWorkbenchReadError('MCP_TOOL_ERROR');
    if (result['isError'] !== undefined && result['isError'] !== false) malformed();
    if (result['structuredContent'] !== undefined && result['structuredContent'] !== null) malformed();
    const content = result['content'];
    if (!Array.isArray(content) || content.length !== 1) malformed();
    const block = record(content[0]);
    if (block['type'] !== 'text' || typeof block['text'] !== 'string'
        || block['text'].length > WORLD_REASONING_MAX_MCP_TEXT_CHARS) malformed();
    return record(JSON.parse(block['text']));
  } catch (error) {
    if (error instanceof WorldDecisionWorkbenchReadError) throw error;
    return malformed();
  }
}
function record(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) malformed();
  return value as Record<string, unknown>;
}
function malformed(): never { throw new WorldDecisionWorkbenchReadError('INVALID_MCP_RESULT'); }
