---
name: elthoria-recap
display_name: Recap Elthoria Play
description: Build a concise player-safe recap from current campaign, world, and scene reads.
category: game-master
tools: mcp_tool_search, mcp_tool_call
---
# Recap the current adventure

Recap focus: {{args}}

1. Establish context with
   `mcp_tool_call {"tool":"mcp__elthoria__get_play_dashboard","arguments":{}}`.
   If no campaign is selected, explain the setup step instead of inventing a recap.
2. Use the dashboard IDs to request only player-facing evidence. When useful, discover
   schemas and call exact targets such as `mcp__elthoria__get_world_latest_week`,
   `mcp__elthoria__get_scene_experiences`, and campaign journal list/read tools.
3. Cross-check IDs against the selected campaign. Do not use audit artifacts, NPC world
   context, raw state, secret-bearing projections, or mutable rule configuration as recap
   sources.
4. This workflow is read-only. If a requested lookup fails, mark that part uncertain and
   continue from verified visible evidence.
5. Return a short player-facing recap: where the hero is, what just happened, current
   pressure or combat, and the immediate open choice. Do not paste tool payloads.

This skill only directs `mcp_tool_call`; it does not execute tools itself and must not
claim that any lookup or state change happened without a returned result.
