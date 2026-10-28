'use strict';

const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const { buildSync } = require('esbuild');

const packageRoot = path.resolve(__dirname, '..');
const distRoot = path.join(packageRoot, 'dist');
const manifestPath = path.join(packageRoot, 'package.json');
const versionSourcePath = path.join(
  packageRoot,
  'src',
  'integration-runtime-version.ts'
);
const compilerConfigPath = path.join(packageRoot, 'tsconfig.build.json');
const sourceEntrypoint = path.join(packageRoot, 'src', 'index.ts');
const tscPath = require.resolve('typescript/bin/tsc');
const taskTemp = process.env.ELTHORIA_TMPDIR
  || process.env.TMPDIR
  || path.join(os.homedir(), '.elthoria-tmp');

const manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf8'));
const source = fs.readFileSync(versionSourcePath, 'utf8');
const versionMatch = source.match(
  /ELTHORIA_INTEGRATION_RUNTIME_VERSION\s*=\s*['"]([^'"]+)['"]/
);

if (!versionMatch || versionMatch[1] !== manifest.version) {
  throw new Error(
    'The integration-runtime package manifest and exported version must match.'
  );
}
if (!/^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?$/.test(manifest.version)) {
  throw new Error('@elthoria/integration-runtime must use a semantic version.');
}

fs.mkdirSync(taskTemp, { recursive: true });
fs.rmSync(distRoot, { recursive: true, force: true });
execFileSync(process.execPath, [tscPath, '-p', compilerConfigPath], {
  cwd: packageRoot,
  env: {
    ...process.env,
    ELTHORIA_TMPDIR: taskTemp,
    TMPDIR: taskTemp
  },
  stdio: 'inherit'
});

buildSync({
  entryPoints: [sourceEntrypoint],
  outfile: path.join(distRoot, 'index.cjs'),
  bundle: true,
  charset: 'utf8',
  format: 'cjs',
  legalComments: 'none',
  logLevel: 'info',
  platform: 'node',
  sourcemap: true,
  sourcesContent: true,
  target: ['node18']
});

for (const fileName of fs.readdirSync(distRoot)) {
  if (!fileName.endsWith('.js')) {
    continue;
  }
  const filePath = path.join(distRoot, fileName);
  const emitted = fs.readFileSync(filePath, 'utf8');
  const normalized = emitted.replace(
    /(['"])(\.\/[^'"]+)(\1)/g,
    (match, quote, specifier) =>
      specifier.endsWith('.js')
        ? match
        : `${quote}${specifier}.js${quote}`
  );
  fs.writeFileSync(filePath, normalized);
}
