# Connecting Foundry VTT & Other VTTs (ACP v1 & MCP)

Elthoria ships built-in Tactical Battle Boards and Hex World Maps inside `elthoria web`, **and** lets you connect external Virtual Tabletops — including **Foundry VTT**, **Owlbear Rodeo**, **Roll20**, or custom browser VTTs — over **Agent Client Protocol (ACP) v1** and **MCP**.

---

## How VTT integration works

```text
┌─────────────────────────────────────────────────────────────────────────┐
│  Foundry VTT / Owlbear Rodeo / Custom Browser VTT (GM Client)           │
│  • Sends `/elthoria ...` prompts + active scene snapshot                │
│  • Receives streaming narration (GM-whispered by default)               │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ ws://127.0.0.1:9188/acp?token=<secret>
                                │ (ACP v1 JSON-RPC 2.0 over localhost WS)
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  Elthoria ACP WebSocket Bridge (`elthoria acp --ws`)                    │
│  • Pure-JDK loopback-only RFC 6455 bridge (127.0.0.1, token + Origin)   │
│  • Pipes NDJSON bidirectionally to `kompile acp` + Elthoria MCP server  │
│  • Enforces GM vs. PLAYER visibility (`elthoria.vtt-scene-sync.v1`)     │
└─────────────────────────────────────────────────────────────────────────┘
```

- **ACP v1 over WebSocket (`elthoria acp --ws`)** lets *any* browser-based VTT embed Elthoria's GM directly inside the VTT's chat/sidebar with live streaming and GM permission prompts.
- **ACP v1 over stdio (`elthoria acp`)** connects desktop ACP clients (Zed, JetBrains, Neovim, or external orchestrators) directly to Elthoria's GM workspace.
- **Optional Foundry MCP servers** (like `foundry-vtt-mcp` or `foundry-rest-api-mcp`) can also be added to `.mcp.json` alongside `elthoria` when you want the AI GM to push direct Foundry actor/token/scene edits.

---

## Option 1: Connecting Foundry VTT with the included ACP module

Elthoria includes a ready-to-use Foundry VTT v12/v13+ module at `integrations/foundry-vtt/elthoria-acp-bridge/`.

### 1. Start the local Elthoria ACP WebSocket bridge

```bash
elthoria acp --ws --port 9188
```

Elthoria binds strictly to `127.0.0.1:9188`, generates a one-time random auth token, and prints:

```text
Elthoria ACP v1 WebSocket bridge listening on ws://127.0.0.1:9188/acp
Auth token: <generated-token>
Connect URL: ws://127.0.0.1:9188/acp?token=<generated-token>
```

> [!TIP]
> **Running Foundry on a LAN hostname instead of `localhost`?** Add `--allow-origin https://your-foundry-host:30000` (and optionally `--token <your-secret>` if you want a stable token across restarts).

### 2. Install & enable the Foundry module

1. Copy (or symlink) `integrations/foundry-vtt/elthoria-acp-bridge` into your Foundry `Data/modules/` directory.
2. Open your Foundry world as the **GM**, go to **Game Settings → Manage Modules**, and enable **Elthoria GM — ACP v1 Bridge**.
3. Open **Configure Settings → Elthoria GM — ACP v1 Bridge** (GM-only):
   - Set **Elthoria ACP WebSocket URL** to `ws://127.0.0.1:9188/acp`.
   - Paste the **Elthoria ACP Auth Token**.
   - Set your **Elthoria Campaign ID** (e.g. `1`).

### 3. Talk to Elthoria right inside Foundry Chat

In Foundry's chat box (as GM):

```text
/elthoria Check Rowan's Perception against hidden enemies on the pier and describe what he notices
```

- Responses arrive as a **private GM whisper** by default, with a one-click **Reveal to Players** button whenever you're ready to share narration with the table.
- Hidden Foundry tokens are flagged privately (`hidden: true`) on GM snapshots and automatically stripped on any `PLAYER`-audience snapshot (`playerSafe: true`).

---

## Option 2: Mounting a Foundry MCP server alongside Elthoria

If you also want Elthoria's GM agent to read or mutate Foundry actors, journals, and tokens directly through MCP, add a community Foundry MCP server (such as `adambdooley/foundry-vtt-mcp`, `Gabin-CC/foundry-vtt-mcp-server`, or `ThreeHats/foundryvtt-rest-api` + `foundry-rest-api-mcp`) alongside `elthoria` in your Kompile MCP configuration.

---

## Option 3: Connecting Owlbear Rodeo, Roll20, or a custom VTT (Developers)

Any browser VTT plugin or extension can connect to Elthoria in two steps:

1. **Connect over ACP v1 WebSocket:** Open `ws://127.0.0.1:9188/acp?token=<secret>` and send standard ACP v1 JSON-RPC 2.0 frames (`initialize` → `session/new` → `session/prompt`, listening for streaming `session/update` notifications). You can reuse the zero-dependency ESM client in `integrations/foundry-vtt/elthoria-acp-bridge/scripts/acp-client.mjs`.
2. **Use Elthoria's provider-neutral VTT contracts (`elthoria-integrations`):**
   - `VttCapabilities` (`foundry-vtt`, `owlbear-rodeo`, `roll20`, `elthoria-web`)
   - `VttSceneSyncSnapshot` (`elthoria.vtt-scene-sync.v1`) with fail-closed `toPlayerSafe()` filtering (never leaks hidden tokens or `gmNotes` to `PLAYER` views)
   - `VttSyncEvent` (`elthoria.vtt-event.v1`) for `SCENE_ACTIVATED`, `TOKEN_MOVED`, `INITIATIVE_UPDATED`, `CHAT_MESSAGE`, `ROLL_RESULT`, and `HP_UPDATED`
   - `VttBridgePort` SPI for Java/JVM adapters

---

## Next steps

- **[Running Sessions, Maps & Prep](/gm/running-sessions)** — combat, stealth, and built-in maps
- **[CLI & Launcher Reference](/reference/cli-and-launcher)** — `elthoria acp` and `elthoria acp --ws` flags
- **[Kompile ACP v1 Documentation ↗](https://getkompile.github.io/kompile/concepts/acp)** — full upstream ACP v1 protocol surface
