import {
  ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION
} from './elthoria-player-plugin.constants';
import type {
  ElthoriaPlayerJsonValue
} from './elthoria-player-ui-contribution.model';

const MAX_PLUGIN_STATE_KEY_LENGTH = 160;
const MAX_PLUGIN_STATE_VALUE_LENGTH = 65_536;

export type ElthoriaPlayerPluginStateStoreResult<T> = T | Promise<T>;

/**
 * Host-owned persistence seam. The player SDK supplies the plugin namespace and
 * JSON serialization; browser, desktop, test, and server hosts own the bytes.
 */
export interface ElthoriaPlayerPluginStateStore {
  read(
    pluginId: string,
    key: string
  ): ElthoriaPlayerPluginStateStoreResult<string | undefined>;
  write(
    pluginId: string,
    key: string,
    value: string
  ): ElthoriaPlayerPluginStateStoreResult<void>;
  remove(
    pluginId: string,
    key: string
  ): ElthoriaPlayerPluginStateStoreResult<void>;
}

export interface ElthoriaPlayerPluginStateHost {
  readonly apiVersion: typeof ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION;
  readonly store: ElthoriaPlayerPluginStateStore;
}

/**
 * Plugin-scoped JSON state exposed to installed extensions and system modules.
 */
export interface ElthoriaPlayerPluginState {
  readonly apiVersion: typeof ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION;
  get<TValue extends ElthoriaPlayerJsonValue>(
    key: string
  ): Promise<TValue | undefined>;
  set(key: string, value: ElthoriaPlayerJsonValue): Promise<void>;
  remove(key: string): Promise<void>;
}

export function createElthoriaPlayerPluginState(
  pluginId: string,
  host: ElthoriaPlayerPluginStateHost,
  assertActive: () => void = () => undefined
): ElthoriaPlayerPluginState {
  return Object.freeze({
    apiVersion: host.apiVersion,
    async get<TValue extends ElthoriaPlayerJsonValue>(
      key: string
    ): Promise<TValue | undefined> {
      assertActive();
      const normalizedKey = requireStateKey(key);
      const serialized = await host.store.read(pluginId, normalizedKey);
      assertActive();
      if (serialized === undefined) {
        return undefined;
      }
      if (
        typeof serialized !== 'string'
        || serialized.length > MAX_PLUGIN_STATE_VALUE_LENGTH
      ) {
        throw new Error(
          `Player plugin "${pluginId}" state "${normalizedKey}" is invalid.`
        );
      }
      try {
        return JSON.parse(serialized) as TValue;
      } catch {
        throw new Error(
          `Player plugin "${pluginId}" state "${normalizedKey}" is not valid JSON.`
        );
      }
    },
    async set(key: string, value: ElthoriaPlayerJsonValue): Promise<void> {
      assertActive();
      const normalizedKey = requireStateKey(key);
      let serialized: string | undefined;
      try {
        serialized = JSON.stringify(value);
      } catch {
        serialized = undefined;
      }
      if (
        serialized === undefined
        || serialized.length > MAX_PLUGIN_STATE_VALUE_LENGTH
      ) {
        throw new Error(
          `Player plugin "${pluginId}" state "${normalizedKey}" must be bounded JSON.`
        );
      }
      await host.store.write(pluginId, normalizedKey, serialized);
      assertActive();
    },
    async remove(key: string): Promise<void> {
      assertActive();
      const normalizedKey = requireStateKey(key);
      await host.store.remove(pluginId, normalizedKey);
      assertActive();
    }
  });
}

function requireStateKey(key: string): string {
  if (
    typeof key !== 'string'
    || key.length === 0
    || key.length > MAX_PLUGIN_STATE_KEY_LENGTH
    || key.trim() !== key
    || /[\u0000-\u001f\u007f]/.test(key)
  ) {
    throw new Error(
      `Player plugin state keys must be 1-${MAX_PLUGIN_STATE_KEY_LENGTH} visible characters.`
    );
  }
  return key;
}
