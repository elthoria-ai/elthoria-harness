import { SceneExperienceEvent } from './scene-experience-event.model';

export interface SceneExperienceEventPage {
  schemaVersion: string;
  events: SceneExperienceEvent[];
  cursor: number;
  nextCursor?: number;
  hasMore: boolean;
}
