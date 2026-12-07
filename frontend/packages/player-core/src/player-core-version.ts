/**
 * Build and compatibility identifiers for the framework-neutral player package.
 *
 * The package version follows semantic versioning. The API version changes only
 * when host adapters need to negotiate a breaking contract change.
 */
export const ELTHORIA_PLAYER_CORE_VERSION = '0.6.0' as const;
export const ELTHORIA_PLAYER_CORE_API_VERSION = 1 as const;

export const ELTHORIA_PLAYER_CORE_COMPATIBILITY = {
  packageVersion: ELTHORIA_PLAYER_CORE_VERSION,
  apiVersion: ELTHORIA_PLAYER_CORE_API_VERSION
} as const;
