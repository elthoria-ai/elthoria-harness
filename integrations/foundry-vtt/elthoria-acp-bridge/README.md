# Elthoria GM — Foundry VTT ACP v1 Bridge Module (`elthoria-acp-bridge`)

Connect **Foundry VTT (v12 / v13)** directly to your local Elthoria Harness over **Agent Client Protocol (ACP) v1** using `elthoria acp --ws`.

## Install in Foundry VTT (1-Click Manifest URL — Recommended)

1. Open **Foundry VTT Setup** → **Add-on Modules** → **Install Module**.
2. Paste this **Manifest URL** into the box at the bottom of the installer window and click **Install**:
   ```text
   https://elthoria-ai.github.io/elthoria-harness/foundry/module.json
   ```
3. Launch your Foundry world as **Gamemaster**, open **Game Settings → Manage Modules**, check **Elthoria GM — ACP v1 Bridge**, and click **Save Module Settings**.

*(Prefer offline/manual install? Download [`elthoria-acp-bridge.zip`](https://elthoria-ai.github.io/elthoria-harness/foundry/elthoria-acp-bridge.zip) and extract the `elthoria-acp-bridge/` folder into your Foundry `Data/modules/` directory.)*

## Connect to Your Local Elthoria Harness

1. Start the local Elthoria ACP WebSocket bridge:
   ```bash
   elthoria acp --ws --port 9188
   ```
   *(If Foundry runs on a LAN hostname rather than `localhost`/`127.0.0.1`, add `--allow-origin https://your-foundry-host:30000`.)*
2. In Foundry (as **GM**), open **Configure Settings → Elthoria GM — ACP v1 Bridge**:
   - Paste either the full **Connect URL** (`ws://127.0.0.1:9188/acp?token=...`) into **Elthoria ACP WebSocket URL**, **or** paste the URL and **Auth Token** separately.
   - Set your **Elthoria Campaign ID** (e.g. `1`).
3. Verify the connection in Foundry chat:
   ```text
   /elthoria-status
   ```

## GM Chat Commands

| Command | What it does |
| --- | --- |
| `/elthoria <prompt>` | Send an in-character or GM prompt (attaches active Foundry scene snapshot when enabled) |
| `/elthoria-turn <action>` | Run a full grounded action/combat turn |
| `/elthoria-play [notes]` | Orient or resume your active Elthoria campaign |
| `/elthoria-recap` | Generate a spoiler-free recap (whispered to GM first, with one-click **Reveal to Players**) |
| `/elthoria-ooc <question>` | Ask a rules, math, or GM prep question without advancing the scene |
| `/elthoria-rules <query>` | Look up rules or your player-safe bookshelf |
| `/elthoria-status` | Show bridge connection, ACP session ID, campaign ID, and active scene |
| `/elthoria-connect` / `/elthoria-reconnect` / `/elthoria-disconnect` | Manage the bridge connection |
| `/elthoria-cancel` | Cancel an in-flight streaming response |

You can also click the **Ask Elthoria GM** wizard-hat button in Foundry's **Token Controls** toolbar (GM-only).

## Privacy & Spoiler Safety

- All settings, toolbar buttons, and `/elthoria*` chat commands are **GM-only** (`restricted: true` + `game.user.isGM`).
- Responses stream live into a **private GM whisper card** with a **Cancel** button while running and a one-click **Reveal to Players** button when finished.
- Player-safe scene snapshots (`extractSceneSnapshot('PLAYER')`) automatically strip hidden tokens and GM notes per `elthoria.vtt-scene-sync.v1`.
