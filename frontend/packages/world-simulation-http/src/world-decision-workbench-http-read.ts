import { defer, Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import {
  captureWorldDecisionWorkbenchScope, readWorldSimulationDecisionWorkbench, WorldDecisionWorkbenchReadError
} from '@elthoria/world-simulation-api/reasoning-api';
import type {
  WorldDecisionWorkbenchReadPort, WorldSimulationDecisionWorkbench, WorldSimulationInspectionScope
} from '@elthoria/world-simulation-api/reasoning-api';
import { WorldSimulationHttpError } from './world-simulation-http';
import type { WorldSimulationHttpSourceOptions, WorldSimulationHttpTransport } from './world-simulation-http';

export type WorldDecisionWorkbenchHttpReadSourceOptions = Pick<WorldSimulationHttpSourceOptions, 'baseUrl'> & {
  readonly transport: Pick<WorldSimulationHttpTransport, 'get'>;
};

export class WorldDecisionWorkbenchHttpReadSource implements WorldDecisionWorkbenchReadPort {
  readonly #baseUrl: string;
  readonly #transport: Pick<WorldSimulationHttpTransport, 'get'>;
  constructor(options: WorldDecisionWorkbenchHttpReadSourceOptions) {
    this.#baseUrl = options.baseUrl.trim().replace(/\/+$/, '');
    if (!this.#baseUrl) throw new Error('World-simulation HTTP sources require a non-empty baseUrl.');
    this.#transport = options.transport;
  }

  read(scope: WorldSimulationInspectionScope): Observable<WorldSimulationDecisionWorkbench> {
    try {
      const captured = captureWorldDecisionWorkbenchScope(scope);
      const url = this.#baseUrl + '/' + captured.simulationId + '/decision-workbench?campaignId=' + captured.campaignId;
      return defer(() => this.#transport.get<unknown>(url)).pipe(
        map(value => readWorldSimulationDecisionWorkbench(value, captured)),
        catchError(error => throwError(() => error instanceof WorldDecisionWorkbenchReadError
          ? error : new WorldSimulationHttpError('decision-workbench',
            new WorldDecisionWorkbenchReadError('TRANSPORT_ERROR'))))
      );
    } catch {
      return throwError(() => new WorldDecisionWorkbenchReadError('INVALID_SCOPE'));
    }
  }
}
