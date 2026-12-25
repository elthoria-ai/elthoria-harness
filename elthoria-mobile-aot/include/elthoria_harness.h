#ifndef ELTHORIA_HARNESS_H
#define ELTHORIA_HARNESS_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct __graal_isolate_t graal_isolate_t;
typedef struct __graal_isolatethread_t graal_isolatethread_t;
typedef struct __graal_create_isolate_params_t graal_create_isolate_params_t;

int emh_abi_version(graal_isolatethread_t* thread);

/*
 * GraalVM CREATE_ISOLATE / ATTACH_THREAD builtins:
 * emh_create_isolate takes no arguments and returns graal_isolatethread_t* directly.
 */
graal_isolatethread_t* emh_create_isolate(void);
graal_isolatethread_t* emh_attach_thread(graal_isolate_t* isolate);
int emh_detach_thread(graal_isolatethread_t* thread);
int emh_tear_down_isolate(graal_isolatethread_t* thread);

/*
 * Initialize the embedded Elthoria mobile harness against a writable data directory.
 * Returns 0 on success, -1 on error (inspect emh_last_error).
 */
int emh_init(
    graal_isolatethread_t* thread,
    const char* data_dir);

int emh_shutdown(graal_isolatethread_t* thread);

/*
 * Invoke any Elthoria JSON-RPC method (world.create, world.advance, world.health,
 * world.discover_relations, world.entity.add, world.entity.admission, world.entity.impact,
 * graph.query, bot.observe, bot.evaluate_action, bot.delta, combat.recommend, oracle.fate_check).
 * Caller must release the returned UTF-8 JSON string via emh_free.
 */
char* emh_call(
    graal_isolatethread_t* thread,
    const char* method,
    const char* params_json);

char* emh_last_error(graal_isolatethread_t* thread);
void emh_free(graal_isolatethread_t* thread, char* ptr);

#ifdef __cplusplus
}
#endif

#endif /* ELTHORIA_HARNESS_H */
