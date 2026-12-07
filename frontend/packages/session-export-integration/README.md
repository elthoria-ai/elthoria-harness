# @elthoria/session-export-integration

A framework-neutral first-party integration pack for handing the current Elthoria scene or session to journals, VTTs, automation tools, and desktop hosts.

The package owns the plugin manifest, portable commands, and declarative player actions. It does not access the DOM, clipboard, downloads, credentials, Angular, or application services. A host supplies those effects through `SessionExportIntegrationHost`.

```ts
import {
  createElthoriaSessionExportIntegration
} from '@elthoria/session-export-integration';

const plugin = createElthoriaSessionExportIntegration({
  copyCurrentScene: () => journalBridge.copyCurrentScene(),
  copySession: () => journalBridge.copySession(),
  exportSession: () => journalBridge.downloadSession()
});
```

The plugin contributes “Copy scene payload” to the scene command panel plus “Copy session” and “Download session” to footer actions. Command results use the player host's standard accessible feedback surface.

Install a compatible `@elthoria/player-core@^0.6.0` alongside this package. Its optional `@elthoria/world-simulation-api@^1.0.0` peer mirrors the player plugin SDK's negotiated world type surface; this integration does not request world authority. Package releases follow semantic versioning; transport, credential storage, and external-system policy remain host responsibilities.
