import { Subscription } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneExperience, SceneMediaCue } from './scene/scene-experience.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import { SimCommandResult } from './sim-command.model';
import type { WorldTravelPlanRequest } from '@elthoria/world-travel';
import { ScenePlayerApi } from './scene-player-api.model';
import {
  SceneExportFormat,
  ScenePlaybackInputAction
} from './scene-player-port-contracts.model';
import { ScenePlayerHostState } from './scene-player-host-state';

/**
 * Framework-neutral presentation model for scene-player hosts.
 *
 * It owns the reusable view-model projection and user-intent delegation while
 * Angular, desktop, and embedded hosts retain only lifecycle and DOM adapters.
 */
export class ScenePlayerPresenter extends ScenePlayerHostState {
  private sceneViewModelSubscription?: Subscription;

  constructor(protected readonly scenePlayerFacade: ScenePlayerApi) {
    super();
    this.sceneViewModelSubscription = scenePlayerFacade.viewModel$.subscribe(
      viewModel => this.applyPlayerViewModel(viewModel)
    );
  }

  disconnect(): void {
    this.sceneViewModelSubscription?.unsubscribe();
    this.sceneViewModelSubscription = undefined;
  }

  toggleSceneEventPolling(enabled: boolean): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.toggleSceneEventPolling(enabled);
  }

  generateMedia(cue: SceneMediaCue): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.generateMedia(cue);
  }

  continueStory(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.continueStory();
  }

  exportStory(format: SceneExportFormat): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.integration.exportStory(format);
  }

  async copyStoryJson(): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copyStory();
  }

  downloadCurrentSceneJson(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.integration.downloadCurrentScene();
  }

  downloadSceneEventsJson(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.integration.downloadSceneEvents();
  }

  async copySceneEvents(): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copySceneEvents();
  }

  downloadIntegrationManifest(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.integration.downloadIntegrationManifest();
  }

  async copyIntegrationManifest(): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copyIntegrationManifest();
  }

  exportSession(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.integration.exportSession();
  }

  async copySession(): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copySession();
  }

  importSessionFile(file: Blob): Promise<void> {
    this.syncPlayerFacade();
    return this.scenePlayerFacade.session.importFile(file);
  }

  importSessionText(raw: string): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.session.importText(raw);
  }

  async copyScenePayload(): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copyScenePayload();
  }

  async copySceneLink(): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copySceneLink();
  }

  async copyMediaAsset(asset: MediaAsset): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copyMediaAsset(asset);
  }

  async copyMediaAssetLink(asset: MediaAsset): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copyMediaAssetLink(asset);
  }

  async copyMediaManifest(): Promise<void> {
    this.syncPlayerFacade();
    await this.scenePlayerFacade.integration.copyMediaManifest();
  }

  downloadMediaManifest(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.integration.downloadMediaManifest();
  }

  openMediaDetail(asset: MediaAsset, syncRoute = true): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.mediaDetail.open(asset, syncRoute);
  }

  closeMediaDetail(syncRoute = true): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.mediaDetail.close(syncRoute);
  }

  hasPreviousMediaAsset(): boolean {
    return this.scenePlayerFacade.mediaDetail.hasPrevious();
  }

  hasNextMediaAsset(): boolean {
    return this.scenePlayerFacade.mediaDetail.hasNext();
  }

  mediaDetailPosition(): string {
    return this.scenePlayerFacade.mediaDetail.positionLabel();
  }

  mediaDetailKeyboardHint(): string {
    return this.scenePlayerFacade.mediaDetail.keyboardHint();
  }

  previousMediaAsset(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.mediaDetail.previous();
  }

  nextMediaAsset(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.mediaDetail.next();
  }

  firstMediaAsset(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.mediaDetail.first();
  }

  lastMediaAsset(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.mediaDetail.last();
  }

  handleSceneCommand(result: SimCommandResult): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.handleSceneCommand(result);
  }

  refreshTravel(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.travel.refresh();
  }

  planTravel(request: WorldTravelPlanRequest): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.travel.plan(request);
  }

  cancelTravel(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.travel.cancel();
  }

  loadSceneEvents(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.loadSceneEvents();
  }

  toggleBookmark(): void {
    this.syncPlayerFacade();
    this.journalNotice = this.scenePlayerFacade.commands.toggleBookmark();
  }

  saveNote(note: string): void {
    this.syncPlayerFacade();
    this.journalNotice = this.scenePlayerFacade.commands.saveNote(note);
  }

  setOptionalMediaEnabled(enabled: boolean): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.setOptionalMediaEnabled(enabled);
  }

  setSoundEnabled(enabled: boolean): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.setSoundEnabled(enabled);
  }

  setReducedMotion(enabled: boolean): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.setReducedMotion(enabled);
  }

  resetMediaPreferences(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.commands.resetMediaPreferences();
  }

  shouldRenderCue(cue: SceneMediaCue): boolean {
    this.syncPlayerFacade();
    return this.scenePlayerFacade.commands.shouldRenderCue(cue);
  }

  journalFor(scene: SceneExperience): SceneJournalEntry {
    this.syncPlayerFacade();
    return this.scenePlayerFacade.commands.journalFor(scene);
  }

  isSceneBookmarked = (scene: SceneExperience): boolean => this.journalFor(scene).bookmarked;

  protected applySceneFragment(sceneIndexOrFragment: number | string): void {
    this.syncPlayerFacade();
    const sceneIndex = typeof sceneIndexOrFragment === 'string'
      ? this.scenePlayerFacade.navigation.sceneIndexForFragment(sceneIndexOrFragment)
      : sceneIndexOrFragment;
    if (sceneIndex >= 0 && sceneIndex !== this.selectedSceneIndex) {
      this.selectScene(sceneIndex, false);
    }
    this.openPendingMediaAsset();
  }

  mediaAssetKeyForFragment(fragment?: string): string | undefined {
    return this.scenePlayerFacade.navigation.mediaAssetKeyForFragment(fragment);
  }

  protected openPendingMediaAsset(): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.mediaDetail.openPending();
  }

  resolvePlaybackInput(event: KeyboardEvent): ScenePlaybackInputAction | undefined {
    this.syncPlayerFacade();
    return this.scenePlayerFacade.navigation.resolveInput(event);
  }

  dispatchPlaybackInput(action: ScenePlaybackInputAction): void {
    this.scenePlayerFacade.navigation.dispatch(action);
  }

  selectScene(index: number, syncRoute = true): void {
    this.syncPlayerFacade();
    this.mediaNotice = undefined;
    this.exportNotice = undefined;
    this.journalNotice = undefined;
    this.error = undefined;
    this.scenePlayerFacade.commands.selectScene(index, syncRoute);
  }

  isLatestScene(): boolean {
    return this.scenes.length > 0 && this.selectedSceneIndex === this.scenes.length - 1;
  }

  assetForCue(cue: { assetRef?: string }): MediaAsset | undefined {
    this.syncPlayerFacade();
    return this.scenePlayerFacade.playback.assetForCue(cue);
  }

  isAudioAsset(asset: MediaAsset): boolean {
    return this.scenePlayerFacade.playback.isAudioAsset(asset);
  }

  isVideoAsset(asset: MediaAsset): boolean {
    return this.scenePlayerFacade.playback.isVideoAsset(asset);
  }

  isImageAsset(asset: MediaAsset): boolean {
    return this.scenePlayerFacade.playback.isImageAsset(asset);
  }

  mediaPlaybackError(cue: SceneMediaCue, asset: MediaAsset): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.playback.mediaPlaybackError(cue, asset);
  }

  hasMediaPlaybackError(cue: SceneMediaCue, asset: MediaAsset): boolean {
    return this.scenePlayerFacade.playback.hasMediaPlaybackError(cue, asset);
  }

  retryMedia(cue: SceneMediaCue, asset: MediaAsset): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.playback.retryMedia(cue, asset);
  }

  mediaShelfPlaybackError(asset: MediaAsset): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.playback.mediaShelfPlaybackError(asset);
  }

  hasMediaShelfPlaybackError(asset: MediaAsset): boolean {
    return this.scenePlayerFacade.playback.hasMediaShelfPlaybackError(asset);
  }

  retryMediaShelf(asset: MediaAsset): void {
    this.syncPlayerFacade();
    this.scenePlayerFacade.playback.retryMediaShelf(asset);
  }

  cueKey(cue: SceneMediaCue): string {
    return this.scenePlayerFacade.playback.cueKey(cue);
  }

  isGenerating(cue: SceneMediaCue): boolean {
    return this.generatingCueKey === this.cueKey(cue);
  }

  trackByScene(index: number, scene: SceneExperience): string {
    return scene.id || `${scene.week}:${scene.index}:${index}`;
  }

  trackByCue(index: number, cue: { id?: string }): string | number {
    return cue.id || index;
  }

  trackByTurn(_index: number, turn: { index: number }): number {
    return turn.index;
  }

  protected syncPlayerFacade(): void {
    this.scenePlayerFacade.syncViewModel(this.viewModel);
  }
}
