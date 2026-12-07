import { SceneExperienceEvent } from './scene-experience-event.model';

export const SCENE_EVENT_EXPORT_SCHEMA_VERSION = 'scene-event-export.v1';

export interface SceneEventExportOptions {
  simulationId?: number;
  cursor?: number;
  hasMore?: boolean;
}

export interface SceneEventExport {
  schemaVersion: string;
  simulationId?: number;
  cursor: number;
  hasMore: boolean;
  events: SceneExperienceEvent[];
}
