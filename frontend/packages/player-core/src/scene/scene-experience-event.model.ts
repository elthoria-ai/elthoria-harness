import { SceneExperience } from './scene-experience.model';

export interface SceneExperienceEvent {
  schemaVersion: string;
  id: string;
  type: string;
  subject: string;
  simulationId: number;
  week: number;
  sceneIndex: number;
  data: SceneExperience;
}
