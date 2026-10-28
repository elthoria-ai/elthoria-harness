#!/usr/bin/env python3
"""Assemble the complete Elthoria product using Kompile's existing spin lifecycle.

This is a composition/build command, not a second spin installer or chat engine.
Only release trees and an explicit clean project template are packaging inputs.
No user home, provider credentials, campaign database or automatic acquisition.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile


class IncompleteProduct(ValueError):
    pass


def read_json(path):
    def unique(items):
        result = {}
        for key, value in items:
            if key in result:
                raise IncompleteProduct('Duplicate configuration field: ' + key)
            result[key] = value
        return result
    if path.stat().st_size > 1024 * 1024:
        raise IncompleteProduct('Configuration exceeds 1 MiB: ' + str(path))
    return json.loads(path.read_text(), object_pairs_hook=unique)


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open('x') as output:
        json.dump(data, output, indent=2)
        output.write('\n')


def relative(root, value):
    path = Path(value)
    if path.is_absolute() or not path.parts or any(part in {'.', '..'} for part in path.parts):
        raise IncompleteProduct('Expected contained release path: ' + value)
    target = root / path
    current = root
    for part in path.parts:
        current = current / part
        if current.is_symlink():
            raise IncompleteProduct('Symbolic link in packaging input: ' + str(current))
    if not target.exists():
        raise IncompleteProduct('Missing packaging input: ' + str(target))
    return target


def require_jar(path):
    if not path.is_file() or not zipfile.is_zipfile(path):
        raise IncompleteProduct('Expected real component JAR: ' + str(path))
    with zipfile.ZipFile(path) as archive:
        if 'META-INF/MANIFEST.MF' not in archive.namelist():
            raise IncompleteProduct('Component has no JAR manifest: ' + str(path))


def check_inputs(dist, runtime, recipe):
    missing = []
    for name in recipe['runtimeComponents']:
        path = runtime / 'lib' / (name + '.jar')
        if not path.is_file():
            missing.append(name)
        else:
            require_jar(relative(runtime, 'lib/' + name + '.jar'))
    if missing:
        raise IncompleteProduct('Full Kompile distribution required; missing components: ' + ', '.join(missing)
                                + '. Build the full distribution (build-dist.sh full --jars-only), not cli-only.')
    for name in recipe['productRequired']:
        path = relative(dist, name)
        if name.endswith('.jar'):
            require_jar(path)
    if not any((runtime / 'conf' / name).is_file() and (runtime / 'conf' / name).stat().st_size > 0
               for name in ('application.properties', 'application.yml', 'application.yaml')):
        raise IncompleteProduct('Full runtime requires nonempty conf/application configuration')
    java = relative(runtime, 'runtime/bin/java')
    if not java.is_file() or not os.access(java, os.X_OK):
        raise IncompleteProduct('Full spin requires its bundled Java runtime, not a host Java fallback')
    for path in (runtime / 'bin/kompile', dist / 'bin/elthoria', dist / 'libexec/elthoria-server'):
        if not path.is_file() or not os.access(path, os.X_OK):
            raise IncompleteProduct('Missing executable release launcher: ' + str(path))
    return java


def copy_tree(source, target, release_boundary=None):
    """Materialize release-local file aliases; reject escaping links and special files."""
    if source.is_symlink():
        # jlink shares legal notices between modules through relative file links.
        # .kspin payloads are regular files: copy the target bytes only when the
        # link resolves within this explicit release, never from the operator home.
        resolved = source.resolve(strict=True)
        if release_boundary is None or release_boundary not in resolved.parents or not resolved.is_file():
            raise IncompleteProduct('Symbolic link escapes its release: ' + str(source))
        source = resolved
    if source.is_dir():
        target.mkdir(parents=True, exist_ok=True)
        for child in sorted(source.iterdir()):
            copy_tree(child, target / child.name, release_boundary)
    elif source.is_file():
        target.parent.mkdir(parents=True, exist_ok=True)
        if target.exists():
            raise IncompleteProduct('Packaging collision: ' + str(target))
        # Independent copy-on-write bytes where available; never hard-link mutable
        # build output into a release. Fall back to a normal copy on other hosts.
        try:
            import fcntl
            with source.open('rb') as original, target.open('xb') as copied:
                fcntl.ioctl(copied.fileno(), 0x40049409, original.fileno())  # Linux FICLONE
            shutil.copystat(source, target)
        except (ImportError, OSError):
            shutil.copy2(source, target)
    else:
        raise IncompleteProduct('Unsupported packaging input: ' + str(source))


def copy_release(source, target, roots):
    for name in roots:
        path = source / name
        if path.exists():
            copy_tree(relative(source, name), target / name, source)


def project_template(template, target):
    # This is an explicit authoring template, not the installed campaign workspace.
    forbidden = {'.git', '.env', 'chat-config.json', 'credentials.json', 'application.properties',
                 'auth.json', 'auth-profiles.json', 'token.json'}
    for path in template.rglob('*'):
        if path.name in forbidden or path.suffix in {'.key', '.pem', '.mv.db', '.trace.db'}:
            raise IncompleteProduct('Private/live state is not a spin template: ' + path.name)
    manifest = read_json(relative(template, 'kompile.project.json'))
    if manifest.get('schemaVersion') != 1:
        raise IncompleteProduct('Expected local-project schemaVersion 1')
    copy_tree(template, target)
    # Rewrite once at authoring time below, never an operator's installed project.
    return manifest


def prepare_source(dist, runtime, template, recipe_path, source, version):
    recipe = read_json(recipe_path)
    if recipe.get('schemaVersion') != 1:
        raise IncompleteProduct('Unsupported product composition recipe')
    check_inputs(dist, runtime, recipe)
    if source.exists():
        raise IncompleteProduct('Build directory already exists; use a fresh --work-dir: ' + str(source))
    for origin in (dist, runtime, template):
        if source == origin or origin in source.parents or source in origin.parents:
            raise IncompleteProduct('Staging must be disjoint from all packaging inputs')
    source.mkdir(parents=True)
    copy_release(dist, source / 'components/elthoria', recipe['productRoots'])
    copy_release(runtime, source / 'runtime', recipe['runtimeRoots'])
    project = project_template(template, source / 'project')
    distribution = project.setdefault('distribution', {})
    if distribution.get('materialization', 'bundle') != 'bundle':
        raise IncompleteProduct('Provisioning must finish before packaging; incomplete downloads are not a bundle')
    distribution.update(delivery='jar', materialization='bundle', buildTier='assemble', entrypoint=recipe['entrypoint'])
    distribution['web'] = {'enabled': True, 'bind': '127.0.0.1'}
    software = distribution.setdefault('software', [])
    ids = {item['id'] for item in software}
    for name in recipe['runtimeComponents']:
        if name in ids:
            raise IncompleteProduct('Reserved runtime software id: ' + name)
        software.append({'id': name, 'component': name, 'version': version, 'path': 'runtime/lib/' + name + '.jar',
                         'materialization': 'bundle'})
    for name, path in [('java', 'runtime/runtime'), ('elthoria-engine', 'components/elthoria/lib/elthoria-app.jar'),
                       ('elthoria-mcp', 'components/elthoria/lib/elthoria-mcp-server.jar'),
                       ('elthoria-panels', 'components/elthoria/share/elthoria/harness/.web')]:
        if name in ids:
            raise IncompleteProduct('Reserved product software id: ' + name)
        software.append({'id': name, 'component': name, 'version': version, 'path': path, 'materialization': 'bundle'})
    # This copied authoring file is the sole managed composition, not installed user state.
    (source / 'project/kompile.project.json').write_text(json.dumps(project, indent=2) + '\n')
    harness = source / 'components/elthoria/share/elthoria/harness'
    role = (harness / '.kompile/roles/elthoria-gm.md').read_text()
    if not role.startswith('---\n') or '\n---\n' not in role[4:]:
        raise IncompleteProduct('Expected packaged GM role frontmatter')
    prompt = role.split('\n---\n', 1)[1]
    (source / 'prompt.md').write_text(prompt)
    shutil.copy2(harness / 'AGENTS.md', source / 'instructions.md')
    write_json(source / 'spin.yaml', {'schemaVersion': '2', 'metadata': {
        'id': recipe['id'], 'version': version, 'displayName': recipe['displayName'], 'command': recipe['command']},
        'runtime': {'delivery': 'embedded'}, 'project': {'template': 'project'}})
    policy = read_json(harness / 'product-chat-policy.json')
    write_json(source / 'agent.yaml', {'schemaVersion': '1', 'metadata': {'name': recipe['id'],
        'description': 'Complete ' + recipe['displayName'] + ' product distribution'}, 'engine': 'cli-loop',
        'systemPrompt': {'path': 'prompt.md'}, 'instructions': ['instructions.md'],
        'role': {'name': policy['role'], 'displayName': recipe['displayName'] + ' Game Master',
                 'canSpawn': False, 'tools': policy['nativeTools']},
        'mcp': {'servers': [{'id': 'elthoria', 'bundled': True, 'executable': True,
                             'command': 'components/elthoria/bin/elthoria',
                             'args': ['server', '--transport', 'stdio', '--port', '0'], 'required': True}]}})
    skills = source / 'project/.kompile/skills'
    if not skills.exists():
        copy_tree(harness / '.kompile/skills', skills)
    config = source / 'project/config/app-index-config.json'
    if not config.exists():
        write_json(config, {'appTitle': recipe['displayName'], 'productName': recipe['displayName'],
                            'engineName': recipe['displayName']})
    inventory = []
    for base in ('runtime', 'components/elthoria', 'project'):
        for path in sorted((source / base).rglob('*')):
            if path.is_file():
                digest = hashlib.sha256()
                with path.open('rb') as content:
                    for block in iter(lambda: content.read(1024 * 1024), b''):
                        digest.update(block)
                inventory.append({'path': path.relative_to(source).as_posix(), 'bytes': path.stat().st_size,
                                  'sha256': digest.hexdigest()})
    write_json(source / 'elthoria-component-inventory.json', {'schemaVersion': 1, 'product': recipe['id'],
        'runtimeComponents': recipe['runtimeComponents'], 'files': inventory})
    return recipe


def main(argv=None):
    parser = argparse.ArgumentParser(description='Build the full Elthoria .kspin: runtime + all product components')
    parser.add_argument('--runtime-dir', type=Path, required=True, help='Complete extracted Kompile JAR distribution (not a user home)')
    parser.add_argument('--dist-dir', type=Path, help='Built Elthoria distribution; repository default target/elthoria')
    parser.add_argument('--project-dir', type=Path, help='Clean local-project template with curated models/pipelines; never a live workspace')
    parser.add_argument('--work-dir', type=Path, help='New source staging directory; existing paths are not deleted')
    parser.add_argument('-o', '--output', type=Path, required=True, help='Output .kspin archive outside staging')
    parser.add_argument('--version', help='Product release version; default packaged Elthoria VERSION')
    parser.add_argument('--signing-key', type=Path, help='Optional publisher private key outside the package')
    args = parser.parse_args(argv)
    here = Path(__file__).resolve().parent
    repo = (here / 'src/main/spin').is_dir()
    config = here / 'src/main/spin' if repo else here.parent / 'share/elthoria/spin'
    dist = args.dist_dir or (here / 'target/elthoria' if repo else here.parent)
    template = args.project_dir or config / 'project'
    try:
        runtime, dist, template = args.runtime_dir.resolve(strict=True), dist.resolve(strict=True), template.resolve(strict=True)
        recipe = read_json(config / 'components.json')
        java = check_inputs(dist, runtime, recipe)
        output = args.output.absolute()
        if output.exists():
            raise IncompleteProduct('Archive exists; choose a new output path instead of overwriting it')
        output.parent.mkdir(parents=True, exist_ok=True)
        source = args.work_dir.resolve() if args.work_dir else Path(tempfile.mkdtemp(prefix='elthoria-spin-', dir=output.parent)) / 'source'
        if output == source or source in output.parents:
            raise IncompleteProduct('Output must be outside the source staging directory')
        version = args.version or relative(dist, 'share/elthoria/VERSION').read_text().strip()
        prepare_source(dist, runtime, template, config / 'components.json', source, version)
        command = [str(java), '-jar', str(runtime / 'lib/kompile-agent.jar'), 'spin', 'build', str(source), '-o', str(output)]
        if args.signing_key:
            command += ['--signing-key', str(args.signing_key.resolve(strict=True))]
        subprocess.run(command, check=True)
        subprocess.run([str(java), '-jar', str(runtime / 'lib/kompile-agent.jar'), 'spin', 'validate', str(output)], check=True)
        print('Full Elthoria spin: ' + str(output))
        print('Component inventory: ' + str(source / 'elthoria-component-inventory.json'))
        print('No installed runtime, user configuration, models or campaign data were modified.')
        return 0
    except (OSError, ValueError, subprocess.CalledProcessError) as failure:
        print('Elthoria spin build failed: ' + str(failure), file=sys.stderr)
        return 1


if __name__ == '__main__':
    raise SystemExit(main())
