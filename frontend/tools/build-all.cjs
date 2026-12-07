'use strict';

const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const { buildSync } = require('esbuild');
const ts = require('typescript');

const root = path.resolve(__dirname, '..');

const SDK_SPECS = [
  {
    dir: 'world-travel',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: ['rxjs', 'rxjs/*']
  },
  {
    dir: 'world-simulation-api',
    entries: [
      { name: 'index', src: 'src/api/index.ts' },
      { name: 'read-api', src: 'src/read-api/index.ts' },
      { name: 'command-api', src: 'src/command-api/index.ts' },
      { name: 'reasoning-api', src: 'src/reasoning-api/index.ts' },
      { name: 'contracts', src: 'src/contracts/index.ts' }
    ],
    external: ['rxjs', 'rxjs/*', '@elthoria/world-travel']
  },
  {
    dir: 'world-simulation-http',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: ['rxjs', 'rxjs/*', '@elthoria/world-travel', '@elthoria/world-simulation-api', '@elthoria/world-simulation-api/*']
  },
  {
    dir: 'hex-board',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: []
  },
  {
    dir: 'hex-board-view',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: []
  },
  {
    dir: 'tactical-grid',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: []
  },
  {
    dir: 'tactical-grid-view',
    entries: [
      { name: 'index', src: 'src/index.ts' },
      { name: 'custom-element', src: 'src/custom-element.ts' }
    ],
    external: ['@elthoria/tactical-grid']
  },
  {
    dir: 'scene-journal',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: ['rxjs', 'rxjs/*']
  },
  {
    dir: 'media',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: []
  },
  {
    dir: 'oracle',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: ['rxjs', 'rxjs/*']
  },
  {
    dir: 'quest-generation',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: ['rxjs', 'rxjs/*']
  },
  {
    dir: 'world-lore',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: ['rxjs', 'rxjs/*']
  },
  {
    dir: 'entity-authoring',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: ['rxjs', 'rxjs/*']
  },
  {
    dir: 'player-core',
    entries: [
      { name: 'index', src: 'src/index.ts' },
      { name: 'plugin', src: 'src/plugin/index.ts' },
      { name: 'plugin-host', src: 'src/plugin-host/index.ts' }
    ],
    external: [
      'rxjs',
      'rxjs/*',
      '@elthoria/integration-runtime',
      '@elthoria/media',
      '@elthoria/scene-journal',
      '@elthoria/world-simulation-api',
      '@elthoria/world-simulation-api/*',
      '@elthoria/world-travel'
    ]
  },
  {
    dir: 'scene-recap-extension',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: [
      '@elthoria/integration-runtime',
      '@elthoria/player-core',
      '@elthoria/player-core/*',
      '@elthoria/world-simulation-api',
      '@elthoria/world-simulation-api/*'
    ]
  },
  {
    dir: 'session-export-integration',
    entries: [{ name: 'index', src: 'src/index.ts' }],
    external: [
      '@elthoria/integration-runtime',
      '@elthoria/player-core',
      '@elthoria/player-core/*',
      '@elthoria/world-simulation-api',
      '@elthoria/world-simulation-api/*'
    ]
  }
];

const WORKSPACE_TYPE_PATHS = {
  '@elthoria/integration-runtime': ['packages/integration-runtime/dist/index.d.ts'],
  '@elthoria/world-travel': ['packages/world-travel/dist/types/index.d.ts'],
  '@elthoria/world-simulation-api': ['packages/world-simulation-api/dist/types/api/index.d.ts'],
  '@elthoria/world-simulation-api/read-api': ['packages/world-simulation-api/dist/types/read-api/index.d.ts'],
  '@elthoria/world-simulation-api/command-api': ['packages/world-simulation-api/dist/types/command-api/index.d.ts'],
  '@elthoria/world-simulation-api/reasoning-api': ['packages/world-simulation-api/dist/types/reasoning-api/index.d.ts'],
  '@elthoria/world-simulation-api/contracts': ['packages/world-simulation-api/dist/types/contracts/index.d.ts'],
  '@elthoria/world-simulation-http': ['packages/world-simulation-http/dist/types/index.d.ts'],
  '@elthoria/hex-board': ['packages/hex-board/dist/types/index.d.ts'],
  '@elthoria/hex-board-view': ['packages/hex-board-view/dist/types/index.d.ts'],
  '@elthoria/tactical-grid': ['packages/tactical-grid/dist/types/index.d.ts'],
  '@elthoria/tactical-grid-view': ['packages/tactical-grid-view/dist/types/index.d.ts'],
  '@elthoria/tactical-grid-view/custom-element': ['packages/tactical-grid-view/dist/types/custom-element.d.ts'],
  '@elthoria/scene-journal': ['packages/scene-journal/dist/types/index.d.ts'],
  '@elthoria/media': ['packages/media/dist/types/index.d.ts'],
  '@elthoria/oracle': ['packages/oracle/dist/types/index.d.ts'],
  '@elthoria/quest-generation': ['packages/quest-generation/dist/types/index.d.ts'],
  '@elthoria/world-lore': ['packages/world-lore/dist/types/index.d.ts'],
  '@elthoria/entity-authoring': ['packages/entity-authoring/dist/types/index.d.ts'],
  '@elthoria/player-core': ['packages/player-core/dist/types/index.d.ts'],
  '@elthoria/player-core/plugin': ['packages/player-core/dist/types/plugin/index.d.ts'],
  '@elthoria/player-core/plugin-host': ['packages/player-core/dist/types/plugin-host/index.d.ts'],
  '@elthoria/scene-recap-extension': ['packages/scene-recap-extension/dist/types/index.d.ts'],
  '@elthoria/session-export-integration': ['packages/session-export-integration/dist/types/index.d.ts']
};

function ensureIntegrationRuntimeBuilt() {
  const runtimeDir = path.join(root, 'packages', 'integration-runtime');
  const distIndex = path.join(runtimeDir, 'dist', 'index.js');
  const distTypes = path.join(runtimeDir, 'dist', 'index.d.ts');
  if (fs.existsSync(distIndex) && fs.existsSync(distTypes)) {
    return;
  }
  execFileSync(process.execPath, [path.join(runtimeDir, 'tools', 'build.cjs')], {
    cwd: runtimeDir,
    stdio: 'inherit'
  });
}

function listTsFiles(dir) {
  const results = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      results.push(...listTsFiles(full));
    } else if (
      entry.isFile() &&
      entry.name.endsWith('.ts') &&
      !entry.name.endsWith('.d.ts') &&
      !entry.name.endsWith('.spec.ts')
    ) {
      results.push(full);
    }
  }
  return results;
}

function emitTypes(pkgDir, srcDir, typesOutDir) {
  const files = listTsFiles(srcDir);
  const options = {
    target: ts.ScriptTarget.ES2022,
    module: ts.ModuleKind.ES2022,
    moduleResolution: ts.ModuleResolutionKind.Bundler,
    lib: ['lib.es2022.d.ts', 'lib.dom.d.ts', 'lib.dom.iterable.d.ts'],
    strict: true,
    skipLibCheck: true,
    useDefineForClassFields: false,
    declaration: true,
    emitDeclarationOnly: true,
    rootDir: srcDir,
    outDir: typesOutDir,
    baseUrl: root,
    paths: WORKSPACE_TYPE_PATHS
  };
  const program = ts.createProgram(files, options);
  const emitResult = program.emit();
  const diagnostics = ts.getPreEmitDiagnostics(program).concat(emitResult.diagnostics);
  if (diagnostics.length > 0) {
    const formatted = ts.formatDiagnosticsWithColorAndContext(diagnostics, {
      getCanonicalFileName: file => file,
      getCurrentDirectory: () => pkgDir,
      getNewLine: () => '\n'
    });
    throw new Error('TypeScript check failed for ' + path.basename(pkgDir) + ':\n' + formatted);
  }
}

function buildSdk(spec) {
  const pkgDir = path.join(root, 'packages', spec.dir);
  const srcDir = path.join(pkgDir, 'src');
  const distDir = path.join(pkgDir, 'dist');
  const typesDir = path.join(distDir, 'types');
  fs.rmSync(distDir, { recursive: true, force: true });
  fs.mkdirSync(distDir, { recursive: true });

  for (const entry of spec.entries) {
    const entryPoint = path.join(pkgDir, entry.src);
    buildSync({
      absWorkingDir: pkgDir,
      entryPoints: [entryPoint],
      outfile: path.join(distDir, entry.name + '.js'),
      bundle: true,
      platform: 'neutral',
      format: 'esm',
      target: 'es2022',
      charset: 'utf8',
      legalComments: 'none',
      external: spec.external,
      tsconfigRaw: { compilerOptions: { useDefineForClassFields: false } }
    });
    buildSync({
      absWorkingDir: pkgDir,
      entryPoints: [entryPoint],
      outfile: path.join(distDir, entry.name + '.cjs'),
      bundle: true,
      platform: 'node',
      format: 'cjs',
      target: 'es2022',
      charset: 'utf8',
      legalComments: 'none',
      external: spec.external,
      tsconfigRaw: { compilerOptions: { useDefineForClassFields: false } }
    });
  }

  emitTypes(pkgDir, srcDir, typesDir);
}

function artifact(packageName, exportName = '.') {
  const directory = path.join(root, 'packages', packageName);
  const manifest = JSON.parse(fs.readFileSync(path.join(directory, 'package.json'), 'utf8'));
  const entry = manifest.exports?.[exportName];
  const target = typeof entry === 'string' ? entry : entry?.import ?? entry?.default;
  if (typeof target !== 'string' || !target.startsWith('./dist/') || target.includes('..')) {
    throw new Error('Compiled manifest export required: ' + manifest.name + ' ' + exportName);
  }
  const file = path.resolve(directory, target);
  if (!fs.existsSync(file) || !fs.statSync(file).isFile()) {
    throw new Error('Missing compiled artifact ' + file + '; build SDKs first. No source fallback.');
  }
  return file;
}

function compiledAliases() {
  return {
    '@elthoria/integration-runtime': artifact('integration-runtime'),
    '@elthoria/hex-board': artifact('hex-board'),
    '@elthoria/hex-board-view': artifact('hex-board-view'),
    '@elthoria/tactical-grid': artifact('tactical-grid'),
    '@elthoria/tactical-grid-view/custom-element': artifact('tactical-grid-view', './custom-element'),
    '@elthoria/tactical-grid-view/browser': artifact('tactical-grid-view', './browser'),
    '@elthoria/tactical-grid-view': artifact('tactical-grid-view'),
    '@elthoria/world-simulation-api/reasoning-api': artifact('world-simulation-api', './reasoning-api'),
    '@elthoria/world-simulation-api/read-api': artifact('world-simulation-api', './read-api'),
    '@elthoria/world-simulation-api/command-api': artifact('world-simulation-api', './command-api'),
    '@elthoria/world-simulation-api/contracts': artifact('world-simulation-api', './contracts'),
    '@elthoria/world-simulation-api': artifact('world-simulation-api'),
    '@elthoria/world-simulation-http': artifact('world-simulation-http'),
    '@elthoria/world-travel': artifact('world-travel'),
    '@elthoria/scene-journal': artifact('scene-journal'),
    '@elthoria/media': artifact('media'),
    '@elthoria/oracle': artifact('oracle'),
    '@elthoria/quest-generation': artifact('quest-generation'),
    '@elthoria/world-lore': artifact('world-lore'),
    '@elthoria/entity-authoring': artifact('entity-authoring'),
    '@elthoria/player-core/plugin-host': artifact('player-core', './plugin-host'),
    '@elthoria/player-core/plugin': artifact('player-core', './plugin'),
    '@elthoria/player-core': artifact('player-core'),
    '@elthoria/scene-recap-extension': artifact('scene-recap-extension'),
    '@elthoria/session-export-integration': artifact('session-export-integration')
  };
}

function assertInputs(metafile) {
  for (const input of Object.keys(metafile.inputs)) {
    const file = path.resolve(root, input).replaceAll('\\', '/');
    if (/\/src\/app(?:\/|$)/.test(file) || /\/packages\/[^/]+\/src\//.test(file)) {
      throw new Error('App imported application or uncompiled package source: ' + input);
    }
    if (/\/node_modules\/@angular(?:\/|$)/.test(file)) {
      throw new Error('Angular runtime or compiler dependency is forbidden in elthoria-harness: ' + input);
    }
  }
}

function typecheckApp(appDir) {
  const srcDir = path.join(appDir, 'src');
  const files = listTsFiles(srcDir);
  const options = {
    target: ts.ScriptTarget.ES2022,
    module: ts.ModuleKind.ES2022,
    moduleResolution: ts.ModuleResolutionKind.Bundler,
    lib: ['lib.es2022.d.ts', 'lib.dom.d.ts', 'lib.dom.iterable.d.ts'],
    strict: true,
    skipLibCheck: true,
    useDefineForClassFields: false,
    noEmit: true,
    baseUrl: root,
    paths: WORKSPACE_TYPE_PATHS
  };
  const program = ts.createProgram(files, options);
  const diagnostics = ts.getPreEmitDiagnostics(program);
  if (diagnostics.length > 0) {
    const formatted = ts.formatDiagnosticsWithColorAndContext(diagnostics, {
      getCanonicalFileName: file => file,
      getCurrentDirectory: () => appDir,
      getNewLine: () => '\n'
    });
    throw new Error('TypeScript check failed for ' + path.basename(appDir) + ':\n' + formatted);
  }
}

function buildPlayPanels() {
  const appDir = path.join(root, 'apps/elthoria-play-panels');
  const outDir = path.join(appDir, 'dist');
  typecheckApp(appDir);
  const aliases = compiledAliases();
  const result = buildSync({
    absWorkingDir: root,
    entryPoints: [path.join(appDir, 'src/main.ts')],
    outfile: path.join(outDir, 'main.js'),
    bundle: true,
    write: false,
    metafile: true,
    platform: 'browser',
    format: 'esm',
    target: 'es2022',
    charset: 'utf8',
    legalComments: 'none',
    sourcemap: false,
    alias: aliases,
    tsconfigRaw: { compilerOptions: { useDefineForClassFields: false } }
  });
  assertInputs(result.metafile);
  fs.rmSync(outDir, { recursive: true, force: true });
  fs.mkdirSync(outDir, { recursive: true });
  for (const file of result.outputFiles) {
    fs.writeFileSync(file.path, file.contents);
  }
  for (const name of ['index.html', 'styles.css']) {
    fs.writeFileSync(path.join(outDir, name), fs.readFileSync(path.join(appDir, name)));
  }
  process.stdout.write('Built apps/elthoria-play-panels/dist (zero Angular, compiled SDK exports only)\n');
}

function buildHexBoardHost() {
  const appDir = path.join(root, 'apps/hex-board-host');
  const outDir = path.join(appDir, 'dist');
  typecheckApp(appDir);
  const aliases = compiledAliases();
  const result = buildSync({
    absWorkingDir: root,
    entryPoints: [path.join(appDir, 'src/main.ts')],
    outfile: path.join(outDir, 'main.js'),
    bundle: true,
    write: false,
    metafile: true,
    platform: 'browser',
    format: 'esm',
    target: 'es2022',
    charset: 'utf8',
    legalComments: 'none',
    sourcemap: false,
    alias: aliases,
    tsconfigRaw: { compilerOptions: { useDefineForClassFields: false } }
  });
  assertInputs(result.metafile);
  fs.rmSync(outDir, { recursive: true, force: true });
  fs.mkdirSync(outDir, { recursive: true });
  for (const file of result.outputFiles) {
    fs.writeFileSync(file.path, file.contents);
  }
  fs.writeFileSync(path.join(outDir, 'index.html'), fs.readFileSync(path.join(appDir, 'index.html')));
  process.stdout.write('Built apps/hex-board-host/dist (zero Angular, compiled SDK exports only)\n');
}

function buildTacticalBoardHost() {
  const appDir = path.join(root, 'apps/tactical-board-host');
  const outDir = path.join(appDir, 'dist');
  typecheckApp(appDir);
  const aliases = compiledAliases();
  const result = buildSync({
    absWorkingDir: root,
    entryPoints: [path.join(appDir, 'src/main.ts')],
    outfile: path.join(outDir, 'main.js'),
    bundle: true,
    write: false,
    metafile: true,
    platform: 'browser',
    format: 'esm',
    target: 'es2022',
    charset: 'utf8',
    legalComments: 'none',
    sourcemap: false,
    alias: aliases,
    tsconfigRaw: { compilerOptions: { useDefineForClassFields: false } }
  });
  assertInputs(result.metafile);
  fs.rmSync(outDir, { recursive: true, force: true });
  fs.mkdirSync(outDir, { recursive: true });
  for (const file of result.outputFiles) {
    fs.writeFileSync(file.path, file.contents);
  }
  fs.writeFileSync(path.join(outDir, 'index.html'), fs.readFileSync(path.join(appDir, 'index.html')));
  process.stdout.write('Built apps/tactical-board-host/dist (zero Angular, compiled SDK exports only)\n');
}

function buildEmbeddedSinglePlayer() {
  const appDir = path.join(root, 'apps/embedded-single-player');
  const outDir = path.join(appDir, 'dist');
  typecheckApp(appDir);
  const aliases = compiledAliases();
  const result = buildSync({
    absWorkingDir: root,
    entryPoints: [path.join(appDir, 'src/main.ts')],
    outfile: path.join(outDir, 'main.js'),
    bundle: true,
    write: false,
    metafile: true,
    platform: 'node',
    format: 'esm',
    target: 'es2022',
    charset: 'utf8',
    legalComments: 'none',
    sourcemap: false,
    alias: aliases,
    tsconfigRaw: { compilerOptions: { useDefineForClassFields: false } }
  });
  assertInputs(result.metafile);
  fs.rmSync(outDir, { recursive: true, force: true });
  fs.mkdirSync(outDir, { recursive: true });
  for (const file of result.outputFiles) {
    fs.writeFileSync(file.path, file.contents);
  }
  process.stdout.write('Built apps/embedded-single-player/dist (zero Angular, compiled SDK exports only)\n');
}

function buildAllSdks() {
  ensureIntegrationRuntimeBuilt();
  for (const spec of SDK_SPECS) {
    buildSdk(spec);
  }
  process.stdout.write('Built ' + SDK_SPECS.length + ' framework-neutral SDK packages under packages/*/dist\n');
}

function main() {
  const args = new Set(process.argv.slice(2));
  const buildAll = args.size === 0;
  if (buildAll || args.has('--sdks')) buildAllSdks();
  if (buildAll || args.has('--play-panels')) buildPlayPanels();
  if (buildAll || args.has('--hex-board-host')) buildHexBoardHost();
  if (buildAll || args.has('--tactical-board-host')) buildTacticalBoardHost();
  if (buildAll || args.has('--embedded-single-player')) buildEmbeddedSinglePlayer();
}

if (require.main === module) {
  main();
}

module.exports = {
  artifact,
  compiledAliases,
  assertInputs,
  buildAllSdks,
  buildPlayPanels,
  buildHexBoardHost,
  buildTacticalBoardHost,
  buildEmbeddedSinglePlayer
};
