/**
 * Framework-neutral trusted catalog loading boundary for player plugins.
 *
 * Plugin authors continue to use the SDK exported from ../plugin. This entrypoint
 * only adds host-owned catalog, trust, and lifecycle orchestration types.
 */
export * from './elthoria-trusted-player-plugin-loader';
export * from './elthoria-player-plugin-ui-host';
