# @elthoria/player-core

Framework-neutral building blocks behind Elthoria's polished single-player experience. The package exposes the headless player runtime, state and lifecycle surfaces, media and journal workflows, session import/export, travel, extension points, and external-system integration registry without importing Angular.

```ts
import {
  ELTHORIA_PLAYER_CORE_API_VERSION,
  ScenePlayerIntegrationRegistry
} from '@elthoria/player-core';

const integrations = new ScenePlayerIntegrationRegistry();
console.log(ELTHORIA_PLAYER_CORE_API_VERSION, integrations.list());
```

Install `rxjs@^7.8` alongside the package. Browser hosts may also provide the DOM types used by input and file-import ports (`KeyboardEvent` and `Blob`). Angular providers and browser adapters remain in Elthoria's separate player-host boundary.

Plugins and deterministic rules modules use the narrow SDK entrypoint:

```ts
import {
  ElthoriaPlayerPluginRegistry,
  defineElthoriaSystemModule
} from '@elthoria/player-core/plugin';
import type { ElthoriaPlayerUiContribution } from '@elthoria/player-core/plugin';

const inspectAction: ElthoriaPlayerUiContribution = {
  id: 'example.rules.inspect',
  kind: 'action',
  placement: 'scene-command-panel',
  label: 'Inspect rules',
  action: {
    kind: 'command',
    commandId: 'example.rules.inspect',
    payload: { source: 'plugin-manifest' }
  }
};
```

The SDK owns contribution rollback and disposal for commands, extensions, and integrations. Declarative UI contributions live in `manifest.contributions.uiContributions`; their command actions must reference a command listed in the same manifest, and payloads are JSON-safe data. The registry validates closed manifest metadata schemas, deep-copies and freezes descriptors at install time, and closes plugin contexts before rollback or disposal so retained asynchronous work cannot add orphaned registrations. Hosts may supply the versioned plugin-state API as raw key/value persistence; the registry binds each plugin ID, validates keys and bounded JSON values, and invalidates retained state handles with the rest of the plugin context. System modules explicitly negotiate plugin state and the separately published `@elthoria/world-simulation-api` read and command contracts. Hosts that execute pre-vetted modules can use `@elthoria/player-core/plugin-host` for an explicit catalog, descriptor-only inspection, exact-version allowlist policy, lazy import validation, ordered lifecycle operations, and registry-backed unloading. Loads fail fast while cleanup is active, and a module whose disposer fails after registry release remains quarantined to prevent duplicate installation. It never fetches arbitrary URLs and is not a sandbox for untrusted code. Angular providers, placement composition, and command execution remain host responsibilities; framework adapters such as `@elthoria/player-ui` may render the inert descriptors.

Package releases follow semantic versioning. `ELTHORIA_PLAYER_CORE_API_VERSION` is the runtime adapter-negotiation major and only changes for breaking host/integration contract revisions; the plugin API has its own independently negotiated major.

For framework-neutral UI projection, `TrustedElthoriaPlayerPluginUiHostController` exposes immutable `state$` and `snapshot` values. It loads a trusted catalog in the configured order, projects the three supported placements, and authorizes actions by the live descriptor reference, owning plugin version, declared command, and host command registry. Hosts render `state.contributions` and pass the selected descriptor back to `activate`; the controller handles pending, success, error, and stop races without executing commands outside the host registry.
