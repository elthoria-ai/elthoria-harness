# Running a Discord Table (Discord Bot)

`elthoria discord` turns your local Elthoria campaign into a **Discord bot**. Players
talk to the AI Game Master from a Discord channel; every turn runs on your machine,
against your campaign database, rulebooks, and living world, through the same
Elthoria MCP tools you use in `elthoria chat`.

No public server, port forwarding, or webhook is needed: the bot opens an outbound
connection to Discord's Gateway, the same way the Discord desktop app does.

> [!IMPORTANT]
> The Discord bot needs an engine (Kompile) runtime whose channel CLI supports
> isolated channel stores (`kompile auth channel connect --data-dir`).
> `elthoria discord` checks this and stops with an upgrade message if your
> runtime is older.

---

## How it works

```text
Discord channel ──► Discord Gateway (outbound WebSocket, Message Content intent)
                         │
                         ▼
  elthoria discord serve ── engine channel runtime
     • allowlist: only your --channel / --guild IDs
     • one conversation per Discord user per channel (!new resets it)
     • replies chunked to Discord's 2,000-character limit
                         │  one turn at a time
                         ▼
  Elthoria table guard ── refuses agent, workspace, and session switches
                         │
                         ▼
  elthoria-discord-gm agent ── Elthoria MCP server ── your campaign database
     (gateway + read-only knowledge tools only)
```

Three things keep the bot scoped to your table:

1. **Its own bot store.** The bot's settings and encrypted token live in
   `~/.elthoria/channels`, not in the engine's shared `~/.kompile` store. Engine web
   harnesses auto-start every bot in the shared store, which would answer each
   message twice; an Elthoria-owned store is only served by `elthoria discord serve`.
2. **A locked-down GM agent.** Discord turns run as `elthoria-discord-gm`, which can
   only discover and call Elthoria tools and search your local knowledge. It has no
   shell, file, web, crawling, subagent, or outbound-messaging tools, and it is told
   not to run destructive or campaign-wide operations from Discord.
3. **A table guard on every turn.** The engine's channel commands let chat users
   switch agents (`!agent`), workspaces (`!cd`, `!use`), or attach to other chat
   sessions (`!attach`). At an Elthoria table those turns are refused before they
   reach the engine, with a message telling the player how to reset.

---

## Step 1: Create the Discord bot

1. Open the **Discord Developer Portal** → **Applications** → **New Application**.
2. Under **Bot**, click **Reset Token** and copy the **bot token**. Treat it like a
   password.
3. Under **Bot → Privileged Gateway Intents**, turn on **Message Content Intent** so
   the bot can read what players type.
4. Under **OAuth2 → URL Generator**, pick scope **`bot`** and permissions **View
   Channels**, **Send Messages**, and **Read Message History**. Open the generated
   URL and add the bot to your server.
5. In Discord, enable **User Settings → Advanced → Developer Mode**, then
   right-click your game channel and choose **Copy Channel ID** (and right-click the
   server icon for **Copy Server ID** if you want to allow a whole server).

> [!TIP]
> Make a dedicated, private game channel (for example `#elthoria-table`) and limit
> it to your players with a Discord role. Anyone who can post in an allowed channel
> can talk to your GM.

---

## Step 2: Connect the bot to your campaign

```bash
export DISCORD_BOT_TOKEN="<your-bot-token>"

elthoria discord setup --channel 987654321098765432
```

`setup` saves a connection named `elthoria-discord` that is bound to your Elthoria
workspace and the `elthoria-discord-gm` agent. The token is read from the
environment, encrypted on disk, and never printed or passed on a command line.

| Option | Purpose |
| --- | --- |
| `--channel ID` | Allow one Discord channel (repeatable). Preferred. |
| `--guild ID` | Allow **every** channel in a Discord server (repeatable). |
| `--token-env VAR` | Read the token from another variable (default `DISCORD_BOT_TOKEN`). |
| `--token-file PATH` | Read the token from an owner-only file. |
| `--token-stdin` | Read the token from one line on standard input. |
| `--model ID` | Pin the model used for Discord turns (otherwise your configured default). |
| `--no-require-mention` | Answer every message in allowed server channels, not just `@mentions`. |
| `--name NAME` | Use a different connection name (run several bots for several tables). |
| `--replace` | Replace an existing connection with the same name (also how you change settings). |

You must allow at least one channel or server; Elthoria never answers every server a
bot is in. By default the bot only answers server messages that `@mention` it.

**Direct messages:** a DM is its own Discord channel. To let a player DM the bot,
copy that DM's channel ID and add it with another `--channel`.

To change allowed channels, the model, or the token later, run `setup` again with
`--replace` and the full set of options.

---

## Step 3: Start the table

```bash
elthoria discord serve
```

The bot stays online until you press **Ctrl-C**. In your game channel:

```text
@Elthoria GM I'm playing Kaelen. I push open the crypt door.
```

The GM checks campaign state, rolls when the outcome is uncertain, narrates, and asks
what you do next.

> [!WARNING]
> **One host per campaign.** The Elthoria server owns your campaign data exclusively
> while a turn runs, so the bot handles **one turn at a time** across all channels,
> and it cannot share a campaign with an open `elthoria chat` or `elthoria web`
> session. Close those while the bot is serving, or give the bot its own campaign by
> running it with a different `ELTHORIA_HOME`.

### Keep it running in the background (Linux, systemd user service)

```ini
# ~/.config/systemd/user/elthoria-discord.service
[Unit]
Description=Elthoria Discord table
After=network-online.target

[Service]
ExecStart=%h/.elthoria/bin/elthoria discord serve
Restart=on-failure

[Install]
WantedBy=default.target
```

```bash
systemctl --user daemon-reload
systemctl --user enable --now elthoria-discord
journalctl --user -u elthoria-discord -f
```

The token is already stored encrypted by `setup`, so the service does not need
`DISCORD_BOT_TOKEN`.

---

## Playing at a Discord table

- **Each player has their own GM conversation** in each channel, but everyone shares
  one campaign: party, scenes, maps, world simulation, and journal. Tell the GM which
  character you play in your first message.
- **Rolls are shown in chat.** The GM rolls through Elthoria's actor-aware dice
  tools and shows the result, for example `1d20+5 = 17`.
- **Battle maps do not render in Discord.** The GM describes positions in words. The
  live board is still available to the host in `elthoria web` when the bot is
  stopped.
- **Destructive changes stay with the host.** The Discord GM is instructed to decline
  deleting characters or maps, undo, advancing the world week, and content
  publishing; do those from `elthoria chat` on the host. This is GM behavior, not a
  hard permission: the tools are still reachable through the Elthoria gateway.

### Channel commands

Prefix commands with `!` in Discord (Discord reserves `/` for registered slash
commands). In server channels that require a mention, write `@Elthoria GM !status`.

| Command | At an Elthoria table |
| --- | --- |
| `!new` *(or `!reset`)* | Start a fresh GM conversation for you in this channel. Campaign state is kept. |
| `!status` | Show your conversation's agent, model, session, and workspace. |
| `!model <id>` / `!model default` | Override or clear the model for your conversation. |
| `!help` | List the engine's channel commands. |
| `!agent …`, `!cd …`, `!use …`, `!attach …` | Accepted, but your next turn is refused (except `!attach` to another table conversation, which stays on this campaign). Reset with `!agent default`, `!use local`, or `!detach`. |

> [!NOTE]
> `!status`, `!instances`, and `!sessions` come from the engine and can show host
> details such as the campaign folder path and other engine instances running on the
> host. Keep the bot in channels limited to people you trust with that.

---

## Managing the bot

```bash
elthoria discord status                  # list bot connections (never shows the token)
elthoria discord status elthoria-discord # one connection's settings
elthoria discord paths                   # bot store, connection, agent, and workspace
elthoria discord remove                  # delete the connection and its encrypted token
```

| Variable | Default | Purpose |
| --- | --- | --- |
| `ELTHORIA_DISCORD_DATA_DIR` | `$ELTHORIA_HOME/channels` | The bot store: connections, encryption key, channel session state, and the turn lock. Must not be `~/.kompile` or the workspace's `.kompile`. |
| `ELTHORIA_DISCORD_CONNECTION` | `elthoria-discord` | Default connection name for `setup`, `serve`, and `remove`. |

`elthoria discord serve --all` runs every connection in the bot store (for example
one bot per Discord server); all of them serve the same campaign workspace.

---

## Security model

- **Allowlist by channel or server, not by user.** Anyone who can post in an allowed
  channel can play. Use private channels and Discord roles to control who that is.
- **The bot acts as you on your machine.** Discord turns run with your user account
  and model credentials. The GM agent's tools are limited to Elthoria's gateway and
  read-only knowledge search, and the table guard pins every turn to this campaign
  workspace and agent, but Elthoria's own MCP tools can still change campaign state.
- **Prompt injection is possible.** Players can try to talk the GM into things. The
  GM is instructed to refuse destructive operations and never reveal GM-only notes,
  paths, or raw tool output, but treat the bot as a co-GM your players can
  influence, not a security boundary for campaign secrets.
- **Model costs.** Every Discord message is a model turn on your account, and
  `!model` lets players pick a model. Pin `--model` and keep the channel small.
- **Secrets.** The token is accepted only through an environment variable, an
  owner-only file, or stdin; it is stored encrypted (AES-256-GCM) with a key in the
  bot store's `config/oauth-encryption.key`, and is never shown by `status`.

---

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `cannot keep an isolated channel store` | Upgrade the engine runtime (rebuild or reinstall the self-contained distribution). |
| Bot is online but never answers | Check **Message Content Intent**, that the channel ID is allowed (`elthoria discord status elthoria-discord`), and that you `@mention` the bot (or set up with `--no-require-mention`). |
| `Elthoria Discord table: switching … is disabled` | Someone used `!agent`, `!cd`, `!use`, or `!attach`. Send the reset command from the message. |
| Turns fail while you are playing locally | The campaign is open in `elthoria chat` or `elthoria web`. Close it, or run the bot with its own `ELTHORIA_HOME`. |
| `already exists` during setup | Re-run `elthoria discord setup … --replace`. |
| Replies are slow when several people post | Turns run one at a time to protect the campaign database; each player's message waits its turn. |

---

## Related

- **[Running Sessions, Maps & Prep](/gm/running-sessions)** — the host-side session loop.
- **[Foundry VTT & External VTTs](/gm/vtt)** — the other way to bring Elthoria to a shared table.
- **[CLI & Launcher Reference](/reference/cli-and-launcher)** — every `elthoria` command.
- **[Upstream Kompile Channels ↗](https://getkompile.github.io/kompile/concepts/channels)** — the engine channel runtime, providers, and security model.
