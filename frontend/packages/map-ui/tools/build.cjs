'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { buildSync } = require('esbuild');
const sass = require('sass');

const packageRoot = path.resolve(__dirname, '..');
const frontendRoot = path.resolve(packageRoot, '..', '..');
const distRoot = path.join(packageRoot, 'dist');
const declarationRoot = path.join(distRoot, 'types');
const compiledEntrypoint = path.join(declarationRoot, 'index.js');
const bundleEntrypoint = path.join(distRoot, 'index.js');
const compilerConfigPath = path.join(packageRoot, 'tsconfig.build.json');

function removeCompiledJavaScript(directory) {
  for (const entry of fs.readdirSync(directory, { withFileTypes: true })) {
    const target = path.join(directory, entry.name);
    if (entry.isDirectory()) {
      removeCompiledJavaScript(target);
    } else if (entry.name.endsWith('.js') || entry.name.endsWith('.js.map')) {
      fs.unlinkSync(target);
    }
  }
}

async function main() {
  const ng = await import('@angular/compiler-cli');
  fs.rmSync(distRoot, { recursive: true, force: true });
  fs.mkdirSync(declarationRoot, { recursive: true });

  const { options, rootNames, errors } = ng.readConfiguration(compilerConfigPath);
  if (errors.length > 0) {
    throw new Error(ng.formatDiagnostics(errors));
  }
  const host = ng.createCompilerHost({ options });
  host.readResource = file => {
    if (file.endsWith('.scss')) {
      return sass.compile(file, {
        style: 'expanded',
        loadPaths: [path.dirname(file), path.join(packageRoot, 'src')]
      }).css;
    }
    return fs.readFileSync(file, 'utf8');
  };
  const result = ng.performCompilation({ rootNames, options, host });
  const fatal = result.diagnostics.filter(d => d.category === 1);
  if (fatal.length > 0) {
    throw new Error(ng.formatDiagnostics(fatal));
  }
  if (!fs.existsSync(compiledEntrypoint)) {
    throw new Error('Angular compilation did not emit @elthoria/map-ui entrypoint.');
  }

  buildSync({
    entryPoints: [compiledEntrypoint],
    outfile: bundleEntrypoint,
    bundle: true,
    charset: 'utf8',
    alias: {
      '@elthoria/hex-board': path.join(frontendRoot, 'packages/hex-board/dist/index.js'),
      '@elthoria/hex-board-view': path.join(frontendRoot, 'packages/hex-board-view/dist/index.js'),
      '@elthoria/tactical-grid': path.join(frontendRoot, 'packages/tactical-grid/dist/index.js'),
      '@elthoria/tactical-grid-view': path.join(frontendRoot, 'packages/tactical-grid-view/dist/index.js')
    },
    external: [
      '@angular/animations',
      '@angular/animations/*',
      '@angular/cdk',
      '@angular/cdk/*',
      '@angular/common',
      '@angular/common/*',
      '@angular/core',
      '@angular/core/*',
      '@angular/forms',
      '@angular/forms/*',
      '@angular/material',
      '@angular/material/*',
      '@angular/platform-browser',
      '@angular/platform-browser/*',
      'rxjs',
      'rxjs/*',
      'tslib'
    ],
    format: 'esm',
    legalComments: 'none',
    logLevel: 'info',
    platform: 'neutral',
    sourcemap: true,
    sourcesContent: true,
    supported: { 'template-literal': false },
    target: ['es2022']
  });

  removeCompiledJavaScript(declarationRoot);
  process.stdout.write('Built @elthoria/map-ui (Angular partial compilation APF)\n');
}

if (require.main === module) {
  main().catch(error => {
    console.error(error);
    process.exitCode = 1;
  });
}

module.exports = { main };
