# Running a Discord Table

Players can join your Elthoria campaign from Discord (or Slack, Telegram, WhatsApp or Email). Elthoria does not run its own bot. It uses the chat-channel support that is already built into the engine harness:

- **Configured centrally in the harness.** You add the bot on the harness **Channels** page (`/#/channels`) or with the same command line. The engine stores the connection and its encrypted bot token in its own channel store.
- **Served by the running Elthoria harness.** When `elthoria harness` is running, it starts every enabled channel and answers each Discord message as a GM turn in the Elthoria workspace, with the Elthoria tools available.
- **Elthoria adds two things:** the `elthoria-discord-gm` agent (a GM tuned for Discord with no shell, file, web or crawl tools) and `elthoria channel`, which runs the harness's channel commands from the Elthoria workspace.

```mermaid
flowchart LR
    D["Discord players"] -->|"@mention / DM"| H["elthoria harness<br/>(channel runtime)"]
    H -->|"GM turn, agent elthoria-discord-gm"| W["Elthoria workspace<br/>+ Elthoria MCP tools"]
    W -->|"reply"| H --> D
```

## 1. Create the Discord bot

1. In the [Discord Developer Portal](https://discord.com/developers/applications), create an application and add a **Bot**.
2. Under **Bot → Privileged Gateway Intents**, enable **Message Content Intent**.
3. Copy the **bot token**. You will paste it into the harness in the next step. You do not need to put it in an environment variable or file.
4. Invite the bot to your server with the **bot** scope and the *Send Messages* and *Read Message History* permissions.
5. Turn on **Developer Mode** in Discord (User Settings → Advanced), then right-click your table channel and choose **Copy Channel ID**.

## 2. Add the channel in the harness

Start the full harness on the Elthoria workspace and open its Channels page:

```bash
elthoria harness --open-browser
# in the tab that opens, go to /#/channels (pin the port with --web-port if you like)
```

Click **Discord** and fill in the form:

| Field | Value for an Elthoria table |
|---|---|
| Name | e.g. `elthoria-table` |
| Bot token | Paste the token. It is masked and stored encrypted. If you already connected Discord on the Integrations page, you can leave it blank to reuse that token. |
| Harness Agent | `elthoria-discord-gm` |
| Model | Optional. Leave blank to use your default model. |
| Allowed channel IDs | Your table channel ID. Use this rather than allowing a whole server. |
| Allowed guild IDs | Only if every channel in the server should reach the GM. |
| Require mention in guilds | Recommended. Players address the GM with `@YourBot …`. |
| Working directory | Leave blank: turns run in the harness's own working directory, which is the Elthoria workspace. Set it to the Elthoria workspace path if this connection might be served by a different harness. |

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
| Nothing connects | Make sure `elthoria harness` is running and the connection is **enabled** on `/#/channels`. |
| Replies don't use Elthoria tools | Set the Harness Agent to `elthoria-discord-gm`, and leave the working directory blank or set it to the Elthoria workspace. |
| A turn says the campaign data is in use | Another Elthoria process (for example a separate `elthoria web` session) is holding the same campaign. Close it and try again. |
