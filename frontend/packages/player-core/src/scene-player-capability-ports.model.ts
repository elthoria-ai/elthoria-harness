import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneMediaPlaybackState } from './media/scene-media-playback-state.model';
import { SceneMediaPreferences } from './media/scene-media-preferences.model';
import { SceneExperience, SceneMediaCue } from './scene/scene-experience.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import { SimCommandResult } from './sim-command.model';
import type {
  SceneTravelState,
  WorldTravelPlanRequest
} from '@elthoria/world-travel';
import {
  SceneMediaDetailRouteContext,
  ScenePlayerRoute,
  ScenePlayerRouteAdapterPort
} from './scene-player-route.model';
import {
  SceneSessionImportWorkflowContext,
  SceneSessionImportWorkflowPort
} from './scene-session-import-workflow-controller';

export interface ScenePlayerPlaybackLifecycleContext {
  simulationId?: number;
  importedMediaAssets: MediaAsset[];
  generatedMediaAssets: Record<string, MediaAsset>;
}

export interface ScenePlayerPlaybackLifecyclePort {
  showScenes(
    scenes: SceneExperience[],
    context: ScenePlayerPlaybackLifecycleContext
  ): SceneExperience | undefined;
  selectScene(
    index: number,
    scenes: SceneExperience[],
    context: ScenePlayerPlaybackLifecycleContext
  ): SceneExperience | undefined;
}

export interface ScenePlayerMediaGenerationContext {
  scene?: SceneExperience;
  generatingCueKey?: string;
  mediaAssets: MediaAsset[];
  generatedMediaAssets: Record<string, MediaAsset>;
}

export interface ScenePlayerMediaGenerationPort {
  generate(cue: SceneMediaCue, context: ScenePlayerMediaGenerationContext): boolean;
}

export interface ScenePlayerStoryAdvancePort {
  continueStory(context: { simulationId?: number; advancing: boolean }): void;
}

export interface ScenePlayerTravelWorkflowPort {
  readonly state$: Observable<SceneTravelState>;
  load(simulationId: number): boolean;
  plan(simulationId: number, request: WorldTravelPlanRequest): boolean;
  cancel(simulationId: number): boolean;
  destroy(): void;
}

export interface ScenePlayerActivityPort {
  loadEvents(context: { simulationId?: number }): void;
  setPolling(context: { simulationId?: number }, enabled: boolean): void;
  handleCommand(result: SimCommandResult, context: { simulationId?: number }): void;
}

export interface ScenePlayerJournalPort {
  toggleBookmark(scene: SceneExperience, simulationId: number | undefined): string;
  saveNote(scene: SceneExperience, note: string, simulationId: number | undefined): string;
  journalFor(scene: SceneExperience, simulationId: number | undefined): SceneJournalEntry;
}

export interface ScenePlayerMediaPreferencesPort {
  setOptionalMediaEnabled(enabled: boolean): void;
  setSoundEnabled(enabled: boolean): void;
  setReducedMotion(enabled: boolean): void;
  reset(): void;
  shouldRenderCue(
    cue: Pick<SceneMediaCue, 'optional'>,
    preferences: SceneMediaPreferences
  ): boolean;
}

export interface ScenePlayerMediaDetailWorkflowPort {
  open(asset: MediaAsset, context: SceneMediaDetailRouteContext, syncRoute?: boolean): void;
  close(context: SceneMediaDetailRouteContext, syncRoute?: boolean): void;
  hasPrevious(mediaAssets: MediaAsset[]): boolean;
  hasNext(mediaAssets: MediaAsset[]): boolean;
  positionLabel(mediaAssets: MediaAsset[]): string;
  keyboardHint(): string;
  previous(mediaAssets: MediaAsset[], context: SceneMediaDetailRouteContext): MediaAsset | undefined;
  next(mediaAssets: MediaAsset[], context: SceneMediaDetailRouteContext): MediaAsset | undefined;
  first(mediaAssets: MediaAsset[], context: SceneMediaDetailRouteContext): MediaAsset | undefined;
  last(mediaAssets: MediaAsset[], context: SceneMediaDetailRouteContext): MediaAsset | undefined;
  openPending(
    pendingMediaAssetKey: string | undefined,
    mediaAssets: MediaAsset[],
    context: SceneMediaDetailRouteContext
  ): MediaAsset | undefined;
}

export interface ScenePlayerMediaPlaybackContext {
  scene?: SceneExperience;
  mediaAssets: MediaAsset[];
  generatedMediaAssets: Record<string, MediaAsset>;
}

export interface ScenePlayerMediaPlaybackPort {
  readonly state$: Observable<SceneMediaPlaybackState>;
  assetForCue(
    context: ScenePlayerMediaPlaybackContext,
    cue: SceneMediaCue | { assetRef?: string }
  ): MediaAsset | undefined;
  isAudioAsset(asset: MediaAsset): boolean;
  isVideoAsset(asset: MediaAsset): boolean;
  isImageAsset(asset: MediaAsset): boolean;
  mediaPlaybackError(
    context: ScenePlayerMediaPlaybackContext,
    cue: SceneMediaCue,
    asset: MediaAsset
  ): void;
  hasMediaPlaybackError(
    context: ScenePlayerMediaPlaybackContext,
    cue: SceneMediaCue,
    asset: MediaAsset
  ): boolean;
  retryMedia(
    context: ScenePlayerMediaPlaybackContext,
    cue: SceneMediaCue,
    asset: MediaAsset
  ): void;
  mediaShelfPlaybackError(asset: MediaAsset): void;
  hasMediaShelfPlaybackError(asset: MediaAsset): boolean;
  retryMediaShelf(asset: MediaAsset): void;
  cueKey(scene: SceneExperience | undefined, cue: SceneMediaCue): string;
}

export type ScenePlayerSessionImportContext = SceneSessionImportWorkflowContext;

export interface ScenePlayerSessionImportPort extends SceneSessionImportWorkflowPort {}

export interface ScenePlayerInputPort {
  resolve(
    event: KeyboardEvent,
    selectedMediaAsset: MediaAsset | undefined,
    mediaAssets: MediaAsset[],
    sceneCount: number,
    selectedSceneIndex: number
  ): import('./scene-player-port-contracts.model').ScenePlaybackInputAction | undefined;
}

export interface ScenePlayerFragmentPort {
  sceneIndexForFragment(fragment: string | undefined, scenes: SceneExperience[]): number;
  mediaAssetKeyForFragment(fragment?: string): string | undefined;
}

export interface ScenePlayerCommandDependencies {
  playbackLifecycleController: ScenePlayerPlaybackLifecyclePort;
  mediaGenerationWorkflowController: ScenePlayerMediaGenerationPort;
  storyAdvanceWorkflowController: ScenePlayerStoryAdvancePort;
  activityWorkflowController: ScenePlayerActivityPort;
  journalWorkflowController: ScenePlayerJournalPort;
  mediaPreferencesWorkflowController: ScenePlayerMediaPreferencesPort;
  mediaDetailWorkflowController: ScenePlayerMediaDetailWorkflowPort;
  routeAdapter: ScenePlayerRouteAdapterPort;
  route: () => ScenePlayerRoute | undefined;
}

export interface ScenePlayerMediaDependencies {
  playbackWorkflowController: ScenePlayerMediaPlaybackPort;
  mediaDetailWorkflowController: ScenePlayerMediaDetailWorkflowPort;
  routeAdapter: ScenePlayerRouteAdapterPort;
  route: () => ScenePlayerRoute | undefined;
}

export interface ScenePlayerSessionDependencies {
  sessionImportWorkflowController: ScenePlayerSessionImportPort;
}

export interface ScenePlayerTravelDependencies {
  travelWorkflowController?: ScenePlayerTravelWorkflowPort;
}

export interface ScenePlayerNavigationDependencies {
  playbackInputController: ScenePlayerInputPort;
  playbackFragmentWorkflowController: ScenePlayerFragmentPort;
}
