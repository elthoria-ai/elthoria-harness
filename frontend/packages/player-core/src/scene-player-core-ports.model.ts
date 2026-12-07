import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import {
  ScenePlaybackInputAction,
  SceneSessionRestoreResult,
  SceneSessionTransferState
} from './scene-player-port-contracts.model';
import { SceneMediaCue, SceneExperience } from './scene/scene-experience.model';
import { SimCommandResult } from './sim-command.model';
import type { WorldTravelPlanRequest } from '@elthoria/world-travel';

export interface ScenePlayerCommandPort {
  showScenes(scenes: SceneExperience[]): SceneExperience | undefined;
  selectScene(index: number, syncRoute?: boolean): SceneExperience | undefined;
  generateMedia(cue: SceneMediaCue): boolean;
  continueStory(): void;
  toggleSceneEventPolling(enabled: boolean): void;
  loadSceneEvents(): void;
  handleSceneCommand(result: SimCommandResult): void;
  toggleBookmark(): string | undefined;
  saveNote(note: string): string | undefined;
  setOptionalMediaEnabled(enabled: boolean): void;
  setSoundEnabled(enabled: boolean): void;
  setReducedMotion(enabled: boolean): void;
  resetMediaPreferences(): void;
  shouldRenderCue(cue: Pick<SceneMediaCue, 'optional'>): boolean;
  journalFor(scene: SceneExperience): import('@elthoria/scene-journal').SceneJournalEntry;
}

export interface ScenePlayerPlaybackPort {
  assetForCue(cue: SceneMediaCue | { assetRef?: string }): MediaAsset | undefined;
  isAudioAsset(asset: MediaAsset): boolean;
  isVideoAsset(asset: MediaAsset): boolean;
  isImageAsset(asset: MediaAsset): boolean;
  mediaPlaybackError(cue: SceneMediaCue, asset: MediaAsset): void;
  hasMediaPlaybackError(cue: SceneMediaCue, asset: MediaAsset): boolean;
  retryMedia(cue: SceneMediaCue, asset: MediaAsset): void;
  mediaShelfPlaybackError(asset: MediaAsset): void;
  hasMediaShelfPlaybackError(asset: MediaAsset): boolean;
  retryMediaShelf(asset: MediaAsset): void;
  cueKey(cue: SceneMediaCue): string;
}

export interface ScenePlayerNavigationPort {
  resolveInput(event: KeyboardEvent): ScenePlaybackInputAction | undefined;
  dispatch(action: ScenePlaybackInputAction): void;
  sceneIndexForFragment(fragment?: string): number;
  mediaAssetKeyForFragment(fragment?: string): string | undefined;
}

export interface ScenePlayerMediaDetailPort {
  open(asset: MediaAsset, syncRoute?: boolean): void;
  close(syncRoute?: boolean): void;
  hasPrevious(): boolean;
  hasNext(): boolean;
  positionLabel(): string;
  keyboardHint(): string;
  previous(): MediaAsset | undefined;
  next(): MediaAsset | undefined;
  first(): MediaAsset | undefined;
  last(): MediaAsset | undefined;
  openPending(): MediaAsset | undefined;
}

export interface ScenePlayerSessionPort {
  readonly state$: Observable<SceneSessionTransferState>;

  importFile(file: Blob): Promise<void>;
  importText(raw: string): void;
  restore(): SceneSessionRestoreResult | undefined;
}

export interface ScenePlayerTravelPort {
  refresh(): boolean;
  plan(request: WorldTravelPlanRequest): boolean;
  cancel(): boolean;
}
