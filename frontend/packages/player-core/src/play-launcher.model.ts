export const PLAY_LAUNCH_TARGET_SCHEMA_VERSION = 1 as const;

export interface PlayLaunchTarget {
  schemaVersion: typeof PLAY_LAUNCH_TARGET_SCHEMA_VERSION;
  simulationId: number;
  gameId: number;
  name: string;
  simulationStatus: string;
}

export type PlayLauncherStatus =
  | 'idle'
  | 'loading'
  | 'ready'
  | 'not-found'
  | 'error';

export interface PlayLauncherState {
  gameId: number | null;
  status: PlayLauncherStatus;
  target: PlayLaunchTarget | null;
  error?: string;
}

export interface PlayLauncherEffect {
  kind: 'open-world';
  target: PlayLaunchTarget;
}

export function createInitialPlayLauncherState(): PlayLauncherState {
  return {
    gameId: null,
    status: 'idle',
    target: null
  };
}

export function parsePlayLauncherGameId(value: string | null | undefined): number | null {
  const normalized = value?.trim();
  if (!normalized || !/^[0-9]+$/.test(normalized)) {
    return null;
  }
  const gameId = Number(normalized);
  return Number.isSafeInteger(gameId) && gameId > 0 ? gameId : null;
}
