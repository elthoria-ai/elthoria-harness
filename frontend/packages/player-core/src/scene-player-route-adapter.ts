import { SceneExperience } from './scene/scene-experience.model';
import {
  SceneMediaDetailRouteContext,
  ScenePlayerRoute,
  ScenePlayerRouteAdapterPort
} from './scene-player-route.model';

export { SceneMediaDetailRouteContext, ScenePlayerRoute, ScenePlayerRouteAdapterPort } from './scene-player-route.model';

export abstract class ScenePlayerRouteAdapter implements ScenePlayerRouteAdapterPort {
  abstract context(
    route: ScenePlayerRoute | undefined,
    scene?: SceneExperience
  ): SceneMediaDetailRouteContext;
}