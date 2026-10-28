# Elthoria headless release boundary

This is a **release-hygiene packet**, not a publication or legal certification. It
records what a later clean-repository extraction may consider and gives the parent
build/packaging work a bounded gate. It does not copy, export, delete, install, or
publish anything.

## Product boundary

The public candidate is a complete playable **headless** Elthoria harness:

- the Spring/JPA application and existing persistence remain the composition root;
- the world-simulation model, deterministic engine, graph/reasoning ports, campaign
  state, initiative, combat, maps, and MCP tools remain available to the harness;
- `elthoria-mcp-server` remains a thin standalone launcher around the full
  application artifact, with SSE and stdio transports;
- the external Kompile process is the GM/orchestration client, not a second Elthoria
  server and not a replacement for the application database;
- user-owned tables, lore, and rule documents are imported into a local workspace;
  proprietary or private rows are not part of this candidate.

The Angular workspace is an experimental, separately releasable component. A
headless release must not require Angular, Node, browser bundles, source maps, or
`node_modules`. Existing `ui.deps` and `ui.dev` Maven switches remain opt-in
for developers and are not release gates for this packet.

This boundary intentionally retains the current Maven modules and JPA adapters.
It is not a one-repository-per-module rewrite and does not move runtime ownership
between artifacts.

## Candidate selection policy

`release/manifest.json` is an explicit candidate manifest. It is not a recursive
"find anything that looks public" scanner:

1. Only paths matching a manifest `source.allow` selector are candidates.
2. A deny selector wins before an allow selector. Known workspaces, generated
   output, browser output, source maps, database/export files, backups, and known
   Mythic/private roots are mechanically excluded with a category and reason.
3. A path outside both lists is **unresolved provenance**. It is never silently
   approved, even when its filename looks harmless.
4. `reviewed` must be a real JSON boolean. A reviewed selector must be an exact
   path; wildcard selectors are never approval shortcuts.
5. Candidate entries owned by packaging/content work remain `reviewed: false` until
   their owner supplies source, license, dependency, and provenance evidence.
6. The exact authored release docs/checker paths are marked reviewed; the root
   `pom.xml` is an unreviewed candidate needed for build context. `LICENSE` is a
   candidate selection entry, not legal certification.
7. A candidate manifest may be used to drive a later clean extraction, but this
   packet never performs that extraction.

The checker emits only safe categories and manifest selectors. It does not print
file contents, database values, campaign names, corpus text, or concrete paths for
unresolved entries.

## Artifact closure

The checker can inspect a distribution directory or JAR/ZIP without extracting it.
For each archive it checks, within configured bounds:

- unsafe/duplicate archive names;
- distribution files (`bin/`, `lib/`, `libexec/`, and `share/`) against their own
  explicit allowlist; unknown files are unresolved rather than auto-approved;
- required distribution artifacts at exactly `lib/elthoria-mcp-server.jar` and
  `lib/elthoria-app.jar` when a distribution directory is supplied;
- every distribution file, including outer JAR/ZIP files, against the explicit
  `distributionAllow` list. A valid-looking archive in an unknown/private folder
  is not accepted or counted as a required artifact;
- nested JARs up to the manifest depth/size limits;
- browser `static/**`, source maps, database dumps/traces/backups, and Mythic
  content/classes as hard blocks;
- every other entry against an explicit artifact allowlist. Unknown binaries,
  fonts, images, JavaScript, native libraries, or content remain unresolved.

The bounded metadata scan is intentionally conservative for a large shaded JAR:
each archive has at most 250,000 entries and 10 GiB of declared uncompressed
size. Nested closure is limited to depth 2, 512 nested archives, 200,000 nested
entries, 250,000 nested metadata work items, 8 GiB of aggregate nested declared
size, and 512 MiB of aggregate nested JAR bytes read. A nested JAR at the depth
limit produces a scan-limit failure rather than being silently treated as
complete. Non-JAR entries are checked by metadata and are never loaded into
memory; the checker never extracts archives.

Distribution files and archive candidates are collected in one directory walk.
The same entry-count limit includes directories and symlinks; exceeding it or
encountering an unreadable entry stops archive inspection rather than starting a
second unbounded traversal. Symlinks and special files are never opened as archives.
Source and distribution directory-read errors produce fail-closed categories without
printing private paths. These checks assume an unchanged staging tree during review.

For outer archives within the entry-count bound, the checker also reports declared
compressed/uncompressed bytes, entry counts, and the largest declared entry by
fixed diagnostic category. This metadata remains available on a size-limit failure
without reading payloads or revealing filenames. Nested contents are not double
counted. These labels are size diagnostics, not provenance approval, and do not
change any rejection limit.

A broad class/resource selector is still review-gated. It is not evidence that a
class is original, third-party-compatible, or safe to publish. The parent must
review the final shaded JAR and nested dependency closure, including license
notices and resource provenance. The repository's root MIT license cannot clear
third-party assets or Mythic material.

## Ownership and integration

This packet owns only:

- `release/manifest.json`;
- `release/architecture.md` and `release/user-guide.md`;
- `tools/release/check_release.py` and its isolated synthetic tests;
- the public boundary additions to `elthoria-mcp-server/README.md`.

The packaging worker owns POMs, distribution composition, runtime launchers, and
launcher tests. The content worker owns generic table implementation and private
content separation. They must supply the exact final profile, artifact names,
resource exclusions, and focused Maven evidence before a release decision.

The distribution assembly command is:

```bash
mvn -pl elthoria-mcp-server -am package -Delthoria.dist -DskipTests
```

This assembles a candidate, not a verified release. Run module tests separately
and record their results; use `-o` when all dependencies are already available
locally. Serialize Maven validation and use the disposable gameplay check in the
user guide before approving a candidate. No frontend or native/GPU build is needed
for this headless packaging path.

## Gate commands

From the repository root, the pure checker can be exercised without Maven:

```bash
python3 tools/release/test_check_release.py -v
python3 tools/release/check_release.py \
  --root . --manifest release/manifest.json --json

# After the packaging worker has produced a candidate distribution:
python3 tools/release/check_release.py \
  --root . --manifest release/manifest.json \
  --artifact elthoria-mcp-server/target/elthoria --json

# Inspect only an already-produced distribution, without scanning the worktree:
python3 tools/release/check_release.py \
  --manifest release/manifest.json \
  --artifact elthoria-mcp-server/target/elthoria \
  --artifact-only --json
```

The source-only command is expected to fail on the current development checkout:
that checkout contains unresolved source/resource provenance and private/generated
material. That failure is useful evidence, not a release certification. The
artifact-only command is a diagnostic for the exact candidate output, not a source
approval or release-ready claim; it still fails on unreviewed artifact entries.
No existing `target/` output is assumed to be fresh or safe.

## Integration evidence — 2026-09-07

The in-place headless split is implemented and its mechanical gameplay path has
been exercised. **It is not yet a public release or a set of extracted repositories.**
The backend/MCP/harness stays together; the experimental Angular UI can be extracted
and versioned separately after the source boundary is reviewed.

Parent verification against the rebuilt `elthoria.dist` candidate recorded:

| Check | Result and scope |
| --- | --- |
| Offline reactor package | Passed: 54 focused tests, zero failures/errors/skips, exactly one application shade execution. This was not the full repository test suite. |
| Release-checker synthetic tests | Passed: 26 tests, including bounded traversal, required-artifact presence, Android-payload diagnostics and fail-closed cases. |
| Both actual JAR launcher guards | Passed their structural/content exclusion checks; these guards do not approve provenance. |
| Disposable stdio gameplay | Passed on two JVM boots: empty campaign creation, original custom table, board movement/save, initiative and explicit world-week advancement, then restart recovery. The moved pawn's identity, name and position survived board load. |
| Strict distribution audit | Size bound now passes unchanged. Still rejected for 49 SQL resources and unreviewed/unresolved artifact provenance; no blanket SQL exception or provenance approval was added. |

The restart check initially exposed a real board-deserialization defect. The
Position-key compatibility fix passed nine persistence tests and the repeated
actual-distribution smoke check. That does not certify every optional board field.

These are local execution results, not a checksum-bound release attestation. The
isolated installer has now passed the opt-in acceptance below. The external GM
model turn, memory round trip and graph explanation remain separate acceptance
gates. A tool catalog or successful world-week call is not evidence that every
reasoning path has executed.

### Isolated installer acceptance

```bash
ELTHORIA_RUN_INSTALLED_DISTRIBUTION_TEST=1 \
  ELTHORIA_INSTALL_TEST_TIMEOUT_SECONDS=180 \
  python3 -m unittest tools.release.test_installed_distribution
```

The actual staged installer passed this test in **43.3s**, using a disposable HOME
and install root outside the repository. The test checked versioned component and
launcher links, installed `doctor`, gameplay state across two JVM boots, and
preservation of the existing installation and a state sentinel when an invalid
update failed preflight. It did not install into the operator's real home, and did
not exercise rollback after a late installation failure or a successful upgrade.
This result does not qualify external provider authentication or live GM chat.

### Dependency packaging follow-up — 2026-09-07

The excess payload was traced to accidental Android cross-build outputs inside
an installed ND4J dependency: `lib/arm64-v8a/**`, including temporary copies,
contributed 12,192,235,917 declared uncompressed bytes. An artifact-scoped headless
shade exclusion removes that subtree, not the Linux numerical backend. The outer
archive inventory fell from about **12.82 GiB to 1.46 GiB** uncompressed. Linux
ND4J, JNI, LLVM and OpenBLAS entries retain their previous sizes; LLVM/MLIR/BLAS
were not broadly excluded. No native source rebuild or installed dependency change
was made. This qualifies the inspected Linux candidate, not every platform.

The corrected offline package passed the same 54 focused Java tests and one app
shade in **1m36s**, compared with the prior **7m20s** build. The reduced actual
staged distribution passed the two-boot mechanical gameplay smoke in **39.2s**.
These timings are local observations, not controlled performance benchmarks.

A prepare-package collector now preserves dependency legal resources under
`META-INF/elthoria/third-party/` inside the app JAR and
`share/elthoria/third-party/` in the distribution, indexed by Maven coordinate and
classifier in `THIRD-PARTY-NOTICES.txt`. It records SHA-256 values, uses bounded
reads, rejects unsafe/ambiguous input, and stages outside packaged classes.
Its ten synthetic tests passed. The current inventory lists **185 dependencies**
and **135 preserved resources**; **116 dependencies have no matching embedded
legal resource** and remain explicitly marked for human review. Preservation is
not licensing clearance, and dependencies can require additional notices.

The corrected opt-in actual-artifact test passed: all 135 indexed legal resources
match their dependency originals, packaged-class staging, distribution copies and
actual app-JAR entries by SHA-256. The app-JAR notice index also matches staging.
This verifies byte preservation, not completeness of each dependency's legal duties.

The now-complete strict scan reports 49 SQL resources. The strengthened optional
artifact test traces 20 explicit app SQL paths from source through packaged-class
staging to the actual JAR, with identical SHA-256 values; the other 29 match their
dependency originals. Two H2 resource tests cover the corrected session-attribute
schema and chat-folder foreign key, including row survival after parent deletion.
The subsequent offline package passed **56 focused Java tests** in **1m50s**, and
the rebuilt actual-artifact test passed. This is source/build-origin and bounded
SQL execution evidence, not ownership or content approval. The strict SQL block
and unreviewed provenance remain; no wildcard clearance has been added.

The first opt-in numerical smoke reached nonempty, finite semantic outputs with
`pslUsed=true` and positive ground-rule count, but stopped before restart because
no KGE forecasts appeared in `WEEK_RESULT`. `ForesightService` filters predictions
after `LinkPredictor` applies the requested candidate cap; the original cap of one
could discard the sole candidate as an existing edge, self, or non-agent. It also
catches training failures without exposing execution status in that artifact, so
empty forecasts alone cannot distinguish candidate filtering from training failure.

With only the six-agent/one-epoch smoke fixture's candidate cap increased to the
supported 32, **proc-018 passed in 42.4 seconds**: nonempty finite HL-MRF outputs,
positive ground-rule count, observable finite KGE forecast evidence in persisted
`WEEK_RESULT`, and mechanical state across two isolated JVM boots (campaign, custom
table, initiative, world week, and board pawn identity/name/position). Empty evidence
still fails the test; production filtering was not changed. This single bounded
run does not establish repeatability across seeds or qualify all solver paths,
native tensor execution, backfeed, or multi-week cadence.

Reproduce the optional local packaging check after packaging:

```bash
ELTHORIA_RUN_PACKAGED_DEPENDENCY_TEST=1 python3 tools/release/test_packaged_dependencies.py
```

### Installer and external knowledge acceptance — 2026-09-07

The actual staged installer passed in **43.3 seconds (proc-019)** using a disposable
HOME and install/data/runtime roots. The check ran the installed doctor and MCP
server, verified gameplay across two boots, and verified that an invalid update
preserved the previous installation and a sentinel file. This does not qualify
all upgrade/rollback paths or install anything into the user's normal home.

The external Kompile acceptance passed in **25.6 seconds (proc-023)** using a
separate temporary HOME and generated Elthoria workspace. An explicit original
Markdown fixture produced a local graph; project memory and an asserted fact
survived an MCP restart, with actual assertion, verification and explanation
responses checked. No model, provider, embeddings or learned reasoning was used.
This qualifies external knowledge persistence, not the world's numerical solver
or a live GM turn. A test-process stdout cleanup correction removed the prior
run's ResourceWarnings; the repeat passed with ResourceWarnings enabled.

Reproduce these opt-in acceptance checks from the repository root:

```bash
ELTHORIA_RUN_INSTALLED_DISTRIBUTION_TEST=1 python3 -m unittest tools.release.test_installed_distribution
ELTHORIA_RUN_EXTERNAL_HARNESS_TEST=1 python3 -m unittest tools.release.test_external_harness -v
```

Two boundaries remain explicit:

- The installed Kompile CLI rejected the documented `MARKDOWN_EXTRACTION` and
  `LEXICAL_INDEX` step aliases. A source-side translation exists, but the installed
  route still needs qualification. The passing strict `LOADING`/`CHUNKING`
  keyword-only fixture isolates persistence; it does not clear alias compatibility
  or prove the normal full crawl works.
- A live external GM/provider turn has not been run. Normal-home chat startup can
  load global instructions, skills and MCP configuration even with memory/RAG
  injection disabled. A disposable workspace alone is not full isolation. Qualify
  isolated configuration with managed authentication before this acceptance run;
  do not copy credentials or accidentally load private campaign context.

### Next bounded phases

1. **Finish runtime and legal qualification.** Packaged notice byte verification
   and bounded numerical inference acceptance passed. Review the 49 SQL resources
   and missing legal-resource entries; broader numerical coverage remains separate.
   Do not raise scan limits or approve wildcard categories to imply clearance.
2. **Finish user acceptance.** Isolated installer and external memory/graph
   persistence checks passed as scoped above. Finish installed crawl-step
   compatibility and an isolated live external GM turn. Repeat mechanical smoke
   after any dependency change; the external Kompile knowledge client does not
   replace the world's in-process numerical graph reasoning.
3. **Review and extract the source boundary.** Resolve exact candidate paths and
   third-party provenance before creating a clean source tree. Keep private content,
   generated state and private development history out; retain generic import APIs,
   not bundled proprietary tables. The UI has its own release schedule. No public
   extraction or publication has been performed by this phase.

## Remaining manual review list

Before any public extraction or publication, the parent release review must still:

- replace `reviewed: false` only after inspecting source ownership, third-party
  licenses, dependency notices, and generated-code provenance;
- inspect the final application and server JARs, including nested JAR resource
  closure, service descriptors, static/source-map absence, and unexpected assets;
- review Mythic data/classes and any other third-party content independently rather
  than relying on names or the root license;
- verify private/generated corpus, logs, DB dumps, backups, exports, and test data
  are absent from the candidate and from any clean extraction staging area;
- verify optional Angular packaging is separate and not required by the headless
  artifact;
- repeat parent-owned serial Maven module tests and packaging/launcher checks for
  the final candidate; the focused results above cover only the tested build;
- complete installed crawl-step compatibility and isolated live external GM
  acceptance. Installer and external memory/graph persistence passed only the
  bounded scenarios recorded above;
- record a human decision for every unresolved category. Filename checks are not
  secret scanning, copyright analysis, or provenance certification.
