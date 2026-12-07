# @elthoria/scene-journal

Provider-neutral scene memory and journal behavior for Elthoria-compatible single-player hosts.

The package owns:

- structural scene, turn, entry, snapshot, state, and mutation contracts;
- host-provided persistence, scope, and clock ports;
- deterministic note and bookmark storage;
- journal state projection and reactive controller lifecycle;
- polished workflow feedback and overridable copy.

Browser storage, Angular dependency injection, backend synchronization, and host policy remain outside this artifact.

```ts
import {
  SceneJournalController,
  SceneJournalRepository,
  SceneJournalState,
  SceneJournalWorkflowController
} from '@elthoria/scene-journal';

const repository = new SceneJournalRepository(persistence);
const state = new SceneJournalState(repository);
const controller = new SceneJournalController(state);
const workflow = new SceneJournalWorkflowController(controller);
```
