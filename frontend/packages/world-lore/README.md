# @elthoria/world-lore

Provider-neutral world lore catalog and single-player authoring workflow for Elthoria-compatible hosts.

The package owns the reusable world-lore surface:

- immutable workspace, lorebook, intake, validation, and constraint-resolution contracts;
- the RxJS client port used by browser, desktop, and embedded hosts;
- cancellable, revision-safe catalog mutations and intake/validation workflows;
- deterministic workflow state projection and lifecycle teardown.

Angular dependency injection, HTTP transport, browser persistence, route shells, and credential policy remain host-owned. Hosts implement `WorldLoreClientPort` and bind it to their own backend or local fixture.
