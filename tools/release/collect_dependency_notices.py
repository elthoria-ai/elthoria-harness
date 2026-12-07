#!/usr/bin/env python3
"""Preserve bounded dependency legal resources for an offline Elthoria release.

The collector intentionally works from the resolved JARs written by Maven's
``dependency:build-classpath`` goal.  It does not walk reactor output
folders, inspect native payloads, or make a legal-clearance determination.
Every input JAR must have a stable Maven coordinate before any resource is
copied.  Only bounded, legal-looking ZIP entries are copied into the
collector-owned ``META-INF/elthoria`` subtree of the requested output.
"""
from __future__ import annotations

import argparse
import hashlib
import os
import shutil
import stat
import sys
import tempfile
import zipfile
from dataclasses import dataclass, field
from pathlib import Path
from pathlib import PureWindowsPath
from typing import Iterable, TextIO
from urllib.parse import quote
import xml.etree.ElementTree as ET


DEFAULT_MAX_ZIP_ENTRIES = 10_000
DEFAULT_MAX_LEGAL_ENTRY_BYTES = 8 * 1024 * 1024
DEFAULT_MAX_TOTAL_LEGAL_BYTES = 64 * 1024 * 1024
MAX_ALLOWED_ZIP_ENTRIES = 100_000
MAX_ALLOWED_LEGAL_ENTRY_BYTES = 64 * 1024 * 1024
MAX_ALLOWED_TOTAL_LEGAL_BYTES = 256 * 1024 * 1024
MAX_POM_PROPERTIES_BYTES = 64 * 1024
STREAM_CHUNK_BYTES = 64 * 1024

LEGAL_PREFIXES = ("license", "notice", "copying", "copyright", "patents")
SOURCE_SUFFIXES = (".class", ".java")


class CollectorError(ValueError):
    """Raised for an unsafe, incomplete, or otherwise non-preservable input."""


@dataclass(frozen=True)
class Coordinate:
    group_id: str
    artifact_id: str
    version: str
    classifier: str | None = None

    @property
    def display(self) -> str:
        classifier = self.classifier if self.classifier else "<none>"
        return f"{self.group_id}:{self.artifact_id}:{self.version}:classifier={classifier}"

    @property
    def safe_directory(self) -> str:
        safe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789._"
        encoded = [quote(part, safe=safe).replace("-", "%2D") for part in (self.group_id, self.artifact_id, self.version)]
        if self.classifier is None:
            encoded.append("classifier-absent")
        else:
            encoded.extend(("classifier-present", quote(self.classifier, safe=safe).replace("-", "%2D")))
        # Hyphens are escaped in coordinate components, so the double-hyphen
        # separators make this directory name injective rather than merely
        # convenient-looking.  This prevents ownership collisions.
        return "coord-" + "--".join(encoded)


def _coordinate_sort_key(coordinate: Coordinate) -> tuple[str, str, str, str]:
    return coordinate.group_id, coordinate.artifact_id, coordinate.version, coordinate.classifier or ""


@dataclass
class LegalResource:
    original_path: str
    preserved_path: str
    size: int
    sha256: str


@dataclass
class Dependency:
    coordinate: Coordinate
    provenance: str
    resources: list[LegalResource] = field(default_factory=list)


@dataclass
class Limits:
    max_zip_entries: int = DEFAULT_MAX_ZIP_ENTRIES
    max_legal_entry_bytes: int = DEFAULT_MAX_LEGAL_ENTRY_BYTES
    max_total_legal_bytes: int = DEFAULT_MAX_TOTAL_LEGAL_BYTES

    def validate(self) -> None:
        if not 1 <= self.max_zip_entries <= MAX_ALLOWED_ZIP_ENTRIES:
            raise CollectorError("max ZIP entry count is outside the safe bound")
        if not 1 <= self.max_legal_entry_bytes <= MAX_ALLOWED_LEGAL_ENTRY_BYTES:
            raise CollectorError("max legal-entry size is outside the safe bound")
        if not 1 <= self.max_total_legal_bytes <= MAX_ALLOWED_TOTAL_LEGAL_BYTES:
            raise CollectorError("max selected legal bytes is outside the safe bound")


def _archive_label(path: Path) -> str:
    """Return a non-sensitive input label suitable for an error message."""
    return path.name or "<jar>"


def _coordinate_component(value: str, label: str) -> str:
    if not isinstance(value, str) or not value or value.strip() != value:
        raise CollectorError(f"{label} is missing or has surrounding whitespace")
    if any(character in value for character in "\x00\r\n") or any(character.isspace() for character in value):
        raise CollectorError(f"{label} contains unsafe whitespace")
    if "/" in value or "\\" in value or "${" in value:
        raise CollectorError(f"{label} is not a concrete Maven coordinate component")
    return value


def _make_coordinate(group_id: str, artifact_id: str, version: str, classifier: str | None) -> Coordinate:
    group_id = _coordinate_component(group_id, "groupId")
    artifact_id = _coordinate_component(artifact_id, "artifactId")
    version = _coordinate_component(version, "version")
    if classifier is not None:
        classifier = _coordinate_component(classifier, "classifier")
        if not classifier:
            classifier = None
    return Coordinate(group_id, artifact_id, version, classifier)


def _maven_layout_coordinate(path: Path) -> Coordinate | None:
    """Resolve a conventional local-repository path without exposing it."""
    parts = path.resolve().parts
    for marker_index in range(len(parts) - 1, -1, -1):
        if parts[marker_index].casefold() != "repository":
            continue
        relative = parts[marker_index + 1 :]
        if len(relative) < 4:
            continue
        group_parts = relative[:-3]
        artifact_id, version, filename = relative[-3:]
        if not group_parts or not filename.lower().endswith(".jar"):
            continue
        stem = filename[:-4]
        expected = f"{artifact_id}-{version}"
        if stem == expected:
            classifier = None
        elif stem.startswith(expected + "-") and stem[len(expected) + 1 :]:
            classifier = stem[len(expected) + 1 :]
        else:
            # A timestamped snapshot or an otherwise unusual filename is not
            # safely attributable by path alone.  Let pom.properties be tried.
            continue
        return _make_coordinate(".".join(group_parts), artifact_id, version, classifier)
    return None


def _open_zip(path: Path) -> zipfile.ZipFile:
    try:
        return zipfile.ZipFile(path, "r")
    except (OSError, zipfile.BadZipFile, zipfile.LargeZipFile) as exc:
        raise CollectorError(f"{_archive_label(path)} is missing, unreadable, or not a valid ZIP/JAR") from exc


def _parse_properties(raw: bytes, label: str) -> dict[str, str]:
    if len(raw) > MAX_POM_PROPERTIES_BYTES:
        raise CollectorError(f"{label} provenance metadata exceeds its bound")
    try:
        text = raw.decode("utf-8")
    except UnicodeDecodeError as exc:
        raise CollectorError(f"{label} provenance metadata is not UTF-8") from exc
    values: dict[str, str] = {}
    for line_number, line in enumerate(text.splitlines(), start=1):
        stripped = line.strip()
        if not stripped or stripped.startswith("#") or stripped.startswith("!"):
            continue
        separator = "=" if "=" in stripped else ":" if ":" in stripped else None
        if separator is None:
            raise CollectorError(f"{label} provenance metadata has an invalid line {line_number}")
        key, value = stripped.split(separator, 1)
        key, value = key.strip(), value.strip()
        if key:
            values[key] = value
    return values


def _pom_properties_coordinates(archive: zipfile.ZipFile, label: str, limits: Limits) -> list[Coordinate]:
    try:
        infos = archive.infolist()
    except (OSError, zipfile.BadZipFile) as exc:
        raise CollectorError(f"{label} has unreadable ZIP metadata") from exc
    if len(infos) > limits.max_zip_entries:
        raise CollectorError(f"{label} exceeds the ZIP entry-count bound")

    coordinates: list[Coordinate] = []
    for info in infos:
        name = info.filename.replace("\\", "/")
        parts = name.split("/")
        if len(parts) < 5:
            continue
        if parts[0].casefold() != "meta-inf" or parts[1].casefold() != "maven" or parts[-1].casefold() != "pom.properties":
            continue
        if info.flag_bits & 0x1:
            raise CollectorError(f"{label} contains an encrypted provenance entry")
        if info.is_dir() or info.file_size > MAX_POM_PROPERTIES_BYTES:
            raise CollectorError(f"{label} has oversized or invalid provenance metadata")
        try:
            raw = archive.read(info)
        except (OSError, RuntimeError, ValueError, zipfile.BadZipFile) as exc:
            raise CollectorError(f"{label} has unreadable provenance metadata") from exc
        values = _parse_properties(raw, label)
        required = ("groupId", "artifactId", "version")
        if any(not values.get(key) for key in required):
            raise CollectorError(f"{label} provenance metadata is missing groupId, artifactId, or version")
        coordinates.append(_make_coordinate(values["groupId"], values["artifactId"], values["version"], values.get("classifier") or None))
    return coordinates


def resolve_coordinate(path: Path, limits: Limits | None = None) -> tuple[Coordinate, str]:
    """Resolve one input JAR, preferring repository layout over metadata."""
    limits = limits or Limits()
    limits.validate()
    coordinate = _maven_layout_coordinate(path)
    if coordinate is not None:
        return coordinate, "maven-repository-layout"
    with _open_zip(path) as archive:
        coordinates = _pom_properties_coordinates(archive, _archive_label(path), limits)
    unique = sorted(set(coordinates), key=_coordinate_sort_key)
    if len(unique) != 1:
        if len(unique) > 1:
            raise CollectorError(f"{_archive_label(path)} has ambiguous shaded-JAR provenance metadata")
        raise CollectorError(f"{_archive_label(path)} has no safely identifiable Maven coordinate")
    coordinate = unique[0]
    expected = f"{coordinate.artifact_id}-{coordinate.version}"
    stem = path.name[:-4]
    if stem == expected:
        classifier = None
    elif stem.startswith(expected + "-") and stem[len(expected) + 1 :]:
        classifier = stem[len(expected) + 1 :]
    else:
        raise CollectorError(f"{_archive_label(path)} filename cannot establish its Maven classifier")
    if coordinate.classifier is not None and coordinate.classifier != classifier:
        raise CollectorError(f"{_archive_label(path)} classifier contradicts provenance metadata")
    return _make_coordinate(coordinate.group_id, coordinate.artifact_id, coordinate.version, classifier), "META-INF/maven/pom.properties+filename"


def _validate_archive_entry_name(name: str, *, is_directory: bool, label: str) -> str:
    if not isinstance(name, str) or not name or any(ord(c) < 32 or ord(c) == 127 for c in name) or "\\" in name:
        raise CollectorError(f"{label} contains an unsafe ZIP entry path")
    if name.startswith("/") or PureWindowsPath(name).drive or PureWindowsPath(name).root:
        raise CollectorError(f"{label} contains an absolute ZIP entry path")
    candidate = name[:-1] if is_directory and name.endswith("/") else name
    if not candidate:
        raise CollectorError(f"{label} contains an empty ZIP entry path")
    parts = candidate.split("/")
    if any(part in ("", ".", "..") for part in parts):
        raise CollectorError(f"{label} contains a ZIP-slip path")
    return candidate


def _is_symlink(info: zipfile.ZipInfo) -> bool:
    mode = (info.external_attr >> 16) & 0o170000
    return mode == stat.S_IFLNK


def _is_legal_resource(path: str) -> bool:
    parts = path.split("/")
    basename = parts[-1].casefold()
    if basename.endswith(SOURCE_SUFFIXES):
        return False
    if any(basename.startswith(prefix) for prefix in LEGAL_PREFIXES):
        return True
    return len(parts) >= 2 and parts[-2].casefold() == "meta-inf" and basename == "dependencies"


def _read_classpath(path: Path) -> list[Path]:
    if path.is_symlink():
        raise CollectorError("classpath file may not be a symlink")
    try:
        raw = path.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as exc:
        raise CollectorError("cannot read the Maven classpath output") from exc
    paths: list[Path] = []
    for line in raw.replace("\r\n", "\n").split("\n"):
        for token in line.split(os.pathsep):
            token = token.strip()
            if token:
                paths.append(Path(token).expanduser())
    return paths


def _validate_input_jar(path: Path) -> Path:
    if path.is_symlink():
        raise CollectorError(f"{_archive_label(path)} is a symlink and is not an explicit resolved JAR")
    if not path.exists():
        raise CollectorError(f"{_archive_label(path)} is a missing classpath input")
    if not path.is_file():
        raise CollectorError(f"{_archive_label(path)} is a reactor directory or non-file classpath input")
    if path.suffix.casefold() != ".jar":
        raise CollectorError(f"{_archive_label(path)} is not an explicit .jar classpath input")
    return path


def _stream_to_file(source: object, destination: Path, expected_size: int, label: str) -> tuple[int, str]:
    digest = hashlib.sha256()
    written = 0
    try:
        with destination.open("xb") as output:
            while True:
                chunk = source.read(STREAM_CHUNK_BYTES)  # type: ignore[attr-defined]
                if not chunk:
                    break
                written += len(chunk)
                if written > expected_size:
                    raise CollectorError(f"{label} produced more bytes than its ZIP metadata declares")
                digest.update(chunk)
                output.write(chunk)
    except CollectorError:
        raise
    except (OSError, RuntimeError, ValueError, zipfile.BadZipFile) as exc:
        raise CollectorError(f"{label} could not be preserved") from exc
    if written != expected_size:
        raise CollectorError(f"{label} ended before its declared size")
    return written, digest.hexdigest()


def _destination_for(stage_owned: Path, coordinate: Coordinate, original_path: str) -> Path:
    destination = stage_owned / "third-party" / coordinate.safe_directory
    for part in original_path.split("/"):
        destination /= part
    return destination


def _scan_jar(path: Path, dependency: Dependency, stage_owned: Path, limits: Limits, total_selected: int) -> int:
    label = _archive_label(path)
    with _open_zip(path) as archive:
        try:
            infos = archive.infolist()
        except (OSError, zipfile.BadZipFile) as exc:
            raise CollectorError(f"{label} has unreadable ZIP metadata") from exc
        if len(infos) > limits.max_zip_entries:
            raise CollectorError(f"{label} exceeds the ZIP entry-count bound")

        seen_names: set[str] = set()
        for info in infos:
            safe_name = _validate_archive_entry_name(info.filename, is_directory=info.is_dir(), label=label)
            canonical = safe_name.casefold()
            if canonical in seen_names:
                raise CollectorError(f"{label} contains a duplicate ZIP entry name: {safe_name}")
            seen_names.add(canonical)
            if _is_symlink(info):
                raise CollectorError(f"{label} contains a ZIP symlink entry: {safe_name}")
            if info.flag_bits & 0x1:
                raise CollectorError(f"{label} contains an encrypted ZIP entry: {safe_name}")
            if info.is_dir() or not _is_legal_resource(safe_name):
                continue
            if info.file_size > limits.max_legal_entry_bytes:
                raise CollectorError(f"{label} legal entry exceeds its per-entry size bound: {safe_name}")
            if total_selected + info.file_size > limits.max_total_legal_bytes:
                raise CollectorError(f"selected legal resources exceed the total size bound at {label}")
            destination = _destination_for(stage_owned, dependency.coordinate, safe_name)
            destination.parent.mkdir(parents=True, exist_ok=True)
            try:
                with archive.open(info, "r") as source:
                    written, digest = _stream_to_file(source, destination, info.file_size, f"{label}:{safe_name}")
            except (OSError, RuntimeError, ValueError, zipfile.BadZipFile) as exc:
                raise CollectorError(f"{label}:{safe_name} could not be opened") from exc
            preserved = destination.relative_to(stage_owned).as_posix()
            dependency.resources.append(LegalResource(safe_name, preserved, written, digest))
            total_selected += written
    return total_selected


def _project_coordinate(pom_path: Path) -> Coordinate:
    if pom_path.is_symlink() or not pom_path.is_file():
        raise CollectorError("project POM is missing, not a file, or is a symlink")
    try:
        root = ET.parse(pom_path).getroot()
    except (OSError, ET.ParseError) as exc:
        raise CollectorError("project POM is not readable XML") from exc

    def child(parent: ET.Element, name: str) -> str | None:
        for item in list(parent):
            if item.tag.rsplit("}", 1)[-1] == name:
                return item.text.strip() if item.text else None
        return None

    parent = next((item for item in list(root) if item.tag.rsplit("}", 1)[-1] == "parent"), None)
    group_id = child(root, "groupId") or (child(parent, "groupId") if parent is not None else None)
    artifact_id = child(root, "artifactId")
    version = child(root, "version") or (child(parent, "version") if parent is not None else None)
    classifier = child(root, "classifier")
    if not group_id or not artifact_id or not version:
        raise CollectorError("project POM does not provide a safely identifiable coordinate")
    return _make_coordinate(group_id, artifact_id, version, classifier)


def _project_resources(pom_path: Path, dependency: Dependency, stage_owned: Path, limits: Limits, total_selected: int) -> int:
    """Include only legal-looking files directly beside the supplied module POM."""
    base = pom_path.parent
    try:
        children = sorted(base.iterdir(), key=lambda item: item.name.casefold())
    except OSError as exc:
        raise CollectorError("project POM directory cannot be enumerated") from exc
    for child in children:
        if child.is_symlink():
            if _is_legal_resource(child.name):
                raise CollectorError(f"project legal resource is a symlink: {child.name}")
            continue
        if not child.is_file() or not _is_legal_resource(child.name):
            continue
        try:
            size = child.stat().st_size
        except OSError as exc:
            raise CollectorError(f"project legal resource cannot be inspected: {child.name}") from exc
        if size > limits.max_legal_entry_bytes:
            raise CollectorError(f"project legal resource exceeds its per-entry size bound: {child.name}")
        if total_selected + size > limits.max_total_legal_bytes:
            raise CollectorError("selected legal resources exceed the total size bound at project resources")
        destination = _destination_for(stage_owned, dependency.coordinate, child.name)
        destination.parent.mkdir(parents=True, exist_ok=True)
        try:
            with child.open("rb") as source:
                written, digest = _stream_to_file(source, destination, size, f"project:{child.name}")
        except OSError as exc:
            raise CollectorError(f"project legal resource could not be preserved: {child.name}") from exc
        dependency.resources.append(LegalResource(child.name, destination.relative_to(stage_owned).as_posix(), written, digest))
        total_selected += written
    return total_selected


def _validate_output(output: Path) -> None:
    if output.is_symlink():
        raise CollectorError("output directory may not be a symlink")
    if output.exists() and not output.is_dir():
        raise CollectorError("output path must be a directory")
    if not output.exists():
        try:
            output.mkdir(parents=True)
        except OSError as exc:
            raise CollectorError("cannot create output directory") from exc
    meta_inf = output / "META-INF"
    owned = meta_inf / "elthoria"
    for path, label in ((meta_inf, "output META-INF"), (owned, "collector-owned output subtree")):
        if path.is_symlink():
            raise CollectorError(f"{label} may not be a symlink")
        if path.exists() and not path.is_dir():
            raise CollectorError(f"{label} must be a directory")
    if owned.exists():
        _reject_symlinks(owned)


def _reject_symlinks(root: Path) -> None:
    try:
        for entry in root.rglob("*"):
            if entry.is_symlink():
                raise CollectorError(f"collector-owned output subtree contains a symlink: {entry.name}")
    except OSError as exc:
        raise CollectorError("collector-owned output subtree cannot be inspected") from exc


def _render_index(dependencies: Iterable[Dependency]) -> str:
    ordered = sorted(dependencies, key=lambda dependency: _coordinate_sort_key(dependency.coordinate))
    lines = [
        "Elthoria third-party legal-resource preservation index",
        "This is a deterministic preservation record, not legal clearance or licensing advice.",
        "Missing resources require human review; not every dependency ships a license or notice.",
        "",
        f"Dependencies: {len(ordered)}",
    ]
    for dependency in ordered:
        coordinate = dependency.coordinate
        resources = sorted(dependency.resources, key=lambda resource: resource.original_path)
        lines.extend(
            [
                "",
                f"Dependency: {coordinate.display}",
                f"Provenance: {dependency.provenance}",
                f"Coordinate directory: {coordinate.safe_directory}",
                f"License/notice resources: {'present' if resources else 'missing (human review required)'}",
            ]
        )
        for resource in resources:
            lines.extend(
                [
                    f"  - {resource.original_path}",
                    f"    SHA256: {resource.sha256}",
                    f"    Preserved as: {resource.preserved_path}",
                ]
            )
    return "\n".join(lines) + "\n"


def _commit_output(output: Path, stage_root: Path) -> None:
    meta_inf = output / "META-INF"
    owned = meta_inf / "elthoria"
    staged_owned = stage_root / "META-INF" / "elthoria"
    meta_inf.mkdir(exist_ok=True)
    if owned.exists() or owned.is_symlink():
        if owned.is_symlink():
            raise CollectorError("collector-owned output subtree may not be a symlink")
        _reject_symlinks(owned)
        shutil.rmtree(owned)
    os.replace(staged_owned, owned)


def collect_dependency_notices(
    classpath_file: Path,
    output: Path,
    *,
    project_pom: Path | None = None,
    limits: Limits | None = None,
) -> list[Dependency]:
    """Collect fully before replacing only ``output/META-INF/elthoria``."""
    limits = limits or Limits()
    limits.validate()
    input_paths = _read_classpath(classpath_file)
    resolved: list[tuple[Path, Coordinate, str]] = []
    seen_paths: set[Path] = set()
    seen_coordinates: set[Coordinate] = set()
    for raw_path in input_paths:
        jar = _validate_input_jar(raw_path)
        canonical_path = jar.resolve()
        if canonical_path in seen_paths:
            raise CollectorError(f"duplicate classpath JAR input: {_archive_label(jar)}")
        seen_paths.add(canonical_path)
        coordinate, provenance = resolve_coordinate(jar, limits)
        if coordinate in seen_coordinates:
            raise CollectorError(f"duplicate dependency coordinate: {coordinate.display}")
        seen_coordinates.add(coordinate)
        resolved.append((jar, coordinate, provenance))

    dependencies = [Dependency(coordinate, provenance) for _, coordinate, provenance in resolved]
    if project_pom is not None:
        project_coordinate = _project_coordinate(project_pom)
        if project_coordinate in seen_coordinates:
            raise CollectorError(f"project coordinate duplicates a dependency: {project_coordinate.display}")
        project_dependency = Dependency(project_coordinate, "project-pom")
        dependencies.append(project_dependency)
        seen_coordinates.add(project_coordinate)

    _validate_output(output)
    stage_parent = Path(tempfile.mkdtemp(prefix=".elthoria-notices-staging-", dir=str(output.parent)))
    stage_owned = stage_parent / "META-INF" / "elthoria"
    stage_owned.mkdir(parents=True)
    total_selected = 0
    try:
        for (jar, _, _), dependency in zip(resolved, dependencies):
            total_selected = _scan_jar(jar, dependency, stage_owned, limits, total_selected)
        if project_pom is not None:
            total_selected = _project_resources(project_pom, dependencies[-1], stage_owned, limits, total_selected)
        with (stage_owned / "THIRD-PARTY-NOTICES.txt").open("w", encoding="utf-8", newline="\n") as index_file:
            index_file.write(_render_index(dependencies))
        _commit_output(output, stage_parent)
        shutil.rmtree(stage_parent, ignore_errors=True)
    except Exception:
        shutil.rmtree(stage_parent, ignore_errors=True)
        raise
    return dependencies


def _bounded_int(value: str, *, label: str, maximum: int) -> int:
    try:
        parsed = int(value)
    except ValueError as exc:
        raise argparse.ArgumentTypeError(f"{label} must be an integer") from exc
    if not 1 <= parsed <= maximum:
        raise argparse.ArgumentTypeError(f"{label} must be between 1 and {maximum}")
    return parsed


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--classpath-file", required=True, type=Path, help="Maven dependency:build-classpath output")
    parser.add_argument("--output", required=True, type=Path, help="generated resources directory")
    parser.add_argument("--project-pom", type=Path, help="optional module POM; only root legal resources are included")
    parser.add_argument("--max-zip-entries", type=lambda value: _bounded_int(value, label="--max-zip-entries", maximum=MAX_ALLOWED_ZIP_ENTRIES), default=DEFAULT_MAX_ZIP_ENTRIES)
    parser.add_argument("--max-legal-entry-bytes", type=lambda value: _bounded_int(value, label="--max-legal-entry-bytes", maximum=MAX_ALLOWED_LEGAL_ENTRY_BYTES), default=DEFAULT_MAX_LEGAL_ENTRY_BYTES)
    parser.add_argument("--max-total-legal-bytes", type=lambda value: _bounded_int(value, label="--max-total-legal-bytes", maximum=MAX_ALLOWED_TOTAL_LEGAL_BYTES), default=DEFAULT_MAX_TOTAL_LEGAL_BYTES)
    return parser


def main(argv: list[str] | None = None, *, stderr: TextIO | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)
    error_stream = stderr or sys.stderr
    try:
        dependencies = collect_dependency_notices(
            args.classpath_file,
            args.output,
            project_pom=args.project_pom,
            limits=Limits(args.max_zip_entries, args.max_legal_entry_bytes, args.max_total_legal_bytes),
        )
    except (CollectorError, OSError) as exc:
        print(f"error: {exc}", file=error_stream)
        return 2
    print(f"preserved legal resources for {len(dependencies)} dependencies under {args.output / 'META-INF' / 'elthoria'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
