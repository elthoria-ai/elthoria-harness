import { ScenePlayerViewModel } from './scene-player-contracts.model';

export interface ScenePlayerStatePersistence {
  /**
   * Restores the last host-owned player snapshot before the first state event.
   * Returning undefined keeps the default initial player state.
   */
  load(): ScenePlayerViewModel | undefined;

  /**
   * Receives every accepted player state update.
   * Hosts can persist synchronously to memory, browser storage, or a development backend.
   */
  save(viewModel: ScenePlayerViewModel): void;
}
