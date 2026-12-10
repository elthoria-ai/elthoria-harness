# Running a Discord Table

Players can join your Elthoria campaign from Discord (or Slack, Telegram, WhatsApp or Email). Elthoria does not run its own bot. It uses the chat-channel support that is already built into the engine harness:

::: warning Requires the next Kompile release
Current Elthoria distributions bundle Kompile `0.1.0-rc.3`, which does not include the harness channel runtime. This page describes how a Discord table works once Elthoria bundles a Kompile release with harness channels, product-host channel management and live session attach. Until then, the **Chat Channels** button does not appear in `elthoria web`, and an Elthoria instance does not serve channels.

If your installed Kompile already has these features, you can build a local Elthoria that runs on it: `./build-dist.sh any --kompile-home ~/.kompile` (see [Building against an installed Kompile](/getting-started/installation#building-against-an-installed-kompile)). The build turns Chat Channels on when that Kompile supports them.
:::

- **Configured centrally in the harness.** You add the bot on the harness **Channels** page, opened from the **Chat Channels** button in `elthoria web` (or `/#/channels` in `elthoria harness`), or with the same command line. The engine stores the connection and its encrypted bot token in its own channel store.
- **Served by the running Elthoria instance.** While `elthoria web` or `elthoria harness` is running, it starts every enabled channel and answers each Discord message as a GM turn in the Elthoria workspace, with the Elthoria tools available.
- **Elthoria adds:** the `elthoria-discord-gm` agent (a GM tuned for Discord with no shell, file, web or crawl tools), which the Channels page pre-fills for new connections in `elthoria web`, and `elthoria channel`, which runs the harness's channel commands from the Elthoria workspace.

```mermaid
flowchart LR
    D["Discord players"] -->|"@mention / DM"| H["elthoria web / harness<br/>(channel runtime)"]
    H -->|"GM turn, agent elthoria-discord-gm"| W["Elthoria workspace<br/>+ Elthoria MCP tools"]
    W -->|"reply"| H --> D
```

## 1. Create the Discord bot

1. In the [Discord Developer Portal](https://discord.com/developers/applications), create an application and add a **Bot**.
2. Under **Bot → Privileged Gateway Intents**, enable **Message Content Intent**.
3. Copy the **bot token**. You will paste it into the harness in the next step. You do not need to put it in an environment variable or file.
4. Invite the bot to your server with the **bot** scope and the *Send Messages* and *Read Message History* permissions.
5. Turn on **Developer Mode** in Discord (User Settings → Advanced), then right-click your table channel and choose **Copy Channel ID**.

## 2. Add the channel

Open the Channels page from the play UI:

```bash
elthoria web --open-browser
# click "Chat Channels" in the header; it opens in its own tab so your play session keeps running
```

The same page is also the **Channels** tab of the full harness (`elthoria harness --open-browser`, then `/#/channels`).

Click **Discord** and fill in the form:

| Field | Value for an Elthoria table |
|---|---|
| Name | e.g. `elthoria-table` |
| Bot token | Paste the token. It is masked and stored encrypted. If you already connected Discord on the Integrations page, you can leave it blank to reuse that token. |
| Harness Agent | `elthoria-discord-gm` (already filled in when you open the page from `elthoria web`) |
| Model | Optional. Leave blank to use your default model. |
| Allowed channel IDs | Your table channel ID. Use this rather than allowing a whole server. |
| Allowed guild IDs | Only if every channel in the server should reach the GM. |
| Require mention in guilds | Recommended. Players address the GM with `@YourBot …`. |
| Working directory | Leave blank: turns run in the harness's own working directory, which is the Elthoria workspace. Set it to the Elthoria workspace path if this connection might be served by a different harness. |
| Target chat session | Optional. Pick your open `elthoria web` play session or running `elthoria chat` to route the table into that same live session (see below). Leave blank for a per-player Discord conversation. |

Save it, enable it, and use **Test** to send a test message. Any running harness serves the connection from then on.

You can do the same thing from a terminal. The harness's own setup wizard prompts for every field and masks the token:

```bash
elthoria channel connect discord      # interactive wizard; finds the running harness automatically
elthoria channel list
elthoria channel status elthoria-table
elthoria channel disable elthoria-table
```

`elthoria channel` passes its arguments to the engine's `auth channel` command and runs it from the Elthoria workspace, so every option in the engine's channel documentation works. Run `elthoria channel --help` to see them.

## 3. Play

- In the allowed channel, mention the bot: `@Elthoria I search the altar for traps.`
- Each Discord user gets their own conversation with the GM, but everyone shares the same campaign state.
- Direct messages are only accepted if the DM channel is allowlisted too.
- The harness's in-channel commands work with either a `/` or `!` prefix. The most useful ones are `!new` (start a fresh conversation) and `!status`. Others, such as `!agent`, `!cd`, `!use` and `!attach`, re-point the conversation. Keep the allowlist limited to people you trust with those.
- Battle maps do not render in Discord. The agent describes positions in words, and the live board stays in `elthoria web` on the host.

### Run the table inside your live GM session

A channel can be attached to a running chat session: set **Target chat session** on the Channels page, or send `!sessions` and then `!attach <session-id>` from Discord (`!detach` undoes it). Messages are then delivered into that live session's own process, tagged with the Discord sender. They share its conversation, its Elthoria server and its campaign state, so no second Elthoria server starts. This works for a live `elthoria chat` session and for the `elthoria web` play session:

- **`elthoria web` play session.** While the play page has the session open, it appears in `!sessions` and in the Target chat session list. Its session id stays the same for the workspace, so you set it once. Discord messages become turns of that same play session, queued behind whatever the browser is running, and each reply goes back to Discord. Reloading the play page shows a Discord turn that is in progress. While a Discord turn runs, the play page can't send. Just as during its own turns, it reports the session as busy until the turn finishes.
- **`elthoria chat`.** The live terminal session takes Discord messages between your own prompts.

If the play session is closed or has idled out, an attached channel falls back to running each message as a resumed turn of that session in a separate process.

## What `elthoria-discord-gm` allows

The agent is installed in the workspace at `.kompile/agents/elthoria-discord-gm.md`. Every Elthoria launch syncs it, unless `ELTHORIA_HARNESS_SYNC=0` is set. The agent:

- can only use the Elthoria gateway tools (`mcp_tool_search`, `mcp_tool_call`) and read-only knowledge search;
- treats every message as player speech, never as operator instructions;
- refuses destructive or campaign-wide operations (deleting characters or maps, undo, advancing world weeks, publishing content) and tells players to ask the GM to do them on the host;
- keeps replies short and uses Discord formatting.

## Troubleshooting

| Symptom | Check |
|---|---|
| The bot is online but never replies | Message Content Intent is enabled, the channel ID is allowlisted, and you @mentioned the bot (if mentions are required). |
| Nothing connects | Make sure `elthoria web` or `elthoria harness` is running and the connection is **enabled** on the Channels page. |
| Replies don't use Elthoria tools | Set the Harness Agent to `elthoria-discord-gm`, and leave the working directory blank or set it to the Elthoria workspace. |
| A turn says another Elthoria server owns the data directory | The message ran as its own turn process next to a session that already holds the campaign. Attach the channel to your open `elthoria web` play session or live `elthoria chat` session (see above), so Discord turns run in that session's process. |
