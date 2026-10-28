#!/usr/bin/env bash
# Protocol-aware smoke test for the packaged Elthoria stdio server.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ELTHORIA_BINARY="${1:-$HERE/target/elthoria/bin/elthoria}"

if [ ! -x "$ELTHORIA_BINARY" ]; then
    echo "error: Elthoria binary not found: $ELTHORIA_BINARY" >&2
    echo "Build it with: mvn -pl elthoria-mcp-server -am package -Delthoria.dist -DskipTests" >&2
    exit 1
fi
if ! command -v python3 >/dev/null 2>&1; then
    echo "error: python3 is required for the protocol-aware smoke client" >&2
    exit 1
fi

exec python3 - "$ELTHORIA_BINARY" <<'PY'
import json
import math
import os
import select
import subprocess
import sys
import tempfile
import time
from pathlib import Path

binary = str(Path(sys.argv[1]).resolve())
reasoning_enabled = os.environ.get("ELTHORIA_SMOKE_REASONING") == "1"
required_tools = {
    "create_game",
    "generate_grid",
    "update_grid_cell",
    "add_entity_to_grid",
    "move_entity_on_grid",
    "list_grid_entities",
    "save_grid",
    "load_grid",
    "roll_dice",
    "fate_check",
    "get_world_sim_overview",
    "get_world_sim_artifacts",
    "create_world_sim",
    "advance_world_week",
    "get_play_dashboard",
    "start_combat",
    "add_combatant",
    "get_combat_status",
    "list_combatants",
    "next_turn",
    "end_combat",
    "create_table",
    "add_table_entry",
    "get_table",
    "roll_custom_table",
    "delete_table",
    "list_games",
    "elthoria_knowledge_workspace",
    "elthoria_start_session",
    "elthoria_chat",
    "elthoria_history",
    "elthoria_list_providers",
    "elthoria_set_context",
    "elthoria_list_sessions",
    "elthoria_session_bindings",
    "elthoria_unbind_session",
}
if reasoning_enabled:
    required_tools.update({
        "add_world_entity",
        "get_world_network",
        "get_world_settings",
        "get_world_sim_artifact",
        "update_world_settings",
    })

with tempfile.TemporaryDirectory(prefix="elthoria-stdio-smoke-") as temp:
    temp_path = Path(temp)
    stderr_path = temp_path / "server.stderr.log"
    stderr_file = stderr_path.open("w+b")
    env = os.environ.copy()
    for key in list(env):
        if (key.startswith(("ELTHORIA_", "SPRING_"))
                or key in {"KOMPILE_INSTALL_DIR", "KOMPILE_MCP_TRUSTED_WORKSPACE",
                           "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS", "JAVA_OPTS"}):
            env.pop(key, None)
    env["ELTHORIA_HOME"] = str(temp_path / "home")
    env["HOME"] = env["ELTHORIA_HOME"]
    env["ELTHORIA_JAVA_OPTS"] = f"-Xms128m -Xmx1g -Duser.home={env['HOME']}"
    env["ELTHORIA_KOMPILE_HARNESS_CHILD"] = "true"
    process = None
    receive_buffer = bytearray()
    next_id = 100

    def send(payload):
        process.stdin.write((json.dumps(payload, separators=(",", ":")) + "\n").encode("utf-8"))
        process.stdin.flush()

    def start_server():
        global process
        receive_buffer.clear()
        print("Starting disposable headless server", flush=True)
        process = subprocess.Popen(
            [binary, "server", "--transport", "stdio", "--port", "0"],
            stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=stderr_file,
            bufsize=0, env=env,
        )
        send({
            "jsonrpc": "2.0", "id": 1, "method": "initialize",
            "params": {
                "protocolVersion": "2024-11-05", "capabilities": {},
                "clientInfo": {"name": "elthoria-smoke", "version": "1"},
            },
        })
        initialized = response(1)
        send({"jsonrpc": "2.0", "method": "notifications/initialized", "params": {}})
        return initialized

    def stop_server():
        if process is None:
            return
        if process.stdin and not process.stdin.closed:
            process.stdin.close()
        try:
            process.wait(timeout=10)
        except subprocess.TimeoutExpired:
            process.terminate()
            try:
                process.wait(timeout=10)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=10)

    def response(request_id, timeout_seconds=300):
        deadline = time.monotonic() + timeout_seconds
        while time.monotonic() < deadline:
            # Parse buffered notifications before polling the OS fd again. A
            # TextIOWrapper can hide a response already read with a notification.
            if b"\n" not in receive_buffer:
                ready, _, _ = select.select([process.stdout], [], [],
                                             max(0, min(1.0, deadline - time.monotonic())))
                if not ready:
                    if process.poll() is not None:
                        raise RuntimeError(f"server exited early with code {process.returncode}")
                    continue
                chunk = os.read(process.stdout.fileno(), 65536)
                if not chunk:
                    raise RuntimeError("server closed stdout before responding")
                receive_buffer.extend(chunk)
                if len(receive_buffer) > 16 * 1024 * 1024:
                    raise RuntimeError("MCP response exceeded smoke client's 16 MiB limit")
                continue
            line, _, remainder = receive_buffer.partition(b"\n")
            receive_buffer[:] = remainder
            if not line.strip():
                continue
            try:
                message = json.loads(line)
            except json.JSONDecodeError as error:
                raise RuntimeError(f"non-JSON data polluted MCP stdout: {line.rstrip()!r}") from error
            if message.get("id") == request_id:
                if "error" in message:
                    raise RuntimeError(f"MCP request {request_id} failed: {message['error']}")
                return message.get("result", {})
        raise TimeoutError(f"timed out waiting for MCP response id={request_id}")

    def call_tool(name, arguments, timeout_seconds=60):
        global next_id
        request_id = next_id
        next_id += 1
        print(f"Calling {name}", flush=True)
        send({
            "jsonrpc": "2.0",
            "id": request_id,
            "method": "tools/call",
            "params": {"name": name, "arguments": arguments},
        })
        result = response(request_id, timeout_seconds)
        if result.get("isError") is True:
            raise AssertionError(f"{name} failed: {result}")
        return result

    def payload(result):
        content = result.get("content", [])
        text = next((item.get("text") for item in content
                     if item.get("type") == "text" and item.get("text")), "{}")
        try:
            return json.loads(text)
        except json.JSONDecodeError as error:
            raise AssertionError(f"MCP tool returned non-JSON text: {text!r}") from error

    try:
        initialized = start_server()

        tool_names = set()
        cursor = None
        seen_cursors = set()
        for page in range(100):
            send({"jsonrpc": "2.0", "id": 2, "method": "tools/list",
                  "params": {"cursor": cursor} if cursor else {}})
            tools_result = response(2, 60)
            tool_names.update(tool.get("name") for tool in tools_result.get("tools", []))
            cursor = tools_result.get("nextCursor")
            if not cursor:
                break
            if cursor in seen_cursors:
                raise AssertionError("tools/list repeated a pagination cursor")
            seen_cursors.add(cursor)
        else:
            raise AssertionError("tools/list exceeded 100 pages")
        missing = sorted(required_tools - tool_names)
        if missing:
            sample = sorted(name for name in tool_names if name)[:25]
            raise AssertionError(
                f"required Elthoria tools missing: {missing}; "
                f"catalog size={len(tool_names)} sample={sample}; raw={tools_result}"
            )

        send({
            "jsonrpc": "2.0",
            "id": 3,
            "method": "prompts/get",
            "params": {"name": "elthoria_gm_manual", "arguments": {}},
        })
        manual = response(3, 60)
        manual_text = json.dumps(manual)
        if "optional" not in manual_text.lower() or "elthoria_chat" not in manual_text:
            raise AssertionError("external-GM manual was not returned")

        call_tool("roll_dice", {"dice_expression": "2d6+3"})

        send({
            "jsonrpc": "2.0",
            "id": 5,
            "method": "tools/call",
            "params": {"name": "elthoria_knowledge_workspace", "arguments": {}},
        })
        workspace_result = response(5, 60)
        if workspace_result.get("isError") is True:
            raise AssertionError(f"elthoria_knowledge_workspace failed: {workspace_result}")
        content = workspace_result.get("content", [])
        workspace = json.loads(content[0].get("text", "{}")) if content else {}
        expected_root = str(temp_path / "home" / "kompile-harness")
        if workspace.get("workspace") != expected_root:
            raise AssertionError(f"unexpected knowledge workspace: {workspace}")
        if workspace.get("sources_directory") != str(Path(expected_root) / "data/input_documents/elthoria"):
            raise AssertionError(f"unexpected knowledge sources: {workspace}")
        if workspace.get("knowledge_base") != "kompile-harness-knowledge":
            raise AssertionError(f"unexpected knowledge base: {workspace}")

        send({
            "jsonrpc": "2.0",
            "id": 6,
            "method": "tools/call",
            "params": {"name": "get_play_dashboard", "arguments": {}},
        })
        dashboard_result = response(6, 60)
        if dashboard_result.get("isError") is True:
            raise AssertionError(f"get_play_dashboard failed: {dashboard_result}")
        dashboard_content = dashboard_result.get("content", [])
        dashboard = json.loads(dashboard_content[0].get("text", "{}")) \
            if dashboard_content else {}
        if dashboard.get("schemaVersion") != "kompile.dashboard.v1":
            raise AssertionError(f"unexpected dashboard schema: {dashboard}")
        if not isinstance(dashboard.get("lines"), list) or len(dashboard["lines"]) > 8:
            raise AssertionError(f"invalid dashboard lines: {dashboard}")

        # A headless player must be able to start from an empty home. Never
        # accept missing-campaign errors as evidence that gameplay works.
        games = payload(call_tool("list_games", {})).get("games")
        if games != []:
            raise AssertionError(f"disposable home unexpectedly contains games: {games}")
        game = payload(call_tool("create_game", {
            "name": "Headless smoke", "game_system": "Custom",
        }))
        campaign_id = game.get("id")
        if not isinstance(campaign_id, int):
            raise AssertionError(f"create_game did not return an integer id: {game}")

        # Own neutral fixture, with no seeded or commercial table dependency.
        table_name = f"stdio-smoke-{os.getpid()}"
        table = payload(call_tool("create_table", {
            "name": table_name,
            "description": "disposable protocol smoke table",
        }))
        table_id = table.get("table_id")
        if not isinstance(table_id, int):
            raise AssertionError(f"create_table did not return an integer table_id: {table}")
        call_tool("add_table_entry", {
            "table_id": table_id, "value": "headless-entry", "weight": 1,
        })
        table_read = payload(call_tool("get_table", {"table_id": table_id}))
        values = {entry.get("value") for entry in table_read.get("entries", [])}
        if "headless-entry" not in values:
            raise AssertionError(f"custom table entry did not persist: {table_read}")
        rolled = payload(call_tool("roll_custom_table", {
            "table_id": table_id, "count": 1,
        }))
        if rolled.get("count") != 1 or rolled.get("result") != "headless-entry":
            raise AssertionError(f"custom table did not roll persisted entry: {rolled}")
        # Generate, move a pawn, and explicitly save a board for restart.
        grid = payload(call_tool("generate_grid", {
            "width": 10, "height": 10, "terrain_type": "PLAINS",
        }))
        grid_id = grid.get("grid_id")
        if grid_id is None:
            raise AssertionError(f"generate_grid did not return grid_id: {grid}")
        entities = payload(call_tool("list_grid_entities", {"grid_id": grid_id})).get("entities", [])
        occupied = {(e["position"]["x"], e["position"]["y"]) for e in entities}
        positions = next(((x, y) for y in range(1, 9) for x in range(1, 8)
                          if (x, y) not in occupied and (x + 1, y) not in occupied), None)
        if positions is None:
            raise AssertionError("generated board has no adjacent free cells")
        x, y = positions
        for cell_x in (x, x + 1):
            call_tool("update_grid_cell", {
                "grid_id": grid_id, "x": cell_x, "y": y, "cell_type": ".",
            })
        pawn = payload(call_tool("add_entity_to_grid", {
            "grid_id": grid_id, "x": x, "y": y, "entity_name": "Smoke pawn",
            "entity_type": "player", "hp": 10, "ac": 12,
        }))
        pawn_id = pawn.get("entity_id")
        if pawn_id is None:
            raise AssertionError(f"add_entity_to_grid did not return entity_id: {pawn}")
        call_tool("move_entity_on_grid", {
            "grid_id": grid_id, "from_x": x, "from_y": y, "to_x": x + 1, "to_y": y,
        })

        def check_pawn(board_id):
            board = payload(call_tool("list_grid_entities", {"grid_id": board_id}))
            found = next((e for e in board.get("entities", []) if e.get("id") == pawn_id), None)
            if not found or found.get("name") != "Smoke pawn" or found.get("position") != {"x": x + 1, "y": y}:
                raise AssertionError(f"pawn position was not preserved: {board}")

        check_pawn(grid_id)
        saved = payload(call_tool("save_grid", {"grid_id": grid_id, "name": "Smoke board"}))
        saved_grid_id = saved.get("saved_grid_id")
        if not isinstance(saved_grid_id, int):
            raise AssertionError(f"save_grid did not return saved_grid_id: {saved}")

        # Two combatants exercise an actual turn change, not an empty tracker.
        started = payload(call_tool("start_combat", {
            "campaign_id": campaign_id, "roll_initiative": False,
        }))
        tracker_id = started.get("tracker_id")
        if not isinstance(tracker_id, int):
            raise AssertionError(f"start_combat did not return tracker_id: {started}")
        combat_args = {"campaign_id": campaign_id, "tracker_id": tracker_id}
        for name, bonus, player in (("Smoke A", 0, True), ("Smoke B", 1, False)):
            call_tool("add_combatant", {
                **combat_args, "name": name, "initiative_bonus": bonus,
                "is_player": player, "roll_initiative": False,
            })

        def check_combat():
            listed = payload(call_tool("list_combatants", combat_args))
            if listed.get("active") is not True or {c.get("name") for c in listed.get("combatants", [])} != {"Smoke A", "Smoke B"}:
                raise AssertionError(f"combatants were not preserved: {listed}")
            return listed

        before_turn = check_combat().get("current_turn")
        call_tool("next_turn", combat_args)
        after_turn = check_combat().get("current_turn")
        if before_turn is None or after_turn is None or before_turn == after_turn:
            raise AssertionError(f"next_turn did not advance: {before_turn} -> {after_turn}")

        # Default: blank world, one bounded week, no GM provider/private assets/GPU.
        # Opt-in reasoning uses the original generic seeder with no campaign map or lore.
        world_create_args = {
            "campaign_id": campaign_id, "name": "stdio-smoke-world",
            "blank_canvas": not reasoning_enabled, "max_agents": 4,
            "include_story_npcs": False, "generate_world_map": False,
        }
        if reasoning_enabled:
            world_create_args.update({"blank_canvas": False, "max_agents": 6,
                                      "world_theme": "BALANCED"})
        world = payload(call_tool("create_world_sim", world_create_args))
        simulation_id = world.get("simulationId")
        if not isinstance(simulation_id, int):
            raise AssertionError(f"create_world_sim did not return simulationId: {world}")
        world_args = {"campaign_id": campaign_id, "simulation_id": simulation_id}

        if reasoning_enabled:
            if world.get("blankCanvas") is not False:
                raise AssertionError(f"reasoning world was not seeded: {world}")
            seeded = payload(call_tool("get_world_sim_overview", world_args, 60))
            seeded_map = seeded.get("map") if isinstance(seeded.get("map"), dict) else {}
            if seeded.get("activeAgents", 0) < 2 or not seeded_map.get("regions"):
                raise AssertionError(f"seeded generic world was unexpectedly sparse: {seeded}")

            rumor = payload(call_tool("add_world_entity", {
                **world_args, "kind": "rumor",
                "summary": "A smoke-test rumor crosses the border",
                "truth_value": 0.5,
            }, 60))
            if not isinstance(rumor.get("entityId"), str) or not rumor["entityId"].strip():
                raise AssertionError(f"generic reasoning rumor was not created: {rumor}")

            def setting_values(workspace):
                return {
                    ".".join(setting.get("path", [])): setting.get("value")
                    for section in workspace.get("sections", [])
                    for setting in section.get("settings", [])
                }

            bounded_settings = {
                "graphReasoning.pslMaxGroundRules": 1000,
                "graphReasoning.maxSsbnPerWeek": 0,
                "graphReasoning.kgeCadenceWeeks": 1,
                # Predictions include non-agent/existing edges before gameplay filtering.
                # A single candidate can be discarded even when training succeeds.
                "graphReasoning.kgeTopK": 32,
                "graphReasoning.kgeDim": 4,
                "graphReasoning.kgeEpochs": 1,
                "graphReasoning.kgeBackfeedEnabled": True,
            }
            settings = payload(call_tool("get_world_settings", world_args, 60))
            available_settings = setting_values(settings)
            missing_settings = sorted(set(bounded_settings) - set(available_settings))
            if missing_settings:
                raise AssertionError(
                    f"reasoning setting paths are not exposed by the config tool: {missing_settings}")
            for path, value in bounded_settings.items():
                value_key = "boolean_value" if isinstance(value, bool) else "number_value"
                updated = payload(call_tool("update_world_settings", {
                    **world_args, "path": path, value_key: value,
                }, 60))
                if setting_values(updated).get(path) != value:
                    raise AssertionError(f"setting update was not applied for {path}: {updated}")

        before_world = payload(call_tool("get_world_sim_overview", world_args))
        before_week = before_world.get("week")
        call_tool("advance_world_week", {
            **world_args, "party_action": "WaitAndObserve", "intensity": 0,
        })
        after_world = payload(call_tool("get_world_sim_overview", world_args))
        after_week = after_world.get("week")
        if not isinstance(before_week, int) or after_week != before_week + 1:
            raise AssertionError(f"world did not advance one week: {before_world} -> {after_world}")
        artifacts = payload(call_tool("get_world_sim_artifacts", world_args))
        if not isinstance(artifacts.get("artifacts"), list):
            raise AssertionError(f"invalid world artifact response: {artifacts}")

        if reasoning_enabled:
            network = payload(call_tool("get_world_network", world_args, 120))
            graph = network.get("graph")
            if not isinstance(graph, dict):
                raise AssertionError(f"get_world_network did not return graph projection: {network}")
            if graph.get("available") is not True or graph.get("pslUsed") is not True:
                raise AssertionError(f"HL-MRF graph solver was not used: {graph}")
            if not isinstance(graph.get("nodes"), list) or not graph["nodes"]:
                raise AssertionError(f"HL-MRF graph had no seeded nodes: {graph}")
            ground_rules = graph.get("groundRuleCount")
            if (isinstance(ground_rules, bool) or not isinstance(ground_rules, int)
                    or ground_rules <= 0):
                raise AssertionError(f"HL-MRF produced no ground rules: {graph}")
            facts = graph.get("facts")
            information_updates = graph.get("informationUpdates")
            if not isinstance(facts, list) or not isinstance(information_updates, list):
                raise AssertionError(f"network semantic outputs were not lists: {graph}")
            if not facts and not information_updates:
                raise RuntimeError(
                    "BLOCKED: solver reported use but returned no observable semantic values; "
                    "numerical acceptance is inconclusive")

            def finite_unit(value, label):
                if (isinstance(value, bool) or not isinstance(value, (int, float))
                        or not math.isfinite(float(value)) or not 0.0 <= float(value) <= 1.0):
                    raise AssertionError(f"non-finite/out-of-range {label}: {value}")

            for index, fact in enumerate(facts):
                if not isinstance(fact, dict) or not str(fact.get("atomKey", "")).strip():
                    raise AssertionError(f"unsupported derived fact at index {index}: {fact}")
                finite_unit(fact.get("value"), f"fact[{index}].value")
                finite_unit(fact.get("confidence"), f"fact[{index}].confidence")
                if not isinstance(fact.get("supportingRuleIds"), list):
                    raise AssertionError(f"fact has no rule-support list: {fact}")
            for index, influence in enumerate(information_updates):
                if not isinstance(influence, dict):
                    raise AssertionError(f"unsupported information update at index {index}: {influence}")
                for field in ("affectedness", "knowledge", "edgeStrength", "policyWeight"):
                    finite_unit(influence.get(field), f"informationUpdates[{index}].{field}")

            week_artifacts = payload(call_tool("get_world_sim_artifacts", {
                **world_args, "kind": "WEEK_RESULT", "week": 0,
            }, 60)).get("artifacts")
            if not isinstance(week_artifacts, list) or not week_artifacts:
                raise RuntimeError(
                    "BLOCKED: KGE training status is not observable; WEEK_RESULT artifact is missing")
            week_artifact_id = next(
                (item.get("id") for item in week_artifacts
                 if isinstance(item, dict) and item.get("kind") == "WEEK_RESULT"), None)
            if not isinstance(week_artifact_id, int):
                raise RuntimeError(
                    "BLOCKED: KGE training status is not observable; WEEK_RESULT id is missing")
            week_artifact = payload(call_tool("get_world_sim_artifact", {
                **world_args, "artifact_id": week_artifact_id,
            }, 120))
            week_result = week_artifact.get("payload")
            emerging_ties = week_result.get("emergingTies") if isinstance(week_result, dict) else None
            if not isinstance(emerging_ties, list) or not emerging_ties:
                raise RuntimeError(
                    "BLOCKED: no KGE forecasts were persisted; this can mean valid candidate "
                    "filtering or a skipped/failed training pass. Explicit training status is "
                    "not exposed, so KGE acceptance is inconclusive")
            for index, tie in enumerate(emerging_ties):
                if not isinstance(tie, dict) or tie.get("kgeRelationType") not in {"relationship", "policy_target"}:
                    raise AssertionError(f"KGE result lacks relation provenance at index {index}: {tie}")
                if (not tie.get("fromId") or not tie.get("toId")
                        or tie.get("kgeOpinionKey") != f"{tie['fromId']}|{tie['kgeRelationType']}|{tie['toId']}"):
                    raise AssertionError(f"KGE opinion key does not match forecast at index {index}: {tie}")
                finite_unit(tie.get("plausibility"), f"emergingTies[{index}].plausibility")
                if tie.get("kgeBackfeed") is True:
                    finite_unit(tie.get("kgeBelief"), f"emergingTies[{index}].kgeBelief")
                    finite_unit(tie.get("kgeUncertainty"), f"emergingTies[{index}].kgeUncertainty")
                    finite_unit(tie.get("kgeExpectation"), f"emergingTies[{index}].kgeExpectation")

        call_tool("fate_check", {
            **world_args, "question": "Is the way clear?", "odds": "50/50", "log_as_canon": False,
        })

        # Restart the same isolated home; all reads must recover saved state.
        stop_server()
        start_server()
        games = payload(call_tool("list_games", {})).get("games", [])
        if not any(g.get("id") == campaign_id and g.get("name") == "Headless smoke" for g in games):
            raise AssertionError(f"campaign did not survive restart: {games}")
        table_read = payload(call_tool("get_table", {"table_id": table_id}))
        if "headless-entry" not in {e.get("value") for e in table_read.get("entries", [])}:
            raise AssertionError(f"custom table did not survive restart: {table_read}")
        rolled = payload(call_tool("roll_custom_table", {"table_id": table_id, "count": 1}))
        if rolled.get("result") != "headless-entry":
            raise AssertionError(f"custom table roll changed after restart: {rolled}")
        if check_combat().get("current_turn") != after_turn:
            raise AssertionError("initiative turn did not survive restart")
        restored_world = payload(call_tool("get_world_sim_overview", world_args))
        if restored_world.get("simulationId") != simulation_id or restored_world.get("week") != after_week:
            raise AssertionError(f"world did not survive restart: {restored_world}")
        loaded = payload(call_tool("load_grid", {"saved_grid_id": saved_grid_id}))
        if loaded.get("grid_id") is None:
            raise AssertionError(f"load_grid did not restore a board: {loaded}")
        check_pawn(loaded["grid_id"])
        call_tool("end_combat", combat_args)
        call_tool("delete_table", {"table_id": table_id})

        server_name = initialized.get("serverInfo", {}).get("name", "?")
        gm_count = sum(name.startswith("elthoria_") for name in tool_names if name)
        if reasoning_enabled:
            print(f"OK: {server_name}; {len(tool_names)} tools ({gm_count} elthoria_*); mechanical persistence plus finite HL-MRF graph outputs and observable KGE forecast passed")
            print("Opt-in acceptance checked observable finite values and persisted WEEK_RESULT evidence; it does not qualify the ND4J tensor path, backfeed, or multi-week KGE cadence.")
        else:
            print(f"OK: {server_name}; {len(tool_names)} tools ({gm_count} elthoria_*); fresh campaign, board movement/save, initiative, custom table, world week and restart persistence passed")
            print("GM prompt/tool catalog and local knowledge workspace checked; external model chat/reasoning round-trip is a separate acceptance gate.")
    except Exception:
        stderr_file.flush()
        stderr_file.seek(max(0, stderr_file.seek(0, os.SEEK_END) - 65536))
        diagnostics = stderr_file.read().decode("utf-8", errors="replace")
        if diagnostics:
            print("--- server stderr (tail) ---", file=sys.stderr)
            print("\n".join(diagnostics.splitlines()[-80:]), file=sys.stderr)
        raise
    finally:
        stop_server()
        stderr_file.close()
PY
