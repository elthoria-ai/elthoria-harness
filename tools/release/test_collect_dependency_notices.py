#!/usr/bin/env python3
"""Synthetic unit tests for collect_dependency_notices.py; no Maven is used."""
from __future__ import annotations

import hashlib
import os
import stat
import sys
import tempfile
import unittest
import warnings
import zipfile
from pathlib import Path
from unittest.mock import patch

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import collect_dependency_notices as collector  # noqa: E402


class DependencyNoticeCollectorTest(unittest.TestCase):
    def maven_jar(self, root: Path, group: str, artifact: str, version: str, *, classifier: str | None = None, entries=()):
        group_path = root / "repository" / Path(*group.split(".")) / artifact / version
        filename = f"{artifact}-{version}{('-' + classifier) if classifier else ''}.jar"
        path = group_path / filename
        path.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(path, "w") as archive:
            for name, data in entries:
                archive.writestr(name, data)
        return path

    def classpath(self, root: Path, *jars: Path) -> Path:
        path = root / "classpath.txt"
        path.write_text(os.pathsep.join(str(jar) for jar in jars), encoding="utf-8")
        return path

    def test_same_legal_path_is_kept_per_coordinate_and_classifier(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            first = self.maven_jar(
                root,
                "org.example",
                "alpha",
                "1.0",
                entries=(
                    ("LICENSE", b"alpha license"),
                    ("nested/NOTICE.txt", b"alpha notice"),
                    ("LICENSE.java", b"not a license resource"),
                    ("classes/Notice.class", b"not a notice resource"),
                ),
            )
            second = self.maven_jar(
                root,
                "org.example",
                "alpha",
                "1.0",
                classifier="linux",
                entries=(("LICENSE", b"linux license"), ("META-INF/DEPENDENCIES", b"dependencies")),
            )
            output = root / "generated"
            dependencies = collector.collect_dependency_notices(self.classpath(root, first, second), output)
            index = (output / "META-INF/elthoria/THIRD-PARTY-NOTICES.txt").read_text(encoding="utf-8")
            safe_dirs = {dependency.coordinate.safe_directory for dependency in dependencies}
            preserved = sorted((output / "META-INF/elthoria/third-party").rglob("*"))

        self.assertEqual(len(dependencies), 2)
        self.assertEqual(len(safe_dirs), 2)
        self.assertIn("org.example:alpha:1.0:classifier=<none>", index)
        self.assertIn("org.example:alpha:1.0:classifier=linux", index)
        self.assertEqual(index.count("  - LICENSE\n"), 2)
        self.assertIn("META-INF/DEPENDENCIES", index)
        self.assertNotIn("LICENSE.java", index)
        self.assertNotIn("Notice.class", index)
        self.assertNotIn(temp, index)
        self.assertTrue(any(path.name == "LICENSE" for path in preserved))

    def test_pom_properties_fallback_and_shaded_jar_ambiguity_fail_closed(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            fallback = root / "fallback-3.0.jar"
            with zipfile.ZipFile(fallback, "w") as archive:
                archive.writestr("META-INF/maven/org.example/fallback/pom.properties", "groupId=org.example\nartifactId=fallback\nversion=3.0\n")
                archive.writestr("NOTICE", b"fallback notice")
            output = root / "generated"
            collector.collect_dependency_notices(self.classpath(root, fallback), output)
            index = (output / "META-INF/elthoria/THIRD-PARTY-NOTICES.txt").read_text(encoding="utf-8")
            self.assertIn("org.example:fallback:3.0:classifier=<none>", index)

            shaded = root / "shaded.jar"
            with zipfile.ZipFile(shaded, "w") as archive:
                archive.writestr("META-INF/maven/org.example/one/pom.properties", "groupId=org.example\nartifactId=one\nversion=1\n")
                archive.writestr("META-INF/maven/org.example/two/pom.properties", "groupId=org.example\nartifactId=two\nversion=2\n")
                archive.writestr("LICENSE", b"ambiguous")
            with self.assertRaisesRegex(collector.CollectorError, "ambiguous shaded-JAR"):
                collector.collect_dependency_notices(self.classpath(root, shaded), root / "shaded-output")

    def test_zip_slip_symlink_and_duplicate_entries_are_explicit_failures(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            unsafe = self.maven_jar(root, "org.example", "unsafe", "1", entries=(("../LICENSE", b"bad"),))
            with self.assertRaisesRegex(collector.CollectorError, "ZIP-slip"):
                collector.collect_dependency_notices(self.classpath(root, unsafe), root / "unsafe-output")

            symlink = root / "repository/org/example/link/1/link-1.jar"
            symlink.parent.mkdir(parents=True)
            with zipfile.ZipFile(symlink, "w") as archive:
                info = zipfile.ZipInfo("LICENSE")
                info.create_system = 3
                info.external_attr = (stat.S_IFLNK | 0o777) << 16
                archive.writestr(info, b"target")
            with self.assertRaisesRegex(collector.CollectorError, "ZIP symlink"):
                collector.collect_dependency_notices(self.classpath(root, symlink), root / "symlink-output")

            duplicate = root / "repository/org/example/duplicate/1/duplicate-1.jar"
            duplicate.parent.mkdir(parents=True)
            with warnings.catch_warnings():
                warnings.simplefilter("ignore", UserWarning)
                with zipfile.ZipFile(duplicate, "w") as archive:
                    archive.writestr("LICENSE", b"one")
                    archive.writestr("LICENSE", b"two")
            with self.assertRaisesRegex(collector.CollectorError, "duplicate ZIP entry"):
                collector.collect_dependency_notices(self.classpath(root, duplicate), root / "duplicate-output")

    def test_oversized_invalid_nonzip_and_missing_inputs_fail(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            oversized = self.maven_jar(root, "org.example", "large", "1", entries=(("LICENSE", b"12345"),))
            with self.assertRaisesRegex(collector.CollectorError, "per-entry size bound"):
                collector.collect_dependency_notices(
                    self.classpath(root, oversized),
                    root / "large-output",
                    limits=collector.Limits(max_legal_entry_bytes=4),
                )

            bounded = self.maven_jar(
                root,
                "org.example",
                "bounded",
                "1",
                entries=(("LICENSE", b"123"), ("NOTICE", b"456")),
            )
            with self.assertRaisesRegex(collector.CollectorError, "entry-count bound"):
                collector.collect_dependency_notices(
                    self.classpath(root, bounded),
                    root / "entry-count-output",
                    limits=collector.Limits(max_zip_entries=1),
                )
            with self.assertRaisesRegex(collector.CollectorError, "total size bound"):
                collector.collect_dependency_notices(
                    self.classpath(root, bounded),
                    root / "total-size-output",
                    limits=collector.Limits(max_total_legal_bytes=5),
                )

            nonzip = root / "repository/org/example/nonzip/1/nonzip-1.jar"
            nonzip.parent.mkdir(parents=True)
            nonzip.write_bytes(b"not a zip")
            with self.assertRaisesRegex(collector.CollectorError, "valid ZIP/JAR"):
                collector.collect_dependency_notices(self.classpath(root, nonzip), root / "nonzip-output")

            missing = root / "repository/org/example/missing/1/missing-1.jar"
            with self.assertRaisesRegex(collector.CollectorError, "missing classpath input"):
                collector.collect_dependency_notices(self.classpath(root, missing), root / "missing-output")

            reactor_dir = root / "reactor-classes"
            reactor_dir.mkdir()
            with self.assertRaisesRegex(collector.CollectorError, "reactor directory"):
                collector.collect_dependency_notices(self.classpath(root, reactor_dir), root / "reactor-output")

    def test_stale_generated_bundle_is_removed_but_supplied_output_survives(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            jar = self.maven_jar(root, "org.example", "stale", "1", entries=(("LICENSE", b"old"),))
            output = root / "generated"
            output.mkdir()
            (output / "keep.txt").write_text("supplied", encoding="utf-8")
            collector.collect_dependency_notices(self.classpath(root, jar), output)
            owned = output / "META-INF/elthoria"
            (owned / "stale-manual-file.txt").write_text("must disappear", encoding="utf-8")

            with zipfile.ZipFile(jar, "w") as archive:
                archive.writestr("classes/Only.class", b"class")
            collector.collect_dependency_notices(self.classpath(root, jar), output)
            index = (owned / "THIRD-PARTY-NOTICES.txt").read_text(encoding="utf-8")

            self.assertTrue((output / "keep.txt").exists())
            self.assertFalse((owned / "stale-manual-file.txt").exists())
            self.assertFalse((owned / "third-party").exists())
            self.assertIn("License/notice resources: missing (human review required)", index)
            self.assertNotIn("/", index.split("Dependencies:", 1)[1].split("\n", 1)[0])

    def test_coordinate_separators_cannot_collide(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            first = self.maven_jar(root, "g--x", "a", "1", entries=(("LICENSE", b"one"),))
            second = self.maven_jar(root, "g", "x--a", "1", entries=(("LICENSE", b"two"),))
            output = root / "generated"
            dependencies = collector.collect_dependency_notices(self.classpath(root, first, second), output)
            self.assertNotEqual(dependencies[0].coordinate.safe_directory, dependencies[1].coordinate.safe_directory)
            for dependency, expected in zip(dependencies, (b"one", b"two")):
                path = output / "META-INF/elthoria/third-party" / dependency.coordinate.safe_directory / "LICENSE"
                self.assertEqual(expected, path.read_bytes())

    def test_metadata_fallback_requires_unambiguous_classifier_filename(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for filename, metadata_classifier, expected in (
                ("fallback-3.0-linux.jar", "", "linux"),
                ("downloaded.jar", "", None),
                ("fallback-3.0-linux.jar", "classifier=windows\n", None),
            ):
                jar = root / filename
                with zipfile.ZipFile(jar, "w") as archive:
                    archive.writestr("META-INF/maven/org.example/fallback/pom.properties",
                                     "groupId=org.example\nartifactId=fallback\nversion=3.0\n" + metadata_classifier)
                if expected is None:
                    with self.assertRaises(collector.CollectorError):
                        collector.resolve_coordinate(jar)
                else:
                    self.assertEqual(expected, collector.resolve_coordinate(jar)[0].classifier)

    def test_control_characters_in_archive_paths_fail_closed(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for character in ("\n", "\t", "\x1b", "\x7f"):
                jar = self.maven_jar(root, "g", "a", "1", entries=(("LICENSE" + character + "forged", b"bad"),))
                with self.assertRaisesRegex(collector.CollectorError, "unsafe ZIP entry path"):
                    collector.collect_dependency_notices(self.classpath(root, jar), root / "generated")

    def test_interrupted_staging_is_outside_packaged_output(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            jar = self.maven_jar(root, "g", "a", "1", entries=(("LICENSE", b"legal"),))
            output = root / "classes"
            real_mkdtemp = tempfile.mkdtemp
            with patch.object(collector.tempfile, "mkdtemp", wraps=real_mkdtemp) as staging:
                with patch.object(collector, "_scan_jar", side_effect=KeyboardInterrupt):
                    with self.assertRaises(KeyboardInterrupt):
                        collector.collect_dependency_notices(self.classpath(root, jar), output)
                self.assertEqual(root, Path(staging.call_args.kwargs["dir"]))
            self.assertEqual([], list(output.rglob("*")))
            self.assertEqual(1, len(list(root.glob(".elthoria-notices-staging-*"))))

    def test_project_pom_includes_only_root_legal_resource(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            pom = root / "pom.xml"
            pom.write_text(
                "<project xmlns=\"http://maven.apache.org/POM/4.0.0\"><groupId>org.example</groupId><artifactId>module</artifactId><version>9</version></project>",
                encoding="utf-8",
            )
            (root / "LICENSE").write_text("module license", encoding="utf-8")
            (root / "src").mkdir()
            (root / "src" / "NOTICE").write_text("not recursively collected", encoding="utf-8")
            output = root / "generated"
            collector.collect_dependency_notices(self.classpath(root), output, project_pom=pom)
            index = (output / "META-INF/elthoria/THIRD-PARTY-NOTICES.txt").read_text(encoding="utf-8")

        self.assertIn("org.example:module:9:classifier=<none>", index)
        self.assertIn("LICENSE", index)
        self.assertNotIn("src/NOTICE", index)
        self.assertEqual(hashlib.sha256(b"module license").hexdigest(), index.split("SHA256: ", 1)[1].splitlines()[0])


if __name__ == "__main__":
    unittest.main()
