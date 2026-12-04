# Running Elthoria Harness via JBang (any-platform JVM distribution)

The portable `elthoria-harness-<version>-any.zip` distribution is **self-contained** and runs on
Linux, macOS, and Windows — bundling Kompile CLI + Web Chat (`runtime/kompile/`), Elthoria MCP server
+ runtime dependencies, GM role & skills, and zero-Angular Tactical/Hex/World web panels in one
download. No separate Kompile installation, native binaries, Angular toolchain, or pre-installed JDK required.

When no system or configured Java runtime is present, `libexec/elthoria-server` and
`bin/elthoria-server.cmd` automatically reuse any cached JBang JDK or bootstrap Java 17 into
`~/.elthoria/runtime/jbang` on first run (set `ELTHORIA_NO_AUTO_JAVA=1` to disable automatic download).
Elthoria never installs or writes into `~/.kompile`.

## Install JBang

```bash
curl -Ls https://sh.jbang.dev | bash -s - app setup
```

Or via SDKMAN: `sdk install jbang`

## Run directly from GitHub (no manual download required)

```bash
jbang elthoria@elthoria-ai/elthoria-harness --help
jbang elthoria@elthoria-ai/elthoria-harness version
jbang elthoria-web@elthoria-ai/elthoria-harness --web-port 9181 --open-browser
jbang elthoria-chat@elthoria-ai/elthoria-harness
jbang elthoria-server@elthoria-ai/elthoria-harness --transport stdio --port 0
```

On first run, the JBang launcher downloads and SHA-256-verifies `elthoria-harness-any.zip` from
GitHub Releases into `~/.elthoria/components/elthoria/jbang/`.

Pin a specific release version:

```bash
ELTHORIA_VERSION=0.1.0 jbang elthoria@elthoria-ai/elthoria-harness version
```

## Run from an unpacked `elthoria-harness-<version>-any.zip`

```bash
# Direct launcher:
./bin/elthoria --help
./bin/elthoria doctor
./bin/elthoria web --web-port 9181 --open-browser

# Or via the bundled JBang catalog (fully offline):
jbang --catalog ./jbang-catalog.json elthoria --help
jbang --catalog ./jbang-catalog.json elthoria-web --web-port 9181 --open-browser
jbang --catalog ./jbang-catalog.json elthoria-chat
jbang --catalog ./jbang-catalog.json elthoria-server --transport sse --port 8083
```

## Game application artifact (`elthoria-app.jar`)

The `any` harness distribution includes the launcher, `elthoria-mcp-server.jar` + runtime dependencies,
packaged GM role & skills, `product-chat-policy.json` (wired for Tactical Board, Hex Board, and
World Inspection), and compiled zero-Angular web panels (`.web/` and `.hex-board-host/`).

To run live campaigns, provide the compiled Spring Boot game runtime JAR via either:

- Installing `org.example:campaign-builder:<version>` in your local Maven repository (`~/.m2/repository`), or
- Setting `ELTHORIA_APP_JAR=/path/to/elthoria-app.jar`, or
- Building a composed distribution with `./build-dist.sh any --game-jar /path/to/elthoria-app.jar`.
