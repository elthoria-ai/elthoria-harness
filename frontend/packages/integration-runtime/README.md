# @elthoria/integration-runtime

A framework-neutral action and integration catalog for Elthoria player hosts.

The package owns reusable registry mechanics: IntegrationActionCatalog registers typed payload-based actions; IntegrationCatalog registers external-system adapters with stable metadata and capability discovery; IntegrationRuntime composes both catalogs and exposes a small observable snapshot surface for player shells, desktop hosts, and development tools.

It has no Angular or browser dependency. Hosts keep clipboard, download, credentials, and transport behavior behind their own adapters.

## Standalone development

```sh
npm ci
npm test
npm pack --pack-destination /path/to/consumer/vendor
```

This harness-owned package carries its own compiler, bundler and tests; it does
not resolve the game application's source or tooling. Consume its packed
ESM/CommonJS exports and TypeScript declarations, rather than symlinking source.
The game currently pins the local unpublished release as a vendored npm tarball;
a registry release can replace that dependency without changing imports.
