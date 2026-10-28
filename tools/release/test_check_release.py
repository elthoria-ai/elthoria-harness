#!/usr/bin/env python3
"""Isolated synthetic tests for check_release.py; no Maven or project data required."""
from __future__ import annotations

import io
import json
import stat
import sys
import tempfile
import unittest
import warnings
import zipfile
from unittest.mock import Mock, patch
from contextlib import redirect_stdout
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import check_release  # noqa: E402


def raw_manifest(
    *,
    source_allow,
    source_exclude=(),
    artifact_allow=(),
    artifact_forbidden=(),
    required_artifacts=(),
    distribution_allow=(),
    artifact_limits=None,
):
    artifact = {
        "requiredArtifacts": list(required_artifacts),
        "distributionAllow": list(distribution_allow),
        "maxEntries": 100,
        "maxUncompressedBytes": 100000,
        "maxNestedDepth": 2,
        "maxNestedJarBytes": 100000,
        "allow": list(artifact_allow),
        "forbidden": list(artifact_forbidden),
    }
    if artifact_limits:
        artifact.update(artifact_limits)
    return {
        "schemaVersion": 1,
        "releaseId": "synthetic",
        "selectionPolicy": "explicit-candidate-manifest",
        "source": {
            "scanRoot": ".",
            "maxFiles": 1000,
            "allow": list(source_allow),
            "exclude": list(source_exclude),
        },
        "artifact": artifact,
    }


def manifest(**kwargs):
    raw = raw_manifest(**kwargs)
    with tempfile.TemporaryDirectory() as temp:
        path = Path(temp) / "synthetic-manifest.json"
        path.write_text(json.dumps(raw), encoding="utf-8")
        return check_release.load_manifest(path)


def selector(pattern, category, *, reviewed=True):
    return {"pattern": pattern, "category": category, "provenance": "synthetic", "reviewed": reviewed}


class ReleaseCheckerTest(unittest.TestCase):
    def test_shipped_manifest_loads_without_approving_candidates(self):
        path = HERE.parents[1] / "release" / "manifest.json"
        check_release.load_manifest(path)
        raw = json.loads(path.read_text(encoding="utf-8"))
        self.assertTrue(any(not rule["reviewed"] for rule in raw["source"]["allow"]))
        self.assertTrue(any(not rule["reviewed"] for rule in raw["artifact"]["allow"]))

    def test_source_allow_exclude_and_unknown_are_aggregated_without_names(self):
        policy = manifest(
            source_allow=[selector("public/**", "public-text", reviewed=False)],
            source_exclude=[selector("private/**", "private-content", reviewed=False)],
        )
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root / "public").mkdir()
            (root / "private").mkdir()
            (root / "public" / "readme.txt").write_text("safe", encoding="utf-8")
            (root / "private" / "campaign-secret.md").write_text("not read", encoding="utf-8")
            (root / "unknown.bin").write_bytes(b"opaque")
            result = check_release.check_source_tree(root, policy)
            payload = result.as_dict(manifest_name="synthetic.json")

        self.assertEqual(result.selected, 1)
        self.assertEqual(result.excluded, 1)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.kind == "unresolved-provenance" for f in result.findings))
        rendered = json.dumps(payload)
        self.assertNotIn("campaign-secret", rendered)
        self.assertNotIn("unknown.bin", rendered)

    def test_unreviewed_candidate_is_fail_closed(self):
        policy = manifest(source_allow=[selector("public/**", "source", reviewed=False)])
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root / "public").mkdir()
            (root / "public" / "Main.java").write_text("class Main {}", encoding="utf-8")
            result = check_release.check_source_tree(root, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.kind == "candidate-review-required" for f in result.findings))

    def test_reviewed_requires_json_boolean_and_exact_selector(self):
        for invalid in ("false", 0, 1, None):
            with self.subTest(invalid=invalid):
                with self.assertRaises(check_release.ReleaseCheckError):
                    manifest(source_allow=[selector("public/file.txt", "source", reviewed=invalid)])
        with self.assertRaises(check_release.ReleaseCheckError):
            manifest(source_allow=[selector("release/**", "docs", reviewed=True)])

    def test_unknown_artifact_asset_is_not_auto_approved(self):
        policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("**/*.class", "compiled-code", reviewed=False)],
        )
        with tempfile.TemporaryDirectory() as temp:
            archive = Path(temp) / "candidate.jar"
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr("app/Main.class", b"class")
                output.writestr("assets/unknown.png", b"image")
            result = check_release.check_artifact(archive, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.kind == "unresolved-provenance" for f in result.findings))
        self.assertTrue(any(f.category == "binary-or-asset" for f in result.findings))

    def test_distribution_unknown_file_is_not_auto_approved(self):
        policy = manifest(source_allow=[selector("release/README.md", "docs")])
        policy["artifact"]["distributionAllow"] = [selector("bin/elthoria", "launcher")]
        with tempfile.TemporaryDirectory() as temp:
            dist = Path(temp)
            (dist / "bin").mkdir()
            (dist / "bin" / "elthoria").write_text("launcher", encoding="utf-8")
            (dist / "unknown.png").write_bytes(b"asset")
            result = check_release.check_artifact(dist, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.kind == "unresolved-provenance" for f in result.findings))
        self.assertTrue(any(f.category == "binary-or-asset" for f in result.findings))

    def test_distribution_requires_exact_required_paths_and_checks_archives(self):
        policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            required_artifacts=("lib/elthoria-mcp-server.jar", "lib/elthoria-app.jar"),
            distribution_allow=[
                selector("lib/elthoria-mcp-server.jar", "server", reviewed=False),
                selector("lib/elthoria-app.jar", "app", reviewed=False),
            ],
        )
        with tempfile.TemporaryDirectory() as temp:
            dist = Path(temp)
            (dist / "lib").mkdir()
            (dist / "private").mkdir()
            for name in ("elthoria-mcp-server.jar", "elthoria-app.jar"):
                with zipfile.ZipFile(dist / "lib" / name, "w"):
                    pass
            with zipfile.ZipFile(dist / "private" / "hidden.jar", "w"):
                pass
            result = check_release.check_artifact(dist, policy)
        self.assertFalse(result.ok)
        self.assertFalse(any(f.kind == "missing-artifact" for f in result.findings))
        self.assertTrue(any(f.selector == "unmatched-distribution-entry" for f in result.findings))
        self.assertTrue(any(f.kind == "artifact-review-required" for f in result.findings))

    def test_disallowed_archive_cannot_satisfy_required_artifact(self):
        for forbidden in (False, True):
            with self.subTest(forbidden=forbidden):
                policy = manifest(
                    source_allow=[], required_artifacts=("candidate.jar",),
                    distribution_allow=[selector("candidate.jar", "archive")] if forbidden else [],
                    artifact_forbidden=[selector("candidate.jar", "blocked-archive")] if forbidden else [],
                    artifact_allow=[selector("Main.class", "bytecode")],
                )
                with tempfile.TemporaryDirectory() as temp:
                    root = Path(temp)
                    with zipfile.ZipFile(root / "candidate.jar", "w") as archive:
                        archive.writestr("Main.class", b"synthetic")
                    result = check_release.check_artifact(root, policy)
                self.assertFalse(result.ok)
                self.assertTrue(any(f.kind == "missing-artifact" and f.selector == "candidate.jar" for f in result.findings))
                self.assertEqual(result.scanned, 1, "disallowed archives must still have their contents audited")

    def test_distribution_is_enumerated_once(self):
        policy = manifest(
            source_allow=[], required_artifacts=("candidate.jar",),
            distribution_allow=[selector("candidate.jar", "archive")],
        )
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            with zipfile.ZipFile(root / "candidate.jar", "w"):
                pass
            with patch.object(check_release.os, "walk", wraps=check_release.os.walk) as walk:
                result = check_release.check_artifact(root, policy)
        self.assertTrue(result.ok)
        walk.assert_called_once()

    def test_distribution_limit_counts_files_directories_and_symlinks(self):
        policy = manifest(source_allow=[], artifact_limits={"maxEntries": 1})
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root / "link").symlink_to(root, target_is_directory=True)
            for directories, filenames in ((["first", "second"], []), ([], ["first", "second"]), (["link"], ["file"])):
                with self.subTest(directories=directories, filenames=filenames):
                    def walk(*_args, **_kwargs):
                        yield str(root), list(directories), list(filenames)
                        self.fail("walk continued after the enumeration limit")
                    with patch.object(check_release.os, "walk", side_effect=walk), patch.object(check_release.zipfile, "ZipFile") as opened:
                        result = check_release.check_artifact(root, policy)
                    self.assertFalse(result.ok)
                    self.assertTrue(any(f.category == "distribution-entry-count" for f in result.findings))
                    opened.assert_not_called()

    def test_distribution_limit_does_not_open_previously_collected_archive(self):
        policy = manifest(
            source_allow=[], artifact_limits={"maxEntries": 2},
            distribution_allow=[selector("candidate.jar", "archive")],
        )
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            with zipfile.ZipFile(root / "candidate.jar", "w"):
                pass
            def walk(*_args, **_kwargs):
                yield str(root), ["sub"], ["candidate.jar"]
                yield str(root / "sub"), [], ["extra.txt"]
                self.fail("walk continued after the enumeration limit")
            with patch.object(check_release.os, "walk", side_effect=walk), patch.object(check_release.zipfile, "ZipFile") as opened:
                result = check_release.check_artifact(root, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.category == "distribution-entry-count" for f in result.findings))
        opened.assert_not_called()

    def test_distribution_walk_error_prevents_archive_reads_without_leaking_path(self):
        policy = manifest(source_allow=[], distribution_allow=[selector("candidate.jar", "archive")])
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            with zipfile.ZipFile(root / "candidate.jar", "w"):
                pass
            def walk(*_args, onerror, **_kwargs):
                yield str(root), [], ["candidate.jar"]
                onerror(PermissionError(13, "denied", "private-campaign-secret"))
            with patch.object(check_release.os, "walk", side_effect=walk), patch.object(check_release.zipfile, "ZipFile") as opened:
                result = check_release.check_artifact(root, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.category == "distribution-directory" for f in result.findings))
        self.assertNotIn("private-campaign-secret", json.dumps(result.as_dict(manifest_name="synthetic.json")))
        opened.assert_not_called()

    def test_source_walk_error_is_fail_closed_without_leaking_path(self):
        policy = manifest(source_allow=[])
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            def walk(*_args, onerror, **_kwargs):
                onerror(PermissionError(13, "denied", "private-campaign-secret"))
                return iter(())
            with patch.object(check_release.os, "walk", side_effect=walk):
                result = check_release.check_source_tree(root, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.category == "unreadable-source-directory" for f in result.findings))
        self.assertNotIn("private-campaign-secret", json.dumps(result.as_dict(manifest_name="synthetic.json")))

    @unittest.skipUnless(hasattr(check_release.os, "mkfifo"), "requires named pipes")
    def test_special_files_are_never_opened_as_archives(self):
        policy = manifest(source_allow=[], required_artifacts=("pipe.jar",))
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            fifo = root / "pipe.jar"
            check_release.os.mkfifo(fifo)
            with patch.object(check_release.zipfile, "ZipFile") as opened:
                direct = check_release.check_artifact(fifo, policy)
                distribution = check_release.check_artifact(root, policy)
        self.assertFalse(direct.ok)
        self.assertFalse(distribution.ok)
        self.assertTrue(any(f.category == "artifact-special-file" for f in direct.findings))
        self.assertTrue(any(f.category == "distribution-special-file" for f in distribution.findings))
        self.assertTrue(any(f.kind == "missing-artifact" and f.selector == "pipe.jar" for f in distribution.findings))
        opened.assert_not_called()

    def test_forbidden_nested_entries_are_checked_without_extracting(self):
        nested_buffer = io.BytesIO()
        with zipfile.ZipFile(nested_buffer, "w") as nested:
            nested.writestr("nested/source.js.map", b"map")
        policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("**/*.class", "compiled-code", reviewed=False), selector("**/*.jar", "nested", reviewed=False)],
            artifact_forbidden=[
                selector("**/*.map", "source-map", reviewed=False),
                selector("**/static/**", "browser-bundle", reviewed=False),
            ],
        )
        with tempfile.TemporaryDirectory() as temp:
            archive = Path(temp) / "candidate.jar"
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr("app/Main.class", b"class")
                output.writestr("static/app.js", b"browser")
                output.writestr("lib/child.jar", nested_buffer.getvalue())
            result = check_release.check_artifact(archive, policy)
        self.assertFalse(result.ok)
        categories = {f.category for f in result.findings}
        self.assertIn("browser-bundle", categories)
        self.assertIn("source-map", categories)

    def test_zip_metadata_rejects_unsafe_duplicate_and_symlink_entries(self):
        policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("**/*.class", "compiled-code", reviewed=False)],
        )
        with tempfile.TemporaryDirectory() as temp:
            archive = Path(temp) / "unsafe.jar"
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr("directory/", b"")
                output.writestr("directory/Main.class", b"class")
                with warnings.catch_warnings():
                    warnings.simplefilter("ignore", UserWarning)
                    output.writestr("directory/Main.class", b"duplicate")
                for name in ("../escape.class", "/absolute.class", "C:/drive.class", "C:drive.class", "dir\\name.class"):
                    output.writestr(name, b"unsafe")
                symlink = zipfile.ZipInfo("link.class")
                symlink.create_system = 3
                symlink.external_attr = (stat.S_IFLNK | 0o777) << 16
                output.writestr(symlink, b"target")
            result = check_release.check_artifact(archive, policy)
        self.assertFalse(result.ok)
        categories = {f.category for f in result.findings}
        self.assertIn("archive-entry-path", categories)
        self.assertIn("duplicate-archive-entry", categories)
        self.assertIn("archive-symlink", categories)

    def test_encrypted_entries_are_unreadable_without_reading_payload(self):
        policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("**/*.class", "compiled-code", reviewed=False)],
        )
        with tempfile.TemporaryDirectory() as temp:
            archive = Path(temp) / "encrypted.jar"
            encrypted = zipfile.ZipInfo("secret.class")
            encrypted.flag_bits |= 0x1
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr(encrypted, b"not encrypted in the fixture")
            archive_bytes = bytearray(archive.read_bytes())
            for signature, flag_offset in ((b"PK\x03\x04", 6), (b"PK\x01\x02", 8)):
                offset = archive_bytes.find(signature)
                self.assertGreaterEqual(offset, 0)
                flags = int.from_bytes(archive_bytes[offset + flag_offset:offset + flag_offset + 2], "little")
                archive_bytes[offset + flag_offset:offset + flag_offset + 2] = (flags | 0x1).to_bytes(2, "little")
            archive.write_bytes(archive_bytes)
            result = check_release.check_artifact(archive, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.category == "encrypted-artifact-entry" for f in result.findings))

    def test_nested_depth_and_aggregate_limits_fail_closed(self):
        deep_buffer = io.BytesIO()
        with zipfile.ZipFile(deep_buffer, "w") as deep:
            deep.writestr("deep/Marker.class", b"class")
        child_buffer = io.BytesIO()
        with zipfile.ZipFile(child_buffer, "w") as child:
            child.writestr("lib/deep.jar", deep_buffer.getvalue())
        policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("**/*.class", "compiled-code", reviewed=False), selector("**/*.jar", "nested", reviewed=False)],
            artifact_limits={"maxNestedDepth": 1},
        )
        with tempfile.TemporaryDirectory() as temp:
            archive = Path(temp) / "depth.jar"
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr("lib/child.jar", child_buffer.getvalue())
            result = check_release.check_artifact(archive, policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.category == "nested-depth" for f in result.findings))

        one_child = io.BytesIO()
        with zipfile.ZipFile(one_child, "w") as child:
            child.writestr("Marker.class", b"class")
        limited_policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("**/*.class", "compiled-code", reviewed=False), selector("**/*.jar", "nested", reviewed=False)],
            artifact_limits={"maxNestedArchives": 1, "maxNestedReadBytes": 100000},
        )
        with tempfile.TemporaryDirectory() as temp:
            archive = Path(temp) / "aggregate.jar"
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr("lib/first.jar", one_child.getvalue())
                output.writestr("lib/second.jar", one_child.getvalue())
            result = check_release.check_artifact(archive, limited_policy)
        self.assertFalse(result.ok)
        categories = {f.category for f in result.findings}
        self.assertIn("nested-archive-count", categories)

        read_limited_policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("**/*.jar", "nested", reviewed=False)],
            artifact_limits={"maxNestedArchives": 10, "maxNestedReadBytes": 1},
        )
        with tempfile.TemporaryDirectory() as temp:
            archive = Path(temp) / "read-limit.jar"
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr("lib/child.jar", one_child.getvalue())
            result = check_release.check_artifact(archive, read_limited_policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.category == "nested-read-bytes" for f in result.findings))

    def test_oversize_archive_reports_safe_metadata_without_reading_payloads(self):
        policy = manifest(
            source_allow=[], artifact_limits={"maxUncompressedBytes": 100},
        )
        native = zipfile.ZipInfo("private-campaign/libjnind4j.so")
        native.file_size, native.compress_size = 1000, 20
        secret = zipfile.ZipInfo("private-campaign/secret.bin")
        secret.file_size, secret.compress_size = 50, 5
        archive = Mock()
        archive.infolist.return_value = [native, secret]
        result = check_release.AuditResult()
        check_release._scan_zip(archive, policy, result, depth=0)
        self.assertFalse(result.ok)
        self.assertEqual(result.scanned, 0)
        self.assertTrue(any(f.category == "archive-uncompressed-size" for f in result.findings))
        archive.read.assert_not_called()
        sizes = result.summary()["topLevelArchiveMetadataByCategory"]
        self.assertEqual(sizes["native-nd4j-jni"], {
            "entries": 1, "compressedBytes": 20, "uncompressedBytes": 1000,
            "maxEntryUncompressedBytes": 1000,
        })
        self.assertEqual(sizes["other"]["uncompressedBytes"], 50)
        rendered = json.dumps(result.as_dict(manifest_name="synthetic.json"))
        for private_name in ("private-campaign", "libjnind4j.so", "secret.bin"):
            self.assertNotIn(private_name, rendered)

    def test_android_payload_diagnostics_do_not_misclassify_linux_runtime(self):
        for name, category in (
            ("lib/arm64-v8a/libnd4jcpu.so", "android-build-payload"),
            ("lib/arm64-v8a/libsdx_cpu.so.tmp123", "android-build-temporary"),
            ("org/nd4j/bindings/linux-x86_64/libnd4jcpu.so", "native-nd4j"),
            ("org/nd4j/bindings/linux-x86_64/libLLVM.so.23", "native-llvm"),
        ):
            self.assertEqual(check_release._archive_size_category(zipfile.ZipInfo(name)), category)

    def test_entry_count_limit_precedes_metadata_diagnostics(self):
        policy = manifest(source_allow=[], artifact_limits={"maxEntries": 1})
        archive = Mock()
        archive.infolist.return_value = [zipfile.ZipInfo("one"), zipfile.ZipInfo("two")]
        result = check_release.AuditResult()
        check_release._scan_zip(archive, policy, result, depth=0)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.category == "archive-entry-count" for f in result.findings))
        self.assertEqual(result.archive_metadata_by_category, {})
        archive.read.assert_not_called()

    def test_metadata_merge_counts_outer_entries_once_and_preserves_maximum(self):
        policy = manifest(source_allow=[])
        combined = check_release.AuditResult()
        for size in (3, 7):
            buffer = io.BytesIO()
            with zipfile.ZipFile(buffer, "w") as output:
                output.writestr("private/Main.class", b"x" * size)
            for depth in (0, 1):
                result = check_release.AuditResult()
                with zipfile.ZipFile(io.BytesIO(buffer.getvalue())) as archive:
                    check_release._scan_zip(archive, policy, result, depth=depth)
                check_release._merge_result(combined, result)
        self.assertEqual(combined.archive_metadata_by_category["java-bytecode"], {
            "entries": 2, "compressedBytes": 10, "uncompressedBytes": 10,
            "maxEntryUncompressedBytes": 7,
        })
        self.assertFalse(combined.ok)  # Diagnostic labels do not approve entries.

    def test_missing_exact_candidate_is_fail_closed(self):
        policy = manifest(source_allow=[selector("public/README.md", "docs")])
        with tempfile.TemporaryDirectory() as temp:
            result = check_release.check_source_tree(Path(temp), policy)
        self.assertFalse(result.ok)
        self.assertTrue(any(f.kind == "missing-candidate" for f in result.findings))

    def test_unsafe_manifest_pattern_is_rejected(self):
        with tempfile.TemporaryDirectory() as temp:
            manifest_path = Path(temp) / "manifest.json"
            manifest_path.write_text(
                json.dumps({
                    "schemaVersion": 1,
                    "releaseId": "bad",
                    "selectionPolicy": "explicit-candidate-manifest",
                    "source": {"scanRoot": ".", "allow": [{"pattern": "../secret", "category": "bad"}], "exclude": []},
                    "artifact": {},
                }),
                encoding="utf-8",
            )
            with self.assertRaises(check_release.ReleaseCheckError):
                check_release.load_manifest(manifest_path)

    def test_artifact_only_mode_skips_source_tree_but_keeps_artifact_gate(self):
        with tempfile.TemporaryDirectory() as temp:
            temp_root = Path(temp)
            manifest_path = temp_root / "manifest.json"
            manifest_path.write_text(
                json.dumps(raw_manifest(source_allow=[selector("missing/source.txt", "source")])),
                encoding="utf-8",
            )
            archive = temp_root / "candidate.jar"
            with zipfile.ZipFile(archive, "w"):
                pass
            output = io.StringIO()
            with redirect_stdout(output):
                code = check_release.main([
                    "--manifest", str(manifest_path),
                    "--artifact", str(archive),
                    "--artifact-only", "--json",
                ])
        self.assertEqual(code, 0)
        self.assertIn('"ok": true', output.getvalue())

    def test_clean_synthetic_candidate_passes(self):
        policy = manifest(
            source_allow=[selector("release/README.md", "docs")],
            artifact_allow=[selector("app/Main.class", "compiled-code")],
        )
        with tempfile.TemporaryDirectory() as temp:
            temp_root = Path(temp)
            root = temp_root / "source"
            root.mkdir()
            (root / "release").mkdir()
            (root / "release" / "README.md").write_text("public", encoding="utf-8")
            archive = temp_root / "candidate.jar"
            with zipfile.ZipFile(archive, "w") as output:
                output.writestr("app/Main.class", b"class")
            source_result = check_release.check_source_tree(root, policy)
            artifact_result = check_release.check_artifact(archive, policy)
            check_release._merge_result(source_result, artifact_result)
        self.assertTrue(source_result.ok)


if __name__ == "__main__":
    unittest.main(verbosity=2)
