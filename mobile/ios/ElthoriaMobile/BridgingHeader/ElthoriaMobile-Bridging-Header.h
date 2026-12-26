#ifndef ElthoriaMobile_Bridging_Header_h
#define ElthoriaMobile_Bridging_Header_h

/*
 * Canonical C ABI v2 headers for Kompile's SDX local LLM/VLM/Audio runtime
 * and Elthoria's embedded stock-GraalVM 21 mobile AOT harness.
 */
#if __has_include("sdx_llm_c.h")
#include "sdx_llm_c.h"
#endif

#if __has_include("elthoria_harness.h")
#include "elthoria_harness.h"
#endif

#endif /* ElthoriaMobile_Bridging_Header_h */
