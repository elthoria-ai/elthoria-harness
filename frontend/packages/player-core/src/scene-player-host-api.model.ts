import { ScenePlayerApi } from './scene-player-api.model';
import {
  ScenePlayerRoute,
  ScenePlayerRuntimeCallbacks
} from './scene-player-runtime.model';

export interface ScenePlayerHostApi extends ScenePlayerApi {
  start(route: ScenePlayerRoute, callbacks?: ScenePlayerRuntimeCallbacks): void;
  stop(): void;
}