# Elthoria GM — Foundry VTT ACP v1 Bridge Module

Connect Foundry VTT (v12/v13+) directly to a local Elthoria Harness over **Agent Client Protocol (ACP) v1** using `elthoria acp --ws`.

## Setup (2 minutes)

1. Start the local Elthoria ACP WebSocket bridge on your machine:
   ```bash
   elthoria acp --ws --port 9188
   ```
   *(If Foundry runs on a LAN hostname rather than `localhost`/`127.0.0.1`, pass `--allow-origin https://your-foundry-host:30000`.)*
2. Copy or symlink this `elthoria-acp-bridge` folder into your Foundry VTT `Data/modules/` directory and enable **Elthoria GM — ACP v1 Bridge** in your world's Module Management.
3. As the **GM**, open **Configure Settings → Elthoria GM — ACP v1 Bridge**:
   - Paste the **WebSocket URL** (`ws://127.0.0.1:9188/acp`) and **Auth Token** printed by `elthoria acp --ws`.
   - Set your **Elthoria Campaign ID**.
4. In Foundry's chat box (as GM), type:
   ```text
   /elthoria Summarize the active scene and check Rowan's Perception against hidden enemies
   ```

## Privacy & Spoiler Safety

- Module settings and `/elthoria` commands are **GM-only** (`restricted: true` + `game.user.isGM`).
- Responses are whispered privately to the GM by default, with a one-click **Reveal to Players** button when you want to share narration publicly.
- Player-safe scene projections (`extractSceneSnapshot('PLAYER')`) automatically strip hidden tokens and GM notes per `elthoria.vtt-scene-sync.v1`.
