import { Observable } from 'rxjs';

import { SimCommandResult, SimCommandSpec } from './sim-command.model';

/**
 * Host-neutral transport for deterministic world commands.
 *
 * Angular, REST, MCP, desktop, and embedded hosts can supply their own adapter.
 */
export interface SimCommandTransportPort {
  catalog(): Observable<SimCommandSpec[]>;
  run(simulationId: number, text: string): Observable<SimCommandResult>;
  whisper(simulationId: number, coordinate: string): Observable<SimCommandResult>;
}
