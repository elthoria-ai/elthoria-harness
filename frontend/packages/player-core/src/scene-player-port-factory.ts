import { ScenePlayerCapabilityDependencies } from './scene-player-capability-dependencies.model';
import { ScenePlayerCommandService } from './scene-player-command';
import { ScenePlayerCommandPort, ScenePlayerIntegrationPort, ScenePlayerNavigationPort, ScenePlayerSessionPort, ScenePlayerTravelPort } from './scene-player-ports.model';
import { ScenePlayerIntegrationService } from './scene-player-integration';
import { ScenePlayerMediaPorts, ScenePlayerMediaService } from './scene-player-media';
import { ScenePlayerNavigationService } from './scene-player-navigation';
import { ScenePlayerSessionService } from './scene-player-session';
import { ScenePlayerTravelService } from './scene-player-travel';

export interface ScenePlayerPortAssembly {
  readonly commands: ScenePlayerCommandPort;
  readonly mediaService: ScenePlayerMediaService;
  readonly mediaPorts: ScenePlayerMediaPorts;
  readonly navigation: ScenePlayerNavigationPort;
  readonly integrationService: ScenePlayerIntegrationService;
  readonly integration: ScenePlayerIntegrationPort;
  readonly sessionService: ScenePlayerSessionService;
  readonly session: ScenePlayerSessionPort;
  readonly travel: ScenePlayerTravelPort;
}

export class ScenePlayerPortFactory {
  create(dependencies: ScenePlayerCapabilityDependencies): ScenePlayerPortAssembly {
    const commands = new ScenePlayerCommandService(
      dependencies,
      dependencies.stateStore
    ).createPort();
    const mediaService = new ScenePlayerMediaService(
      dependencies,
      dependencies.stateStore
    );
    const mediaPorts = mediaService.createPorts();
    const navigation = new ScenePlayerNavigationService(
      dependencies,
      dependencies.stateStore
    ).createPort(commands, mediaPorts.mediaDetail);
    const integrationService = new ScenePlayerIntegrationService(
      dependencies,
      dependencies.stateStore
    );
    const integration = integrationService.createPort();
    const sessionService = new ScenePlayerSessionService(
      dependencies,
      dependencies.stateStore
    );
    const session = sessionService.createPort();
    const travel = new ScenePlayerTravelService(
      dependencies.travelWorkflowController,
      dependencies.stateStore
    ).createPort();

    return {
      commands,
      mediaService,
      mediaPorts,
      navigation,
      integrationService,
      integration,
      sessionService,
      session,
      travel
    };
  }
}
