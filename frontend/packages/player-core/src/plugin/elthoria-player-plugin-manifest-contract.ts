import {
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
  ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MAX,
  ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MIN
} from './elthoria-player-plugin.constants';
import type {
  ElthoriaPlayerPluginCompatibilityEnvironment,
  ElthoriaPlayerPluginContributions,
  ElthoriaPlayerPluginDependency,
  ElthoriaPlayerPluginManifest
} from './elthoria-player-plugin.model';
import type {
  ElthoriaJsonValue,
  ElthoriaPlayerUiContribution
} from './elthoria-player-ui-contribution.model';

export function validateElthoriaPlayerPluginManifest(
  manifest: unknown,
  environment?: ElthoriaPlayerPluginCompatibilityEnvironment
): readonly string[] {
  const errors: string[] = [];
  if (!isPlainRecord(manifest)) {
    errors.push('Plugin manifest must be an object.');
    return errors;
  }

  validateSupportedOwnKeys(
    manifest,
    [
      'schemaVersion',
      'id',
      'name',
      'version',
      'kind',
      'description',
      'requirements',
      'dependencies',
      'contributions'
    ],
    'Plugin manifest',
    errors
  );
  const schemaVersion = readOwnDataProperty(
    manifest,
    'schemaVersion',
    'Plugin manifest',
    errors
  ).value;
  if (schemaVersion !== ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION) {
    errors.push('Unsupported plugin manifest schema.');
  }

  const id = readOwnDataProperty(manifest, 'id', 'Plugin manifest', errors).value;
  const pluginId = typeof id === 'string' ? id : '<unknown>';
  if (typeof id !== 'string' || !/^[a-z0-9]+(?:[.-][a-z0-9]+)*$/.test(id)) {
    errors.push('Plugin ids must use lowercase dot- or hyphen-separated segments.');
  }

  const name = readOwnDataProperty(manifest, 'name', 'Plugin manifest', errors).value;
  if (typeof name !== 'string' || !name.trim()) {
    errors.push('Plugin manifests require a non-empty name.');
  }

  const description = readOwnDataProperty(
    manifest,
    'description',
    'Plugin manifest',
    errors
  ).value;
  validateOptionalString(description, `Plugin "${pluginId}" description`, errors);

  const version = readOwnDataProperty(manifest, 'version', 'Plugin manifest', errors).value;
  if (typeof version !== 'string' || !isSemanticVersion(version)) {
    errors.push(`Plugin "${pluginId}" must use a semantic version.`);
  }

  const kind = readOwnDataProperty(manifest, 'kind', 'Plugin manifest', errors).value;
  if (kind !== 'extension' && kind !== 'integration' && kind !== 'system-module') {
    errors.push('Unsupported plugin kind.');
  }

  const requirements = validateRequirements(
    pluginId,
    readOwnDataProperty(manifest, 'requirements', 'Plugin manifest', errors).value,
    errors
  );
  const dependencies = validateDependencies(
    pluginId,
    readOwnDataProperty(manifest, 'dependencies', 'Plugin manifest', errors).value,
    errors
  );
  validateContributions(
    pluginId,
    readOwnDataProperty(manifest, 'contributions', 'Plugin manifest', errors).value,
    errors
  );

  if (kind === 'system-module') {
    if (!requirements?.worldSimulationReadApiVersion) {
      errors.push('System modules must declare a world-simulation read API version.');
    }
    if (!requirements?.worldSimulationCommandApiVersion) {
      errors.push('System modules must declare a world-simulation command API version.');
    }
  }

  if (environment && requirements) {
    if (
      typeof requirements.playerCoreApiVersion === 'number'
      && requirements.playerCoreApiVersion !== environment.playerCoreApiVersion
    ) {
      errors.push(
        `Plugin "${pluginId}" requires player-core API ${requirements.playerCoreApiVersion}; host provides ${environment.playerCoreApiVersion}.`
      );
    }
    if (
      typeof requirements.pluginApiVersion === 'number'
      && requirements.pluginApiVersion !== environment.pluginApiVersion
    ) {
      errors.push(
        `Plugin "${pluginId}" requires plugin API ${requirements.pluginApiVersion}; host provides ${environment.pluginApiVersion}.`
      );
    }
    if (
      typeof requirements.pluginStateApiVersion === 'number'
      && requirements.pluginStateApiVersion !== environment.pluginStateApiVersion
    ) {
      errors.push(
        `Plugin "${pluginId}" requires plugin state API ${requirements.pluginStateApiVersion}; host provides ${environment.pluginStateApiVersion ?? 'none'}.`
      );
    }
    compareRequiredVersion(
      errors,
      pluginId,
      'world-simulation read API',
      requirements.worldSimulationReadApiVersion,
      environment.worldSimulationReadApiVersion
    );
    compareRequiredVersion(
      errors,
      pluginId,
      'world-simulation command API',
      requirements.worldSimulationCommandApiVersion,
      environment.worldSimulationCommandApiVersion
    );

    for (const dependency of dependencies) {
      if (!dependency.id) {
        continue;
      }
      const installedVersion =
        environment.installedPluginVersions?.[dependency.id];
      if (!installedVersion) {
        errors.push(
          `Plugin "${pluginId}" requires plugin "${dependency.id}".`
        );
      } else if (
        dependency.minimumVersion
        && typeof installedVersion === 'string'
        && isSemanticVersion(installedVersion)
        && compareSemanticVersions(installedVersion, dependency.minimumVersion) < 0
      ) {
        errors.push(
          `Plugin "${pluginId}" requires "${dependency.id}" >= ${dependency.minimumVersion}; host has ${installedVersion}.`
        );
      } else if (
        dependency.minimumVersion
        && (
          typeof installedVersion !== 'string'
          || !isSemanticVersion(installedVersion)
        )
      ) {
        errors.push(
          `Plugin "${pluginId}" depends on "${dependency.id}" but the host version is invalid.`
        );
      }
    }
  }

  return errors;
}

export function assertElthoriaPlayerPluginCompatible(
  manifest: ElthoriaPlayerPluginManifest,
  environment: ElthoriaPlayerPluginCompatibilityEnvironment
): void {
  const errors = validateElthoriaPlayerPluginManifest(manifest, environment);
  if (errors.length > 0) {
    throw new Error(errors.join(' '));
  }
}

export function cloneElthoriaPlayerPluginManifest(
  manifest: ElthoriaPlayerPluginManifest
): ElthoriaPlayerPluginManifest {
  const errors = validateElthoriaPlayerPluginManifest(manifest);
  if (errors.length > 0) {
    throw new Error(errors.join(' '));
  }

  const source = manifest as unknown as UnknownRecord;
  const requirementsSource = getOwnDataValue(source, 'requirements') as UnknownRecord;
  const requirements = Object.freeze({
    playerCoreApiVersion: getOwnDataValue(requirementsSource, 'playerCoreApiVersion'),
    pluginApiVersion: getOwnDataValue(requirementsSource, 'pluginApiVersion'),
    ...(getOwnDataValue(requirementsSource, 'pluginStateApiVersion') !== undefined
      ? {
          pluginStateApiVersion: getOwnDataValue(
            requirementsSource,
            'pluginStateApiVersion'
          )
        }
      : {}),
    ...(getOwnDataValue(requirementsSource, 'worldSimulationReadApiVersion') !== undefined
      ? {
          worldSimulationReadApiVersion: getOwnDataValue(
            requirementsSource,
            'worldSimulationReadApiVersion'
          )
        }
      : {}),
    ...(getOwnDataValue(requirementsSource, 'worldSimulationCommandApiVersion') !== undefined
      ? {
          worldSimulationCommandApiVersion: getOwnDataValue(
            requirementsSource,
            'worldSimulationCommandApiVersion'
          )
        }
      : {})
  });

  const clone: Record<string, unknown> = {};
  defineCloneProperty(clone, 'schemaVersion', getOwnDataValue(source, 'schemaVersion'));
  defineCloneProperty(clone, 'id', getOwnDataValue(source, 'id'));
  defineCloneProperty(clone, 'name', getOwnDataValue(source, 'name'));
  defineCloneProperty(clone, 'version', getOwnDataValue(source, 'version'));
  defineCloneProperty(clone, 'kind', getOwnDataValue(source, 'kind'));
  defineCloneProperty(clone, 'requirements', requirements);

  const description = getOwnDataValue(source, 'description');
  if (description !== undefined) {
    defineCloneProperty(clone, 'description', description);
  }

  const dependencies = cloneDependencies(getOwnDataValue(source, 'dependencies'));
  if (dependencies !== undefined) {
    defineCloneProperty(clone, 'dependencies', dependencies);
  }

  const contributions = cloneContributions(getOwnDataValue(source, 'contributions'));
  if (contributions !== undefined) {
    defineCloneProperty(clone, 'contributions', contributions);
  }

  return Object.freeze(clone) as unknown as ElthoriaPlayerPluginManifest;
}

const SEMANTIC_VERSION_PATTERN =
  /^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:-(?:0|[1-9][0-9]*|[0-9]*[A-Za-z-][0-9A-Za-z-]*)(?:\.(?:0|[1-9][0-9]*|[0-9]*[A-Za-z-][0-9A-Za-z-]*))*)?(?:\+[0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*)?$/;

export function isSemanticVersion(version: string): boolean {
  return SEMANTIC_VERSION_PATTERN.test(version);
}

export function compareSemanticVersions(left: string, right: string): number {
  const leftVersion = parseSemanticVersion(left);
  const rightVersion = parseSemanticVersion(right);
  for (let index = 0; index < 3; index += 1) {
    const difference = leftVersion.core[index] - rightVersion.core[index];
    if (difference !== 0) {
      return difference;
    }
  }

  if (leftVersion.prerelease.length === 0) {
    return rightVersion.prerelease.length === 0 ? 0 : 1;
  }
  if (rightVersion.prerelease.length === 0) {
    return -1;
  }

  const identifierCount = Math.max(
    leftVersion.prerelease.length,
    rightVersion.prerelease.length
  );
  for (let index = 0; index < identifierCount; index += 1) {
    const leftIdentifier = leftVersion.prerelease[index];
    const rightIdentifier = rightVersion.prerelease[index];
    if (leftIdentifier === undefined) {
      return -1;
    }
    if (rightIdentifier === undefined) {
      return 1;
    }
    if (leftIdentifier === rightIdentifier) {
      continue;
    }

    const leftNumber = numericIdentifier(leftIdentifier);
    const rightNumber = numericIdentifier(rightIdentifier);
    if (leftNumber !== undefined && rightNumber !== undefined) {
      return leftNumber - rightNumber;
    }
    if (leftNumber !== undefined) {
      return -1;
    }
    if (rightNumber !== undefined) {
      return 1;
    }
    return leftIdentifier < rightIdentifier ? -1 : 1;
  }
  return 0;
}

function parseSemanticVersion(version: string): {
  readonly core: readonly number[];
  readonly prerelease: readonly string[];
} {
  if (!isSemanticVersion(version)) {
    throw new Error(`Invalid semantic version: ${version}.`);
  }
  const withoutBuild = version.split('+', 1)[0];
  const [core, prerelease = ''] = withoutBuild.split('-', 2);
  return {
    core: core.split('.').map(part => Number.parseInt(part, 10)),
    prerelease: prerelease ? prerelease.split('.') : []
  };
}

function numericIdentifier(identifier: string): number | undefined {
  return /^[0-9]+$/.test(identifier)
    ? Number.parseInt(identifier, 10)
    : undefined;
}

interface PropertyRead {
  readonly present: boolean;
  readonly data: boolean;
  readonly value: unknown;
}

interface ValidatedRequirements {
  readonly playerCoreApiVersion?: number;
  readonly pluginApiVersion?: number;
  readonly pluginStateApiVersion?: number;
  readonly worldSimulationReadApiVersion?: string;
  readonly worldSimulationCommandApiVersion?: string;
}

interface ValidatedDependency {
  readonly id?: string;
  readonly minimumVersion?: string;
}

interface UnknownRecord {
  readonly id?: unknown;
  readonly kind?: unknown;
  readonly placement?: unknown;
  readonly label?: unknown;
  readonly description?: unknown;
  readonly ariaLabel?: unknown;
  readonly order?: unknown;
  readonly action?: unknown;
  readonly commandId?: unknown;
  readonly payload?: unknown;
  readonly [key: string]: unknown;
}

function validateRequirements(
  pluginId: string,
  value: unknown,
  errors: string[]
): ValidatedRequirements | undefined {
  if (!isPlainRecord(value)) {
    errors.push(`Plugin "${pluginId}" requirements must be an object.`);
    return undefined;
  }

  validateSupportedOwnKeys(
    value,
    [
      'playerCoreApiVersion',
      'pluginApiVersion',
      'pluginStateApiVersion',
      'worldSimulationReadApiVersion',
      'worldSimulationCommandApiVersion'
    ],
    `Plugin "${pluginId}" requirements`,
    errors
  );
  const playerCoreApiVersion = readOwnDataProperty(
    value,
    'playerCoreApiVersion',
    `Plugin "${pluginId}" requirements`,
    errors
  ).value;
  const pluginApiVersion = readOwnDataProperty(
    value,
    'pluginApiVersion',
    `Plugin "${pluginId}" requirements`,
    errors
  ).value;
  const pluginStateApiVersion = readOwnDataProperty(
    value,
    'pluginStateApiVersion',
    `Plugin "${pluginId}" requirements`,
    errors
  ).value;
  const worldSimulationReadApiVersion = readOwnDataProperty(
    value,
    'worldSimulationReadApiVersion',
    `Plugin "${pluginId}" requirements`,
    errors
  ).value;
  const worldSimulationCommandApiVersion = readOwnDataProperty(
    value,
    'worldSimulationCommandApiVersion',
    `Plugin "${pluginId}" requirements`,
    errors
  ).value;

  if (
    typeof playerCoreApiVersion !== 'number'
    || !Number.isFinite(playerCoreApiVersion)
  ) {
    errors.push(`Plugin "${pluginId}" requirements.playerCoreApiVersion must be a finite number.`);
  }
  if (
    typeof pluginApiVersion !== 'number'
    || !Number.isFinite(pluginApiVersion)
  ) {
    errors.push(`Plugin "${pluginId}" requirements.pluginApiVersion must be a finite number.`);
  }
  if (
    pluginStateApiVersion !== undefined
    && (
      typeof pluginStateApiVersion !== 'number'
      || !Number.isFinite(pluginStateApiVersion)
    )
  ) {
    errors.push(
      `Plugin "${pluginId}" requirements.pluginStateApiVersion must be a finite number when provided.`
    );
  }

  const validateApiVersion = (apiVersion: unknown, field: string): string | undefined => {
    if (apiVersion === undefined) {
      return undefined;
    }
    if (typeof apiVersion !== 'string' || !apiVersion.trim()) {
      errors.push(
        `Plugin "${pluginId}" requirements.${field} must be a non-empty string when provided.`
      );
      return undefined;
    }
    return apiVersion;
  };

  return {
    playerCoreApiVersion:
      typeof playerCoreApiVersion === 'number' && Number.isFinite(playerCoreApiVersion)
        ? playerCoreApiVersion
        : undefined,
    pluginApiVersion:
      typeof pluginApiVersion === 'number' && Number.isFinite(pluginApiVersion)
        ? pluginApiVersion
        : undefined,
    pluginStateApiVersion:
      typeof pluginStateApiVersion === 'number'
      && Number.isFinite(pluginStateApiVersion)
        ? pluginStateApiVersion
        : undefined,
    worldSimulationReadApiVersion: validateApiVersion(
      worldSimulationReadApiVersion,
      'worldSimulationReadApiVersion'
    ),
    worldSimulationCommandApiVersion: validateApiVersion(
      worldSimulationCommandApiVersion,
      'worldSimulationCommandApiVersion'
    )
  };
}

function validateDependencies(
  pluginId: string,
  value: unknown,
  errors: string[]
): readonly ValidatedDependency[] {
  if (value === undefined) {
    return [];
  }

  const values = getStandardArrayElements(
    value,
    `Plugin "${pluginId}" dependencies`,
    errors
  );
  if (!values) {
    return [];
  }

  const dependencies: ValidatedDependency[] = [];
  const dependencyIds = new Set<string>();
  for (let index = 0; index < values.length; index += 1) {
    const label = `Plugin "${pluginId}" dependency at index ${index}`;
    const dependency = values[index];
    if (!isPlainRecord(dependency)) {
      errors.push(`${label} must be an object.`);
      continue;
    }

    validateSupportedOwnKeys(
      dependency,
      ['id', 'minimumVersion'],
      label,
      errors
    );
    const id = readOwnDataProperty(dependency, 'id', label, errors).value;
    const minimumVersion = readOwnDataProperty(
      dependency,
      'minimumVersion',
      label,
      errors
    ).value;
    const dependencyId = typeof id === 'string' && id.trim() ? id : undefined;
    const dependencyMinimumVersion =
      typeof minimumVersion === 'string' && minimumVersion.trim()
        ? minimumVersion
        : undefined;

    if (dependencyId === undefined) {
      errors.push(`${label} requires a non-empty id.`);
    }
    if (minimumVersion !== undefined && dependencyMinimumVersion === undefined) {
      errors.push(`${label} minimumVersion must be a non-empty string when provided.`);
    } else if (
      dependencyMinimumVersion
      && !isSemanticVersion(dependencyMinimumVersion)
    ) {
      errors.push(
        `Plugin dependency "${dependencyId ?? '<unknown>'}" must use a semantic minimumVersion.`
      );
    }

    if (dependencyId) {
      if (dependencyIds.has(dependencyId)) {
        errors.push(`Plugin "${pluginId}" declares duplicate dependencies.`);
      }
      dependencyIds.add(dependencyId);
      if (dependencyId === pluginId) {
        errors.push(`Plugin "${pluginId}" cannot depend on itself.`);
      }
    }

    dependencies.push({
      id: dependencyId,
      minimumVersion: dependencyMinimumVersion
    });
  }

  return dependencies;
}

function validateContributions(
  pluginId: string,
  value: unknown,
  errors: string[]
): readonly string[] {
  if (value === undefined) {
    return [];
  }
  if (!isPlainRecord(value)) {
    errors.push(`Plugin "${pluginId}" contributions must be an object.`);
    return [];
  }

  validateNoSymbolKeys(value, `Plugin "${pluginId}" contributions`, errors);
  validateSupportedOwnKeys(
    value,
    ['commands', 'events', 'integrations', 'capabilities', 'uiContributions'],
    `Plugin "${pluginId}" contributions`,
    errors
  );

  const commandIds = validateStringArray(
    readOwnDataProperty(
      value,
      'commands',
      `Plugin "${pluginId}" contributions`,
      errors
    ).value,
    `Plugin "${pluginId}" contributions.commands`,
    errors
  );
  validateStringArray(
    readOwnDataProperty(
      value,
      'events',
      `Plugin "${pluginId}" contributions`,
      errors
    ).value,
    `Plugin "${pluginId}" contributions.events`,
    errors
  );
  validateStringArray(
    readOwnDataProperty(
      value,
      'integrations',
      `Plugin "${pluginId}" contributions`,
      errors
    ).value,
    `Plugin "${pluginId}" contributions.integrations`,
    errors
  );
  validateStringArray(
    readOwnDataProperty(
      value,
      'capabilities',
      `Plugin "${pluginId}" contributions`,
      errors
    ).value,
    `Plugin "${pluginId}" contributions.capabilities`,
    errors
  );
  validateUiContributions(
    pluginId,
    readOwnDataProperty(
      value,
      'uiContributions',
      `Plugin "${pluginId}" contributions`,
      errors
    ).value,
    commandIds,
    errors
  );

  return commandIds;
}

function validateUiContributions(
  pluginId: string,
  value: unknown,
  commandIds: readonly string[],
  errors: string[]
): void {
  if (value === undefined) {
    return;
  }
  const values = getStandardArrayElements(
    value,
    `Plugin "${pluginId}" contributions.uiContributions`,
    errors
  );
  if (!values) {
    return;
  }

  const ids = new Set<string>();
  for (let index = 0; index < values.length; index += 1) {
    const label = `Plugin "${pluginId}" UI contribution at index ${index}`;
    const contribution = values[index];
    if (!isPlainRecord(contribution)) {
      errors.push(`${label} must be an object.`);
      continue;
    }

    validateSupportedOwnKeys(
      contribution,
      ['id', 'kind', 'placement', 'label', 'description', 'ariaLabel', 'order', 'action'],
      label,
      errors
    );
    const id = readOwnDataProperty(contribution, 'id', label, errors).value;
    const kind = readOwnDataProperty(contribution, 'kind', label, errors).value;
    const placement = readOwnDataProperty(contribution, 'placement', label, errors).value;
    const labelValue = readOwnDataProperty(contribution, 'label', label, errors).value;
    const description = readOwnDataProperty(contribution, 'description', label, errors).value;
    const ariaLabel = readOwnDataProperty(contribution, 'ariaLabel', label, errors).value;
    const order = readOwnDataProperty(contribution, 'order', label, errors).value;
    const action = readOwnDataProperty(contribution, 'action', label, errors).value;

    if (typeof id !== 'string' || !id.trim()) {
      errors.push(`${label} requires a non-empty id.`);
    } else if (ids.has(id)) {
      errors.push(`Plugin "${pluginId}" declares duplicate UI contribution id "${id}".`);
    } else {
      ids.add(id);
    }
    if (kind !== 'action') {
      errors.push(`${label} must use kind "action".`);
    }
    if (
      placement !== 'scene-header'
      && placement !== 'scene-command-panel'
      && placement !== 'scene-footer-actions'
    ) {
      errors.push(`${label} has an unsupported placement.`);
    }
    validateRequiredString(labelValue, `${label} label`, errors);
    validateOptionalString(description, `${label} description`, errors);
    validateOptionalString(ariaLabel, `${label} ariaLabel`, errors);

    if (
      order !== undefined
      && (
        typeof order !== 'number'
        || !Number.isFinite(order)
        || order < ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MIN
        || order > ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MAX
      )
    ) {
      errors.push(
        `${label} order must be a finite number between ${ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MIN} and ${ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MAX}.`
      );
    }

    if (!isPlainRecord(action)) {
      errors.push(`${label} requires an action object.`);
      continue;
    }

    validateSupportedOwnKeys(
      action,
      ['kind', 'commandId', 'payload'],
      `${label} action`,
      errors
    );
    const actionKind = readOwnDataProperty(action, 'kind', `${label} action`, errors).value;
    const commandId = readOwnDataProperty(
      action,
      'commandId',
      `${label} action`,
      errors
    ).value;
    const payload = readOwnDataProperty(
      action,
      'payload',
      `${label} action`,
      errors
    );

    if (actionKind !== 'command') {
      errors.push(`${label} action must use kind "command".`);
    }
    validateRequiredString(commandId, `${label} action commandId`, errors);
    if (typeof commandId === 'string' && !commandIds.includes(commandId)) {
      errors.push(
        `${label} action command "${commandId}" is not listed in contributions.commands.`
      );
    }
    if (payload.present && payload.data) {
      if (payload.value === undefined) {
        errors.push(`${label} action payload must not be undefined.`);
      } else {
        validateJsonValue(payload.value, `${label} action payload`, new Set(), errors);
      }
    }
  }
}

function validateStringArray(
  value: unknown,
  label: string,
  errors: string[]
): readonly string[] {
  if (value === undefined) {
    return [];
  }
  const values = getStandardArrayElements(value, label, errors);
  if (!values) {
    return [];
  }

  const strings: string[] = [];
  for (let index = 0; index < values.length; index += 1) {
    const item = values[index];
    if (typeof item !== 'string' || !item.trim()) {
      errors.push(`${label} must contain non-empty strings.`);
      continue;
    }
    strings.push(item);
  }
  if (new Set(strings).size !== strings.length) {
    errors.push(`${label} must not contain duplicate values.`);
  }
  return strings;
}

function validateRequiredString(
  value: unknown,
  label: string,
  errors: string[]
): void {
  if (typeof value !== 'string' || !value.trim()) {
    errors.push(`${label} must be a non-empty string.`);
  }
}

function validateOptionalString(
  value: unknown,
  label: string,
  errors: string[]
): void {
  if (value !== undefined && typeof value !== 'string') {
    errors.push(`${label} must be a string when provided.`);
  }
}

function validateJsonValue(
  value: unknown,
  label: string,
  ancestors: Set<object>,
  errors: string[]
): void {
  if (value === undefined) {
    errors.push(`${label} must not be undefined.`);
    return;
  }
  if (value === null || typeof value === 'string' || typeof value === 'boolean') {
    return;
  }
  if (typeof value === 'number') {
    if (!Number.isFinite(value)) {
      errors.push(`${label} must contain only finite numbers.`);
    }
    return;
  }
  if (typeof value !== 'object') {
    errors.push(`${label} must be JSON-safe.`);
    return;
  }
  if (ancestors.has(value)) {
    errors.push(`${label} must not contain cycles.`);
    return;
  }
  ancestors.add(value);

  const arrayValue = safeIsArray(value);
  if (arrayValue === undefined) {
    errors.push(`${label} could not be inspected safely.`);
    ancestors.delete(value);
    return;
  }

  if (arrayValue) {
    const values = getStandardArrayElements(value, label, errors);
    if (values) {
      for (let index = 0; index < values.length; index += 1) {
        validateJsonValue(values[index], `${label}[${index}]`, ancestors, errors);
      }
    }
  } else if (!isPlainRecord(value)) {
    errors.push(`${label} must contain only plain objects and arrays.`);
  } else {
    const keys = getOwnPropertyKeys(value, label, errors);
    if (keys) {
      for (const key of keys) {
        if (typeof key !== 'string') {
          errors.push(`${label} must not contain symbol keys.`);
          continue;
        }
        const property = readOwnDataProperty(value, key, label, errors);
        if (property.present && property.data) {
          validateJsonValue(property.value, `${label}.${key}`, ancestors, errors);
        }
      }
    }
  }

  ancestors.delete(value);
}

function getStandardArrayElements(
  value: unknown,
  label: string,
  errors: string[]
): readonly unknown[] | undefined {
  const arrayValue = safeIsArray(value);
  if (arrayValue === undefined) {
    errors.push(`${label} could not be inspected safely.`);
    return undefined;
  }
  if (!arrayValue) {
    errors.push(`${label} must be an array.`);
    return undefined;
  }
  const array = value as readonly unknown[];
  if (safeGetPrototype(array) !== Array.prototype) {
    errors.push(`${label} must use the standard Array prototype.`);
    return undefined;
  }

  const keys = getOwnPropertyKeys(array, label, errors);
  if (!keys) {
    return undefined;
  }
  const lengthProperty = readOwnDataProperty(array, 'length', label, errors);
  if (
    !lengthProperty.data
    || typeof lengthProperty.value !== 'number'
    || !Number.isInteger(lengthProperty.value)
    || lengthProperty.value < 0
    || lengthProperty.value > 0xffffffff
  ) {
    errors.push(`${label} must have a valid array length.`);
    return undefined;
  }

  const length = lengthProperty.value;
  const indexedValues = new Map<number, unknown>();
  let valid = true;
  for (const key of keys) {
    if (typeof key !== 'string') {
      errors.push(`${label} must not contain symbol keys.`);
      valid = false;
      continue;
    }
    if (key === 'length') {
      continue;
    }
    if (!isCanonicalArrayIndexKey(key) || Number(key) >= length) {
      errors.push(`${label} has unsupported own key "${key}".`);
      valid = false;
      continue;
    }

    const index = Number(key);
    const property = readOwnDataProperty(array, key, label, errors);
    if (!property.present || !property.data) {
      valid = false;
      continue;
    }
    indexedValues.set(index, property.value);
  }

  if (indexedValues.size !== length) {
    errors.push(`${label} must not be sparse.`);
    valid = false;
  }
  if (!valid) {
    return undefined;
  }

  const values: unknown[] = [];
  for (let index = 0; index < length; index += 1) {
    values.push(indexedValues.get(index));
  }
  return values;
}

function isCanonicalArrayIndexKey(key: string): boolean {
  const index = Number(key);
  return Number.isInteger(index)
    && index >= 0
    && index < 0xffffffff
    && String(index) === key;
}

function validateSupportedOwnKeys(
  value: object,
  allowed: readonly string[],
  label: string,
  errors: string[]
): void {
  const keys = getOwnPropertyKeys(value, label, errors);
  if (!keys) {
    return;
  }
  for (const key of keys) {
    if (typeof key !== 'string') {
      errors.push(`${label} must not contain symbol keys.`);
    } else if (!allowed.includes(key)) {
      errors.push(`${label} has unsupported field "${key}".`);
    }
  }
}

function validateNoSymbolKeys(
  value: object,
  label: string,
  errors: string[]
): void {
  const keys = getOwnPropertyKeys(value, label, errors);
  if (!keys) {
    return;
  }
  for (const key of keys) {
    if (typeof key !== 'string') {
      errors.push(`${label} must not contain symbol keys.`);
      return;
    }
  }
}

function getOwnPropertyKeys(
  value: object,
  label: string,
  errors: string[]
): readonly (string | symbol)[] | undefined {
  try {
    return Reflect.ownKeys(value) as (string | symbol)[];
  } catch {
    errors.push(`${label} could not be inspected safely.`);
    return undefined;
  }
}

function readOwnDataProperty(
  value: object,
  key: string,
  label: string,
  errors: string[]
): PropertyRead {
  let descriptor: PropertyDescriptor | undefined;
  try {
    descriptor = Object.getOwnPropertyDescriptor(value, key);
  } catch {
    errors.push(`${label}.${key} could not be inspected safely.`);
    return { present: true, data: false, value: undefined };
  }
  if (!descriptor) {
    return { present: false, data: false, value: undefined };
  }
  if (!('value' in descriptor)) {
    errors.push(`${label}.${key} must be a data property.`);
    return { present: true, data: false, value: undefined };
  }
  return { present: true, data: true, value: descriptor.value };
}

function getOwnDataValue(value: UnknownRecord, key: string): unknown {
  const descriptor = Object.getOwnPropertyDescriptor(value, key);
  return descriptor && 'value' in descriptor ? descriptor.value : undefined;
}

function cloneContributions(
  value: unknown
): ElthoriaPlayerPluginContributions | undefined {
  if (value === undefined) {
    return undefined;
  }
  const source = value as UnknownRecord;
  const clone: Record<string, unknown> = {};
  const stringArrayFields = ['commands', 'events', 'integrations', 'capabilities'] as const;
  for (const field of stringArrayFields) {
    const items = getOwnDataValue(source, field);
    if (items !== undefined) {
      defineCloneProperty(clone, field, cloneStringArray(items as readonly string[]));
    }
  }

  const uiContributions = getOwnDataValue(source, 'uiContributions');
  if (uiContributions !== undefined) {
    const values = getStandardArrayElements(uiContributions, 'uiContributions', []);
    if (!values) {
      throw new Error('Cannot clone invalid UI contributions.');
    }
    const clonedValues: ElthoriaPlayerUiContribution[] = [];
    for (let index = 0; index < values.length; index += 1) {
      clonedValues.push(
        cloneUiContribution(values[index] as ElthoriaPlayerUiContribution)
      );
    }
    defineCloneProperty(clone, 'uiContributions', Object.freeze(clonedValues));
  }

  return Object.freeze(clone) as ElthoriaPlayerPluginContributions;
}

function cloneDependencies(
  value: unknown
): readonly ElthoriaPlayerPluginDependency[] | undefined {
  if (value === undefined) {
    return undefined;
  }
  const values = getStandardArrayElements(value, 'dependencies', []);
  if (!values) {
    throw new Error('Cannot clone invalid dependencies.');
  }

  const clonedValues: ElthoriaPlayerPluginDependency[] = [];
  for (let index = 0; index < values.length; index += 1) {
    const source = values[index] as UnknownRecord;
    const clone: Record<string, unknown> = {};
    const id = getOwnDataValue(source, 'id');
    if (id !== undefined) {
      defineCloneProperty(clone, 'id', id);
    }
    const minimumVersion = getOwnDataValue(source, 'minimumVersion');
    if (minimumVersion !== undefined) {
      defineCloneProperty(clone, 'minimumVersion', minimumVersion);
    }
    clonedValues.push(
      Object.freeze(clone) as unknown as ElthoriaPlayerPluginDependency
    );
  }
  return Object.freeze(clonedValues);
}

function cloneStringArray(
  values: readonly string[] | undefined
): readonly string[] | undefined {
  if (values === undefined) {
    return undefined;
  }
  const sourceValues = getStandardArrayElements(values, 'string array', []);
  if (!sourceValues) {
    throw new Error('Cannot clone invalid string array.');
  }
  const clone: string[] = [];
  for (let index = 0; index < sourceValues.length; index += 1) {
    clone.push(sourceValues[index] as string);
  }
  return Object.freeze(clone);
}

function cloneUiContribution(
  contribution: ElthoriaPlayerUiContribution
): ElthoriaPlayerUiContribution {
  const source = contribution as unknown as UnknownRecord;
  const action = getOwnDataValue(source, 'action') as UnknownRecord;
  const clone: Record<string, unknown> = {};
  defineCloneProperty(clone, 'id', getOwnDataValue(source, 'id'));
  defineCloneProperty(clone, 'kind', getOwnDataValue(source, 'kind'));
  defineCloneProperty(clone, 'placement', getOwnDataValue(source, 'placement'));
  defineCloneProperty(clone, 'label', getOwnDataValue(source, 'label'));

  const description = getOwnDataValue(source, 'description');
  if (description !== undefined) {
    defineCloneProperty(clone, 'description', description);
  }
  const ariaLabel = getOwnDataValue(source, 'ariaLabel');
  if (ariaLabel !== undefined) {
    defineCloneProperty(clone, 'ariaLabel', ariaLabel);
  }
  const order = getOwnDataValue(source, 'order');
  if (order !== undefined) {
    defineCloneProperty(clone, 'order', order);
  }

  const clonedAction: Record<string, unknown> = {};
  defineCloneProperty(clonedAction, 'kind', getOwnDataValue(action, 'kind'));
  defineCloneProperty(clonedAction, 'commandId', getOwnDataValue(action, 'commandId'));
  const payload = getOwnDataValue(action, 'payload');
  if (payload !== undefined) {
    defineCloneProperty(
      clonedAction,
      'payload',
      cloneJsonValue(payload as ElthoriaJsonValue)
    );
  }
  defineCloneProperty(clone, 'action', Object.freeze(clonedAction));
  return Object.freeze(clone) as unknown as ElthoriaPlayerUiContribution;
}

function cloneJsonValue(value: ElthoriaJsonValue): ElthoriaJsonValue {
  const arrayValue = safeIsArray(value);
  if (arrayValue === undefined) {
    throw new Error('Cannot inspect JSON value safely.');
  }
  if (arrayValue) {
    const values = getStandardArrayElements(value, 'JSON array', []);
    if (!values) {
      throw new Error('Cannot clone invalid JSON array.');
    }
    const clone: ElthoriaJsonValue[] = [];
    for (let index = 0; index < values.length; index += 1) {
      clone.push(cloneJsonValue(values[index] as ElthoriaJsonValue));
    }
    return Object.freeze(clone);
  }
  if (typeof value === 'object' && value !== null) {
    const prototype = safeGetPrototype(value);
    if (prototype !== Object.prototype && prototype !== null) {
      throw new Error('Cannot clone a non-plain JSON object.');
    }
    const clone = Object.create(prototype) as Record<string, ElthoriaJsonValue>;
    const keys = Reflect.ownKeys(value);
    for (const key of keys) {
      if (typeof key !== 'string') {
        throw new Error('Cannot clone JSON values with symbol keys.');
      }
      const descriptor = Object.getOwnPropertyDescriptor(value, key);
      if (!descriptor || !('value' in descriptor)) {
        throw new Error('Cannot clone JSON values with accessors.');
      }
      defineCloneProperty(
        clone,
        key,
        cloneJsonValue(descriptor.value as ElthoriaJsonValue)
      );
    }
    return Object.freeze(clone);
  }
  return value;
}

function defineCloneProperty(
  target: Record<string, unknown>,
  key: string,
  value: unknown
): void {
  Object.defineProperty(target, key, {
    configurable: true,
    enumerable: true,
    value,
    writable: true
  });
}

function safeIsArray(value: unknown): boolean | undefined {
  try {
    return Array.isArray(value);
  } catch {
    return undefined;
  }
}

function safeGetPrototype(value: object): object | null | undefined {
  try {
    return Object.getPrototypeOf(value);
  } catch {
    return undefined;
  }
}

function isPlainRecord(value: unknown): value is UnknownRecord {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const arrayValue = safeIsArray(value);
  if (arrayValue !== false) {
    return false;
  }
  const prototype = safeGetPrototype(value);
  return prototype === Object.prototype || prototype === null;
}

function compareRequiredVersion(
  errors: string[],
  pluginId: string,
  label: string,
  required: string | undefined,
  actual: string | undefined
): void {
  if (required && required !== actual) {
    errors.push(
      `Plugin "${pluginId}" requires ${label} ${required}; host provides ${actual ?? 'none'}.`
    );
  }
}