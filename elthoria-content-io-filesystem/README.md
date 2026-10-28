# Elthoria Content I/O Filesystem

Optional, framework-neutral implementation of the `ContentArchiveStore` port from
`elthoria-content-io`. The core module does not depend on this adapter. Hosts opt in
with `org.example:elthoria-content-io-filesystem` and construct the unchanged public
`ai.elthoria.contentio.FileSystemContentArchiveStore(Path, ObjectMapper)` API.
There is no Spring configuration, persistence framework, or game dependency here.

```java
ContentArchiveStore archives = new FileSystemContentArchiveStore(
        Path.of("data", "content-archives"), configuredObjectMapper);
```

The host owns the directory and Jackson configuration. Supply an `ObjectMapper`
that supports the `Instant` in archive metadata (for example, register Jackson's
`JavaTimeModule`). The adapter copies that mapper; it does not add modules or mutate
the caller's configuration. `jackson-datatype-jsr310` is a **test-only** dependency
in this module, not a runtime auto-configuration mechanism.

## Preserved storage contract

- `root()` exposes the absolute, normalized root; the directory is initialized
  lazily on storage operations.
- Each archive is a directory named by its validated archive ID, containing
  `metadata.json` and the original `bundle.json` bytes.
- Saves are create-only. Publication and deletion require filesystem atomic
  directory moves; unsupported atomic moves report `STORE_FAILURE` rather than
  silently falling back to non-atomic writes.
- Dot-prefixed staging/deletion directories are excluded from discovery. Failed
  saves attempt staging cleanup; a crash can leave hidden work for the operator.
- Invalid IDs, corrupt/missing files, mismatched metadata IDs and content lengths,
  and symbolic links at the root, archive directory, or archive-file boundary
  retain the existing stable archive errors.

The focused JUnit suite uses temporary directories and no game fixtures. It retains
all moved archive regressions and covers failure cleanup, immutable collisions,
restart behavior, invalid IDs, metadata/content corruption, and symlink boundaries.
The game's `AuthoringConfigTest` remains a host composition test in the game.

## Consumer wiring

Publish this module alongside `elthoria-content-io`, manage its version in the
harness BOM, and add it explicitly to hosts that need filesystem archives. It must
not become a dependency of the core content-I/O module merely to expose this one
implementation. The game's existing `AuthoringConfig` and
`elthoria.content-archive.directory` property remain unchanged; only its Maven
artifact dependency is needed after the source move.
