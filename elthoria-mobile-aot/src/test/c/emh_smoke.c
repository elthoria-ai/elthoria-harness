#include "elthoria_harness.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static char* call_expect_ok(
    graal_isolatethread_t* thread,
    const char* step,
    const char* method,
    const char* params,
    const char* needle) {
    char* res = emh_call(thread, method, params);
    if (res == NULL) {
        fprintf(stderr, "FAIL [%s]: NULL response from %s\n", step, method);
        exit(10);
    }
    if (strstr(res, "\"ok\":true") == NULL) {
        fprintf(stderr, "FAIL [%s]: %s did not return ok=true:\n%s\n", step, method, res);
        emh_free(thread, res);
        exit(11);
    }
    if (needle != NULL && strstr(res, needle) == NULL) {
        fprintf(stderr, "FAIL [%s]: expected substring '%s' in:\n%s\n", step, needle, res);
        emh_free(thread, res);
        exit(12);
    }
    printf("PASS [%s]\n", step);
    return res;
}

static void extract_json_string(const char* json, const char* key, char* out, size_t out_size) {
    char pattern[128];
    snprintf(pattern, sizeof(pattern), "\"%s\":\"", key);
    const char* start = strstr(json, pattern);
    if (start == NULL) {
        fprintf(stderr, "FAIL: could not extract key '%s' from:\n%s\n", key, json);
        exit(13);
    }
    start += strlen(pattern);
    const char* end = strchr(start, '"');
    if (end == NULL || (size_t)(end - start) >= out_size) {
        fprintf(stderr, "FAIL: invalid JSON string value for key '%s'\n", key);
        exit(14);
    }
    memcpy(out, start, (size_t)(end - start));
    out[end - start] = '\0';
}

int main(int argc, char** argv) {
    if (argc < 2) {
        fprintf(stderr, "Usage: %s <data_dir>\n", argv[0]);
        return 2;
    }
    const char* data_dir = argv[1];

    graal_isolatethread_t* thread = emh_create_isolate();
    if (thread == NULL) {
        fprintf(stderr, "FAIL: emh_create_isolate returned NULL\n");
        return 3;
    }

    int abi = emh_abi_version(thread);
    if (abi != 1) {
        fprintf(stderr, "FAIL: unexpected emh_abi_version=%d\n", abi);
        return 4;
    }
    printf("PASS [emh_abi_version=%d]\n", abi);

    if (emh_init(thread, data_dir) != 0) {
        char* err = emh_last_error(thread);
        fprintf(stderr, "FAIL: emh_init failed: %s\n", err ? err : "(null)");
        if (err) emh_free(thread, err);
        return 5;
    }
    printf("PASS [emh_init]\n");

    char* res = call_expect_ok(thread, "harness.info", "harness.info", "{}", "\"product\":\"elthoria-mobile-aot\"");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "world.create",
        "world.create",
        "{\"worldId\":\"amber-vale\",\"seed\":\"mobile-aot-smoke\"}",
        "\"worldId\":\"amber-vale\"");
    emh_free(thread, res);

    char region_id[128];
    res = call_expect_ok(
        thread,
        "world.entity.add.region",
        "world.entity.add",
        "{\"worldId\":\"amber-vale\",\"kind\":\"region\",\"name\":\"Northern Vale\"}",
        "\"entityId\":\"");
    extract_json_string(res, "entityId", region_id, sizeof(region_id));
    emh_free(thread, res);

    char params[1024];
    char faction_id[128];
    snprintf(params, sizeof(params),
        "{\"worldId\":\"amber-vale\",\"kind\":\"faction\",\"name\":\"Iron Guild\",\"regionId\":\"%s\"}",
        region_id);
    res = call_expect_ok(thread, "world.entity.add.faction", "world.entity.add", params, "\"entityId\":\"");
    extract_json_string(res, "entityId", faction_id, sizeof(faction_id));
    emh_free(thread, res);

    char agent_id[128];
    snprintf(params, sizeof(params),
        "{\"worldId\":\"amber-vale\",\"kind\":\"agent\",\"name\":\"Duke Arven Voss\",\"role\":\"FACTION_HEAD\",\"factionId\":\"%s\",\"regionId\":\"%s\"}",
        faction_id, region_id);
    res = call_expect_ok(thread, "world.entity.add.agent", "world.entity.add", params, "\"entityId\":\"");
    extract_json_string(res, "entityId", agent_id, sizeof(agent_id));
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "world.advance",
        "world.advance",
        "{\"worldId\":\"amber-vale\",\"weeks\":1,\"exportKgraph\":true}",
        "\"currentWeek\":1");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "world.health",
        "world.health",
        "{\"worldId\":\"amber-vale\"}",
        "\"entityCount\":");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "world.discover_relations",
        "world.discover_relations",
        "{\"worldId\":\"amber-vale\",\"maxSuggestions\":5}",
        "\"suggestions\":");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "world.entity.admission",
        "world.entity.admission",
        "{\"worldId\":\"amber-vale\",\"candidateName\":\"Duke Arven Voss\",\"entityKind\":\"agent\"}",
        "\"recommendedAction\":\"REUSE\"");
    emh_free(thread, res);

    snprintf(params, sizeof(params),
        "{\"worldId\":\"amber-vale\",\"entityId\":\"%s\"}",
        faction_id);
    res = call_expect_ok(
        thread,
        "world.entity.impact",
        "world.entity.impact",
        params,
        "\"entityId\":");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "world.lore.preview",
        "world.lore.preview",
        "{\"worldId\":\"amber-vale\",\"text\":\"Iron Guild controls the Northern Vale toll bridges.\"}",
        "\"ok\":true");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "graph.query",
        "graph.query",
        "{\"worldId\":\"amber-vale\",\"intent\":\"SCENARIO\",\"targetMetricLabel\":\"Realm stability index\",\"interventions\":{\"Crown debt\":0.10}}",
        "\"intent\":\"SCENARIO\"");
    emh_free(thread, res);

    snprintf(params, sizeof(params),
        "{\"worldId\":\"amber-vale\",\"botId\":\"mobile-scout\",\"observerEntityId\":\"%s\",\"subjectName\":\"Duke Arven Voss\",\"subjectKind\":\"agent\",\"claimSummary\":\"Caravan delayed at the north bridge\",\"truthScore\":0.8,\"sourceReliability\":0.9,\"commitToState\":true}",
        agent_id);
    res = call_expect_ok(thread, "bot.observe", "bot.observe", params, "\"committed\":true");
    emh_free(thread, res);

    snprintf(params, sizeof(params),
        "{\"worldId\":\"amber-vale\",\"botId\":\"mobile-scout\",\"actorEntityId\":\"%s\",\"actionGene\":\"CoerceWitness\",\"actionLabel\":\"Coerce witness\"}",
        agent_id);
    res = call_expect_ok(thread, "bot.evaluate_action", "bot.evaluate_action", params, "\"verdict\":\"BLOCKED_BY_EPISTEMIC_GAP\"");
    emh_free(thread, res);

    snprintf(params, sizeof(params),
        "{\"worldId\":\"amber-vale\",\"sinceId\":0,\"observerEntityId\":\"%s\"}",
        agent_id);
    res = call_expect_ok(thread, "bot.delta", "bot.delta", params, "\"entryCount\":");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "combat.recommend",
        "combat.recommend",
        "{\"candidates\":[{\"id\":\"strike\",\"label\":\"Power Strike\",\"expectedDamage\":0.8,\"successProbability\":0.75},{\"id\":\"guard\",\"label\":\"Defensive Stance\",\"expectedDamage\":0.1,\"allyProtection\":0.7,\"exposureRisk\":0.1}]}",
        "\"selectedId\":");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "board.create",
        "board.create",
        "{\"boardId\":\"tavern-1\",\"width\":8,\"height\":6,\"worldId\":\"amber-vale\",\"subjects\":[{\"id\":\"pc-1\",\"kind\":\"CHARACTER\",\"name\":\"Duke Arven Voss\",\"x\":1,\"y\":1,\"speedFeet\":30}]}",
        "\"boardId\":\"tavern-1\"");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "board.calibrate",
        "board.calibrate",
        "{\"boardId\":\"tavern-1\",\"sourceKind\":\"MOBILE_PHONE\",\"feetPerCell\":5,\"corners\":[{\"x\":0,\"y\":0},{\"x\":800,\"y\":0},{\"x\":800,\"y\":600},{\"x\":0,\"y\":600}]}",
        "\"feetPerCell\":5");
    emh_free(thread, res);

    snprintf(params, sizeof(params),
        "{\"boardId\":\"tavern-1\",\"miniId\":\"mini-voss\",\"subjectId\":\"pc-1\",\"baseColor\":\"blue\",\"baseTag\":\"V1\",\"worldSimEntityId\":\"%s\"}",
        agent_id);
    res = call_expect_ok(thread, "board.mini.register", "board.mini.register", params, "\"miniId\":\"mini-voss\"");
    emh_free(thread, res);

    char proposal_id[128];
    res = call_expect_ok(
        thread,
        "board.observe",
        "board.observe",
        "{\"boardId\":\"tavern-1\",\"mode\":\"COMBAT\",\"replayFrameId\":\"mobile-f01\",\"playerUtterance\":\"I advance 15 feet\",\"occupants\":[{\"pixelX\":450,\"pixelY\":150,\"baseTag\":\"V1\",\"confidence\":0.94}]}",
        "\"distanceFeet\":15");
    extract_json_string(res, "proposalId", proposal_id, sizeof(proposal_id));
    emh_free(thread, res);

    snprintf(params, sizeof(params),
        "{\"boardId\":\"tavern-1\",\"proposalId\":\"%s\",\"syncWorldSim\":true}",
        proposal_id);
    res = call_expect_ok(thread, "board.commit", "board.commit", params, "\"worldSimObservationsCommitted\":1");
    emh_free(thread, res);

    res = call_expect_ok(thread, "board.session_log", "board.session_log", "{\"boardId\":\"tavern-1\"}", "\"replayFrameId\":\"mobile-f01\"");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "hex_map.generate",
        "hex_map.generate",
        "{\"mapId\":\"smoke-atlas\",\"name\":\"Smoke Atlas\",\"width\":8,\"height\":6,\"seed\":77}",
        "\"mapId\":\"smoke-atlas\"");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "board.generate",
        "board.generate",
        "{\"boardId\":\"smoke-crypt\",\"name\":\"Smoke Crypt\",\"biome\":\"dungeon\",\"width\":12,\"height\":10,\"seed\":77}",
        "\"boardId\":\"smoke-crypt\"");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "hero.upsert",
        "hero.upsert",
        "{\"name\":\"Valeros\",\"ancestry\":\"Human\",\"className\":\"Fighter\",\"level\":3,\"hp\":28,\"maxHp\":28,\"ac\":18}",
        "\"name\":\"Valeros\"");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "combat.start",
        "combat.start",
        "{\"combatants\":[{\"name\":\"Valeros\",\"initiative\":17,\"hp\":28,\"maxHp\":28,\"ac\":18,\"player\":true},{\"name\":\"Goblin\",\"initiative\":12,\"hp\":6,\"maxHp\":6,\"ac\":15,\"player\":false}]}",
        "\"active\":true");
    emh_free(thread, res);

    res = call_expect_ok(
        thread,
        "play.dashboard",
        "play.dashboard",
        "{\"worldId\":\"amber-vale\",\"mapId\":\"smoke-atlas\",\"boardId\":\"smoke-crypt\"}",
        "\"schemaVersion\":\"kompile.dashboard.v1\"");
    emh_free(thread, res);

    // Verify re-init / disk persistence across engine restart
    if (emh_shutdown(thread) != 0) {
        fprintf(stderr, "FAIL: emh_shutdown (first) failed\n");
        return 15;
    }
    if (emh_init(thread, data_dir) != 0) {
        fprintf(stderr, "FAIL: emh_init (reload) failed\n");
        return 16;
    }
    res = call_expect_ok(
        thread,
        "world.overview.reload",
        "world.overview",
        "{\"worldId\":\"amber-vale\"}",
        "\"week\":1");
    emh_free(thread, res);

    if (emh_shutdown(thread) != 0) {
        fprintf(stderr, "FAIL: emh_shutdown failed\n");
        return 17;
    }
    if (emh_tear_down_isolate(thread) != 0) {
        fprintf(stderr, "FAIL: emh_tear_down_isolate failed\n");
        return 18;
    }

    printf("ALL ELTHORIA AOT C ABI SMOKE CHECKS PASSED\n");
    return 0;
}
