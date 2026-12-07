import {
  ELTHORIA_SCENE_JOURNAL_VERSION,
  SceneJournalController,
  SceneJournalPersistence,
  SceneJournalRepository,
  SceneJournalScene,
  SceneJournalState,
  SceneJournalWorkflowController
} from '@elthoria/scene-journal';

declare const persistence: SceneJournalPersistence;
declare const scene: SceneJournalScene;

const repository = new SceneJournalRepository(persistence);
const state = new SceneJournalState(repository);
const controller = new SceneJournalController(state);
const workflow = new SceneJournalWorkflowController(controller);

const version: '1.0.0' = ELTHORIA_SCENE_JOURNAL_VERSION;
const notice: string = workflow.saveNote(scene, 'Remember this.', 12);
const bookmarked: string = workflow.toggleBookmark(scene, 12);

void version;
void notice;
void bookmarked;
workflow.destroy();
