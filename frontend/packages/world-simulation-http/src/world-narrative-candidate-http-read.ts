import { defer, Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import {
  readWorldNarrativeCandidateLimit,
  readWorldNarrativeCandidateSet,
  readWorldSimulationInspectionScope,
  WorldNarrativeCandidateReadError
} from '@elthoria/world-simulation-api/reasoning-api';
import type {
  WorldNarrativeCandidateReadPort,
  WorldNarrativeCandidateSet,
  WorldSimulationInspectionScope
} from '@elthoria/world-simulation-api/reasoning-api';
import { WorldSimulationHttpError } from './world-simulation-http';
import type {
  WorldSimulationHttpSourceOptions,
  WorldSimulationHttpTransport
} from './world-simulation-http';

export type WorldNarrativeCandidateHttpReadSourceOptions =
  Pick<WorldSimulationHttpSourceOptions, 'baseUrl'> & {
    readonly transport: Pick<WorldSimulationHttpTransport, 'get'>;
  };

export class WorldNarrativeCandidateHttpReadSource implements WorldNarrativeCandidateReadPort {
  readonly #baseUrl: string;
  readonly #transport: Pick<WorldSimulationHttpTransport, 'get'>;

  constructor(options: WorldNarrativeCandidateHttpReadSourceOptions) {
    this.#baseUrl = options.baseUrl.trim().replace(/\/+$/, '');
    if (!this.#baseUrl) {
      throw new Error('World-simulation HTTP sources require a non-empty baseUrl.');
    }
    this.#transport = options.transport;
  }

  candidates(scope: WorldSimulationInspectionScope, limit = 12): Observable<WorldNarrativeCandidateSet> {
    try {
      const capturedScope = readWorldSimulationInspectionScope(scope);
      const capturedLimit = readWorldNarrativeCandidateLimit(limit);
      const url = this.#baseUrl + '/' + capturedScope.simulationId
        + '/story-candidates?campaignId=' + capturedScope.campaignId + '&limit=' + capturedLimit;
      return defer(() => this.#transport.get<unknown>(url)).pipe(
        map(value => readWorldNarrativeCandidateSet(value, capturedScope)),
        catchError(error => throwError(() => error instanceof WorldNarrativeCandidateReadError
          || error instanceof WorldSimulationHttpError
          ? error
          : new WorldSimulationHttpError('story-candidates', error)))
      );
    } catch (error) {
      return throwError(() => error instanceof WorldNarrativeCandidateReadError
        ? error
        : new WorldNarrativeCandidateReadError('INVALID_SCOPE'));
    }
  }
}
