# @elthoria/entity-authoring

Headless entity authoring contracts for Elthoria-compatible hosts.

The package owns the world-entity request/result/catalog contracts and a
revision-safe RxJS workflow controller for create, update, remove, and catalog
operations. Hosts provide the two transport ports and decide how Angular,
HTTP, persistence, credentials, and UI are composed.

The controller is deliberately framework-neutral. It can be embedded by an
Angular application, a command-line authoring tool, a desktop shell, or a
different player host without importing application services.
