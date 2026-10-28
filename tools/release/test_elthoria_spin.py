"""Model-free composition tests for the real elthoria spin command."""
import importlib.util
import json
import os
from pathlib import Path
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / 'elthoria-mcp-server/spin-build.py'
spec = importlib.util.spec_from_file_location('elthoria_spin_build', SCRIPT)
build = importlib.util.module_from_spec(spec)
spec.loader.exec_module(build)
RECIPE = ROOT / 'elthoria-mcp-server/src/main/spin/components.json'
TEMPLATE = ROOT / 'elthoria-mcp-server/src/main/spin/project'


class ElthoriaSpinCompositionTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.dist, self.runtime = self.root / 'dist', self.root / 'runtime'
        self.recipe = build.read_json(RECIPE)
        for relative in self.recipe['productRequired']:
            path = self.dist / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            if path.suffix == '.jar':
                self.jar(path)
            else:
                path.write_text('packaged release fixture')
        for name in self.recipe['runtimeComponents']:
            self.jar(self.runtime / 'lib' / (name + '.jar'))
        (self.runtime / 'conf').mkdir()
        (self.runtime / 'conf/application.properties').write_text('server.address=127.0.0.1\n')
        for relative in ('bin/kompile', 'runtime/bin/java'):
            path = self.runtime / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text('#!/bin/sh\nexit 0\n')
            path.chmod(0o755)
        for relative in ('bin/elthoria', 'libexec/elthoria-server'):
            (self.dist / relative).chmod(0o755)
        self.harness = self.dist / 'share/elthoria/harness'
        (self.harness / '.kompile/roles/elthoria-gm.md').write_text('---\nname: elthoria-gm\n---\nActual packaged GM prompt.\n')
        (self.harness / 'AGENTS.md').write_text('Actual packaged product instructions.\n')
        (self.harness / 'product-chat-policy.json').write_text(json.dumps({
            'role': 'elthoria-gm', 'nativeTools': ['mcp_tool_search', 'mcp_tool_call']}))
        (self.dist / 'share/elthoria/VERSION').write_text('1.0-test')
        self.source = self.root / 'source'

    @staticmethod
    def jar(path):
        path.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(path, 'w') as jar:
            jar.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\nMain-Class: example.Test\n')

    def prepare(self, template=TEMPLATE):
        return build.prepare_source(self.dist, self.runtime, template, RECIPE, self.source, '1.0-test')

    def test_full_composition_includes_every_runtime_product_web_and_project_component(self):
        self.prepare()
        project = build.read_json(self.source / 'project/kompile.project.json')
        software = {item['id']: item for item in project['distribution']['software']}
        self.assertTrue(set(self.recipe['runtimeComponents']) <= software.keys())
        self.assertTrue({'java', 'elthoria-engine', 'elthoria-mcp', 'elthoria-panels'} <= software.keys())
        self.assertEqual(project['distribution']['entrypoint'], 'components/elthoria/bin/elthoria')
        self.assertEqual(project['distribution']['web'], {'enabled': True, 'bind': '127.0.0.1'})
        self.assertEqual(build.read_json(self.source / 'spin.yaml')['runtime']['delivery'], 'embedded')
        for item in software.values():
            self.assertTrue((self.source / item['path']).exists())
        self.assertEqual((self.source / 'prompt.md').read_text(), 'Actual packaged GM prompt.\n')
        inventory = build.read_json(self.source / 'elthoria-component-inventory.json')
        self.assertEqual(len(inventory['runtimeComponents']), 12)
        self.assertTrue(all(len(item['sha256']) == 64 for item in inventory['files']))

    def test_thin_runtime_refused_before_source_is_created(self):
        (self.runtime / 'lib/kompile-crawl-manager.jar').unlink()
        with self.assertRaisesRegex(build.IncompleteProduct, 'kompile-crawl-manager'):
            self.prepare()
        self.assertFalse(self.source.exists())

    def test_missing_web_policy_and_assets_refused(self):
        (self.harness / '.web/main.js').unlink()
        with self.assertRaisesRegex(build.IncompleteProduct, 'Missing packaging input'):
            self.prepare()
        self.assertFalse(self.source.exists())

    def test_jars_are_inspected_not_filename_only(self):
        (self.runtime / 'lib/kompile-chat.jar').write_text('not a jar')
        with self.assertRaisesRegex(build.IncompleteProduct, 'real component JAR'):
            self.prepare()

    def test_bundled_java_required_not_system_fallback(self):
        (self.runtime / 'runtime/bin/java').unlink()
        with self.assertRaises(build.IncompleteProduct):
            self.prepare()

    def test_live_config_and_databases_are_not_template_inputs(self):
        template = self.root / 'project'
        build.copy_tree(TEMPLATE, template)
        (template / 'chat-config.json').write_text('{}')
        with self.assertRaisesRegex(build.IncompleteProduct, 'Private/live state'):
            self.prepare(template)

    def test_model_and_pipeline_registrations_are_not_replaced_by_prompt_only_bundle(self):
        template = self.root / 'project'
        build.copy_tree(TEMPLATE, template)
        (template / 'data/models').mkdir(parents=True)
        (template / 'data/models/curated.onnx').write_bytes(b'fixture')
        manifest = build.read_json(template / 'kompile.project.json')
        manifest['models'] = [{'id': 'encoder', 'path': 'data/models/curated.onnx', 'role': 'encoder'}]
        manifest['pipelines'] = [{'id': 'parse', 'modelRefs': ['encoder']}]
        (template / 'kompile.project.json').write_text(json.dumps(manifest))
        self.prepare(template)
        packaged = build.read_json(self.source / 'project/kompile.project.json')
        self.assertEqual(packaged['models'], manifest['models'])
        self.assertEqual(packaged['pipelines'], manifest['pipelines'])
        self.assertEqual((self.source / 'project/data/models/curated.onnx').read_bytes(), b'fixture')

    def test_existing_staging_is_never_deleted_or_overwritten(self):
        self.source.mkdir()
        marker = self.source / 'do-not-touch'
        marker.write_text('owned')
        with self.assertRaisesRegex(build.IncompleteProduct, 'already exists'):
            self.prepare()
        self.assertEqual(marker.read_text(), 'owned')

    def test_template_symlinks_and_runtime_state_not_copied(self):
        if not hasattr(os, 'symlink'):
            self.skipTest('symlink support required')
        (self.runtime / '.kompile').mkdir()
        (self.runtime / '.kompile/credentials.json').write_text('not shipped')
        self.prepare()
        self.assertFalse((self.source / 'runtime/.kompile').exists())
        self.assertTrue(os.access(self.source / 'components/elthoria/bin/elthoria', os.X_OK))

    def test_release_local_jlink_file_alias_is_materialized_but_escaping_alias_is_refused(self):
        legal = self.runtime / 'runtime/legal'
        legal.mkdir(parents=True)
        notice = legal / 'notice.txt'
        notice.write_text('shared legal notice')
        (legal / 'alias.txt').symlink_to('notice.txt')
        self.prepare()
        copied = self.source / 'runtime/runtime/legal/alias.txt'
        self.assertFalse(copied.is_symlink())
        self.assertEqual(copied.read_text(), notice.read_text())
        outside = self.root / 'private'
        outside.write_text('not a release artifact')
        (legal / 'escape.txt').symlink_to(outside)
        with self.assertRaisesRegex(build.IncompleteProduct, 'escapes'):
            build.copy_release(self.runtime, self.root / 'refused', ['runtime'])

    def test_duplicate_json_and_parent_paths_rejected(self):
        path = self.root / 'duplicate.json'
        path.write_text('{"id":1,"id":2}')
        with self.assertRaisesRegex(build.IncompleteProduct, 'Duplicate'):
            build.read_json(path)
        with self.assertRaises(build.IncompleteProduct):
            build.relative(self.root, '../escape')


@unittest.skipUnless(os.environ.get('ELTHORIA_FULL_SPIN_ARCHIVE'), 'set ELTHORIA_FULL_SPIN_ARCHIVE for real full-product artifact checks')
class ElthoriaFullSpinArchiveTest(unittest.TestCase):
    def setUp(self):
        self.archive = zipfile.ZipFile(Path(os.environ['ELTHORIA_FULL_SPIN_ARCHIVE']))
        self.addCleanup(self.archive.close)
        self.names = set(self.archive.namelist())
        self.recipe = build.read_json(RECIPE)

    def value(self, name):
        return json.loads(self.archive.read(name))

    def test_full_embedded_product_routes_to_bundled_adapter(self):
        manifest = self.value('spin.yaml')
        self.assertEqual(manifest['schemaVersion'], '2')
        self.assertEqual(manifest['runtime']['delivery'], 'embedded')
        project = self.value('project/kompile.project.json')
        self.assertEqual(project['distribution']['entrypoint'], self.recipe['entrypoint'])
        self.assertEqual(project['distribution']['web'], {'enabled': True, 'bind': '127.0.0.1'})
        self.assertEqual(project['distribution']['delivery'], 'jar')

    def test_complete_runtime_and_all_elthoria_payloads_present(self):
        for name in self.recipe['runtimeComponents']:
            self.assertIn('runtime/lib/' + name + '.jar', self.names)
        for name in ('kompile-lite', 'kompile-sdk-serving'):
            self.assertIn('runtime/lib/' + name + '.jar', self.names, 'Full variant extras must not be lost')
        self.assertIn('runtime/runtime/bin/java', self.names)
        self.assertIn('runtime/conf/application.properties', self.names)
        for name in self.recipe['productRequired']:
            self.assertIn('components/elthoria/' + name, self.names)

    def test_all_inventory_file_sizes_match_actual_archive_and_no_private_state(self):
        inventory = self.value('elthoria-component-inventory.json')
        self.assertEqual(inventory['runtimeComponents'], self.recipe['runtimeComponents'])
        self.assertGreater(len(inventory['files']), 100)
        for row in inventory['files']:
            self.assertEqual(self.archive.getinfo(row['path']).file_size, row['bytes'])
            self.assertRegex(row['sha256'], r'^[0-9a-f]{64}$')
        self.assertFalse(any(name.startswith('runtime/.kompile/') for name in self.names))
        self.assertFalse(any(name.endswith(('.mv.db', '.trace.db', '/credentials.json', '/chat-config.json')) for name in self.names))

    def test_original_persona_and_frozen_product_policy_not_toy_prompt(self):
        prefix = 'components/elthoria/share/elthoria/harness/'
        role = self.archive.read(prefix + '.kompile/roles/elthoria-gm.md').decode()
        self.assertEqual(self.archive.read('prompt.md').decode(), role.split('\n---\n', 1)[1])
        self.assertGreater(len(self.archive.read('prompt.md')), 5000)
        policy = self.value(prefix + 'product-chat-policy.json')
        self.assertEqual(len(policy['nativeTools']), 14)
        self.assertEqual(policy['role'], 'elthoria-gm')
        self.assertEqual(self.value(prefix + 'product-mcp.json')['mcpServers']['elthoria']['excludeTools'], ['elthoria_chat'])


if __name__ == '__main__':
    unittest.main()
