import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';

import type {
  WorldSimulationCommandSource,
  WorldSimulationAdvanceCommand,
  WorldSimulationAdvanceResult,
  WorldSimulationCommandSummary,
  WorldSimulationCreateCommand,
  WorldSimulationDeleteResult,
  WorldSimulationSetPrimaryCommand
} from '@elthoria/world-simulation-api/command-api';
import type {
  WorldSimulationLatestWeek,
  WorldSimulationSessionReadSource,
  WorldSimulationOverviewReadSource,
  WorldSimSummary
} from '@elthoria/world-simulation-api/read-api';
import type { WorldSimulationOverview } from '@elthoria/world-simulation-api/contracts';

export const ELTHORIA_WORLD_SIMULATION_HTTP_VERSION = '1.0.0' as const;

export interface WorldSimulationHttpTransport {
  get<T>(url: string): Observable<T>;
  post<T>(url: string, body: unknown): Observable<T>;
  delete<T>(url: string): Observable<T>;
}

export interface WorldSimulationHttpSourceOptions {
  readonly baseUrl: string;
  readonly transport: WorldSimulationHttpTransport;
}

export class WorldSimulationHttpError extends Error {
  override readonly cause: unknown;

  constructor(readonly operation: string, cause: unknown) {
    const message = cause instanceof Error ? cause.message : String(cause);
    super('World-simulation HTTP ' + operation + ' failed: ' + message);
    this.name = 'WorldSimulationHttpError';
    this.cause = cause;
  }
}

export class WorldSimulationHttpReadSource
  implements WorldSimulationSessionReadSource, WorldSimulationOverviewReadSource {
  readonly #baseUrl: string;
  readonly #transport: WorldSimulationHttpTransport;

  constructor(options: WorldSimulationHttpSourceOptions) {
    this.#baseUrl = normalizeBaseUrl(options.baseUrl);
    this.#transport = options.transport;
  }

  list(gameId: number): Observable<readonly WorldSimSummary[]> {
    return this.request('list', () => this.#transport.get<readonly WorldSimSummary[]>(this.url('/games/' + gameId)));
  }

  summary(simulationId: number): Observable<WorldSimSummary> {
    return this.request('summary', () => this.#transport.get<WorldSimSummary>(this.url('/' + simulationId)));
  }

  read(simulationId: number): Observable<WorldSimulationOverview> {
    return this.request('overview', () => this.#transport.get<WorldSimulationOverview>(this.url('/' + simulationId + '/overview')));
  }

  overview(simulationId: number): Observable<WorldSimulationOverview> {
    return this.read(simulationId);
  }

  latestWeek(simulationId: number): Observable<WorldSimulationLatestWeek | null> {
    return this.request('latest-week', () => this.#transport.get<WorldSimulationLatestWeek>(
      this.url('/' + simulationId + '/latest-week')
    ).pipe(map(latestWeek => latestWeek.week === null ? null : latestWeek)));
  }

  private request<T>(operation: string, source: () => Observable<T>): Observable<T> {
    try {
      return source().pipe(catchError(error => throwError(() => toHttpError(operation, error))));
    } catch (error) {
      return throwError(() => toHttpError(operation, error));
    }
  }

  private url(path: string): string { return this.#baseUrl + path; }
}

export class WorldSimulationHttpCommandSource implements WorldSimulationCommandSource {
  readonly #baseUrl: string;
  readonly #transport: WorldSimulationHttpTransport;

  constructor(options: WorldSimulationHttpSourceOptions) {
    this.#baseUrl = normalizeBaseUrl(options.baseUrl);
    this.#transport = options.transport;
  }

  create(gameId: number, command: WorldSimulationCreateCommand): Observable<WorldSimulationCommandSummary> {
    return this.request('create', () => this.#transport.post<WorldSimulationCommandSummary>(this.url('/commands/v1/games/' + gameId), command));
  }

  advance(simulationId: number, command: WorldSimulationAdvanceCommand): Observable<WorldSimulationAdvanceResult> {
    return this.request('advance', () => this.#transport.post<WorldSimulationAdvanceResult>(this.url('/commands/v1/' + simulationId + '/advance'), command));
  }

  setPrimary(simulationId: number, command: WorldSimulationSetPrimaryCommand): Observable<WorldSimulationCommandSummary> {
    return this.request('set-primary', () => this.#transport.post<WorldSimulationCommandSummary>(this.url('/commands/v1/' + simulationId + '/primary'), command));
  }

  delete(simulationId: number): Observable<WorldSimulationDeleteResult> {
    return this.request('delete', () => this.#transport.delete<WorldSimulationDeleteResult>(this.url('/commands/v1/' + simulationId)));
  }

  private request<T>(operation: string, source: () => Observable<T>): Observable<T> {
    try {
      return source().pipe(catchError(error => throwError(() => toHttpError(operation, error))));
    } catch (error) {
      return throwError(() => toHttpError(operation, error));
    }
  }

  private url(path: string): string { return this.#baseUrl + path; }
}

function normalizeBaseUrl(baseUrl: string): string {
  const normalized = baseUrl.trim().replace(/\/+$/, '');
  if (!normalized) throw new Error('World-simulation HTTP sources require a non-empty baseUrl.');
  return normalized;
}

function toHttpError(operation: string, cause: unknown): WorldSimulationHttpError {
  return cause instanceof WorldSimulationHttpError ? cause : new WorldSimulationHttpError(operation, cause);
}
