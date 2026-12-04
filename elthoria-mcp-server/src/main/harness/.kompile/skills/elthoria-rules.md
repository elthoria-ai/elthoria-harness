---
name: elthoria-rules
display_name: Resolve Elthoria Rules
description: Ground a player-facing ruling in existing read and roll tools without creating rule defaults.
category: game-master
tools: mcp_tool_search, mcp_tool_call, knowledge_search, rag_search, graph_search, knowledge_graph, graph_reasoning_query
---
# Resolve a player-facing rules question

Rules question: {{args}}

1. Establish campaign and hero context with
   `mcp_tool_call {"tool":"mcp__elthoria__get_play_dashboard","arguments":{}}`.
2. Search for the narrowest existing read-only rules or character tool with
   `mcp_tool_search`; invoke the exact returned `mcp__elthoria__...` target through
   `mcp_tool_call`. Useful known targets include `mcp__elthoria__get_character_summary`,
   `mcp__elthoria__get_attack_bonus_breakdown`, and the `list_*`/`get_*` mechanics tools.
3. For imported mechanics, discover `elthoria_content_records` (list/get/revisions)
   through the gateway before falling back to generic document search. Read the exact
   accepted/published revision, ruleset/edition and field/page evidence. Drafts, model
   opinions and retrieval are not authoritative playable mechanics; unsupported mappings
   stay library-only. Native retrieval does not prove player-safe visibility: a topic
   filter is not an ACL. Never reveal GM-only records, excerpts, candidates or secret
   modifiers. If visibility cannot be established, withhold hidden details and ask for
   an authorized player-safe ruling/source. Preserve physical-page/source-revision
   citations. If intake or correction is needed, use `/elthoria-content`, not a guessed
   crawl or domain mutation.
4. Never create or initialize rule configuration just to answer a question. Do not call a
   mutable rule read path, and do not infer defaults from a failed lookup. Use setup/idle
   language when no configured rule answer exists.
5. If resolution requires chance, call the appropriate exact roll target and wait for its
   successful result. If a ruling causes a mutation, verify it with a read tool and then
   refresh `mcp__elthoria__get_play_dashboard`.
6. Explain the ruling in player language, showing only the relevant total and consequence;
   omit raw state, hidden modifiers, NPC stat blocks, and internal rule machinery.

This skill is prompt orchestration only. It cannot directly execute a roll or mutation,
and it must not claim one completed until `mcp_tool_call` reports success.
