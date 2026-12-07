import { ScenePlayerApi } from './scene-player-api.model';
import {
  ScenePlayerCommandDescriptor,
  ScenePlayerCommandRegistration
} from './scene-player-command-registry';
import {
  ScenePlayerIntegrationDescriptor,
  ScenePlayerIntegrationRegistration
} from './scene-player-integration-registry';
import { ScenePlayerExtension } from './scene-player-extension';
import { ScenePlayerViewModel } from './scene-player-contracts.model';

export class ScenePlayerHostApiAdapter implements ScenePlayerApi {
  readonly viewModel$: ScenePlayerApi['viewModel$'];
  readonly commands: ScenePlayerApi['commands'];
  readonly navigation: ScenePlayerApi['navigation'];
  readonly playback: ScenePlayerApi['playback'];
  readonly mediaDetail: ScenePlayerApi['mediaDetail'];
  readonly integration: ScenePlayerApi['integration'];
  readonly session: ScenePlayerApi['session'];
  readonly travel: ScenePlayerApi['travel'];
  readonly capabilityManifest$: ScenePlayerApi['capabilityManifest$'];
  readonly events$: ScenePlayerApi['events$'];
  readonly lifecycle$: ScenePlayerApi['lifecycle$'];
  readonly mediaLoadState$: ScenePlayerApi['mediaLoadState$'];
  readonly mediaGenerationState$: ScenePlayerApi['mediaGenerationState$'];
  readonly mediaProviderState$: ScenePlayerApi['mediaProviderState$'];
  readonly mediaPlaybackState$: ScenePlayerApi['mediaPlaybackState$'];
  readonly activityState$: ScenePlayerApi['activityState$'];
  readonly journalState$: ScenePlayerApi['journalState$'];
  readonly mediaPreferencesState$: ScenePlayerApi['mediaPreferencesState$'];
  readonly mediaDetailState$: ScenePlayerApi['mediaDetailState$'];
  readonly selectionState$: ScenePlayerApi['selectionState$'];
  readonly storyAdvanceState$: ScenePlayerApi['storyAdvanceState$'];
  readonly storyAdvanceScenes$: ScenePlayerApi['storyAdvanceScenes$'];
  readonly experienceLoadState$: ScenePlayerApi['experienceLoadState$'];
  readonly experienceLoadScenes$: ScenePlayerApi['experienceLoadScenes$'];
  readonly integrationManifestState$: ScenePlayerApi['integrationManifestState$'];
  readonly integrationState$: ScenePlayerApi['integrationState$'];
  readonly travelState$: ScenePlayerApi['travelState$'];

  constructor(protected readonly scenePlayerApi: ScenePlayerApi) {
    this.viewModel$ = scenePlayerApi.viewModel$;
    this.commands = scenePlayerApi.commands;
    this.navigation = scenePlayerApi.navigation;
    this.playback = scenePlayerApi.playback;
    this.mediaDetail = scenePlayerApi.mediaDetail;
    this.integration = scenePlayerApi.integration;
    this.session = scenePlayerApi.session;
    this.travel = scenePlayerApi.travel;
    this.capabilityManifest$ = scenePlayerApi.capabilityManifest$;
    this.events$ = scenePlayerApi.events$;
    this.lifecycle$ = scenePlayerApi.lifecycle$;
    this.mediaLoadState$ = scenePlayerApi.mediaLoadState$;
    this.mediaGenerationState$ = scenePlayerApi.mediaGenerationState$;
    this.mediaProviderState$ = scenePlayerApi.mediaProviderState$;
    this.mediaPlaybackState$ = scenePlayerApi.mediaPlaybackState$;
    this.activityState$ = scenePlayerApi.activityState$;
    this.journalState$ = scenePlayerApi.journalState$;
    this.mediaPreferencesState$ = scenePlayerApi.mediaPreferencesState$;
    this.mediaDetailState$ = scenePlayerApi.mediaDetailState$;
    this.selectionState$ = scenePlayerApi.selectionState$;
    this.storyAdvanceState$ = scenePlayerApi.storyAdvanceState$;
    this.storyAdvanceScenes$ = scenePlayerApi.storyAdvanceScenes$;
    this.experienceLoadState$ = scenePlayerApi.experienceLoadState$;
    this.experienceLoadScenes$ = scenePlayerApi.experienceLoadScenes$;
    this.integrationManifestState$ = scenePlayerApi.integrationManifestState$;
    this.integrationState$ = scenePlayerApi.integrationState$;
    this.travelState$ = scenePlayerApi.travelState$;
  }

  registerExtension(extension: ScenePlayerExtension): () => void {
    return this.scenePlayerApi.registerExtension(extension);
  }

  registerCommand<TPayload, TResult>(
    command: ScenePlayerCommandRegistration<TPayload, TResult>
  ): () => void {
    return this.scenePlayerApi.registerCommand(command);
  }

  executeCommand<TPayload, TResult>(id: string, payload: TPayload): Promise<TResult> {
    return this.scenePlayerApi.executeCommand(id, payload);
  }

  listCommands(): readonly ScenePlayerCommandDescriptor[] {
    return this.scenePlayerApi.listCommands();
  }

  registerIntegration(registration: ScenePlayerIntegrationRegistration): () => void {
    return this.scenePlayerApi.registerIntegration(registration);
  }

  getIntegration(id: string): ScenePlayerIntegrationRegistration['adapter'] | undefined {
    return this.scenePlayerApi.getIntegration(id);
  }

  listIntegrations(): readonly ScenePlayerIntegrationDescriptor[] {
    return this.scenePlayerApi.listIntegrations();
  }

  getCapabilityManifest() {
    return this.scenePlayerApi.getCapabilityManifest();
  }

  destroy(): void {
    this.scenePlayerApi.destroy();
  }

  /**
   * Compatibility entrypoint for hosts that still own mutable view fields.
   * The API's state store ignores identical snapshots to prevent feedback loops.
   */
  syncViewModel(viewModel: ScenePlayerViewModel): void {
    this.scenePlayerApi.syncViewModel(viewModel);
  }
}
