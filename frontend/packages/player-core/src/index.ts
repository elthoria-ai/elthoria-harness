/**
 * Stable framework-neutral player package entrypoint.
 *
 * Angular providers, injection tokens, and browser adapters live in the
 * corresponding player host package.
 */
export * from './player-core-version';
export type {
  ElthoriaJsonPrimitive,
  ElthoriaJsonValue,
  ElthoriaPlayerJsonValue,
  ElthoriaPlayerUiAction,
  ElthoriaPlayerUiCommandAction,
  ElthoriaPlayerUiContribution,
  ElthoriaPlayerUiPlacement
} from './plugin/elthoria-player-ui-contribution.model';
export * from './scene-player-public-api';
export * from './sim-command.model';
export * from './sim-command-transport.port';
export * from './play-launcher.model';
export * from './play-launcher-workflow-controller';
export * from './primary-world-resolver.port';
export * from './play-world-resolver.port';
