import { defer, Observable, throwError } from 'rxjs';
import { WORLD_REASONING_MAX_MCP_TEXT_CHARS } from './reasoning-size-budget';
import { catchError, map } from 'rxjs/operators';
import type { WorldNarrativeCandidateSet } from '../contracts/world-narrative-candidate.model';
import {
  readWorldNarrativeCandidateLimit, readWorldNarrativeCandidateSet,
  readWorldSimulationInspectionScope, WorldNarrativeCandidateReadError
} from './world-narrative-candidate-read';
import type { WorldNarrativeCandidateReadPort, WorldSimulationInspectionScope } from './world-narrative-candidate-read';

export interface WorldReasoningMcpTransport {
  callTool(name: string, args: Readonly<Record<string, unknown>>): Observable<unknown>;
}
export interface WorldNarrativeCandidateMcpReadSourceOptions { readonly transport: WorldReasoningMcpTransport; }

export class WorldNarrativeCandidateMcpReadSource implements WorldNarrativeCandidateReadPort {
  readonly #transport: WorldReasoningMcpTransport;
  constructor(options: WorldNarrativeCandidateMcpReadSourceOptions) { this.#transport = options.transport; }

  candidates(scope: WorldSimulationInspectionScope, limit = 12): Observable<WorldNarrativeCandidateSet> {
    try {
      const capturedScope = readWorldSimulationInspectionScope(scope);
      const args = Object.freeze({
        campaign_id: capturedScope.campaignId, simulation_id: capturedScope.simulationId,
        limit: readWorldNarrativeCandidateLimit(limit)
      });
      return defer(() => this.#transport.callTool('get_world_story_candidates', args)).pipe(
        map(result => readWorldNarrativeCandidateSet(readPayload(result), capturedScope)),
        catchError(error => throwError(() => error instanceof WorldNarrativeCandidateReadError
          ? error : new WorldNarrativeCandidateReadError('TRANSPORT_ERROR')))
      );
    } catch (error) {
      return throwError(() => error instanceof WorldNarrativeCandidateReadError
        ? error : new WorldNarrativeCandidateReadError('INVALID_SCOPE'));
    }
  }
}

function readPayload(value: unknown): unknown {
  const result = record(value);
  if (result['isError'] === true) throw new WorldNarrativeCandidateReadError('MCP_TOOL_ERROR');
  if (result['isError'] !== undefined && result['isError'] !== false) malformed();
  if (result['structuredContent'] !== undefined && result['structuredContent'] !== null) malformed();
  const content = result['content'];
  if (!Array.isArray(content) || content.length !== 1) malformed();
  const block = record(content[0]);
  if (block['type'] !== 'text' || typeof block['text'] !== 'string'
      || block['text'].length > WORLD_REASONING_MAX_MCP_TEXT_CHARS) malformed();
  let payload: Record<string, unknown>;
  try { payload = record(JSON.parse(block['text'])); } catch { return malformed(); }
  if (!Object.prototype.hasOwnProperty.call(payload, 'candidateSet')) malformed();
  return payload['candidateSet'];
}
function record(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) malformed();
  return value as Record<string, unknown>;
}
function malformed(): never { throw new WorldNarrativeCandidateReadError('INVALID_MCP_RESULT'); }
