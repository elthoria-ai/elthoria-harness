#ifndef SDX_LLM_C_H
#define SDX_LLM_C_H

#include <stdint.h>

#if defined(_WIN32) || defined(__CYGWIN__)
#if defined(__GNUC__)
#define SDX_LLM_API __attribute__((dllexport))
#else
#define SDX_LLM_API __declspec(dllexport)
#endif
#else
#if defined(__GNUC__) && __GNUC__ >= 4
#define SDX_LLM_API __attribute__((visibility("default")))
#else
#define SDX_LLM_API
#endif
#endif

#ifdef __cplusplus
extern "C" {
#endif

enum {
  SDX_LLM_ABI_VERSION = 2
};

typedef struct sdx_llm_runtime sdx_llm_runtime_t;
typedef struct sdx_llm_model sdx_llm_model_t;

typedef enum {
  SDX_LLM_STATUS_OK = 0,
  SDX_LLM_STATUS_INVALID_ARGUMENT = 1,
  SDX_LLM_STATUS_MODEL_LOAD_FAILED = 3,
  SDX_LLM_STATUS_EXECUTION_FAILED = 4,
  SDX_LLM_STATUS_IO_ERROR = 6
} sdx_llm_status_t;

SDX_LLM_API sdx_llm_runtime_t* sdxLlmCreateRuntime(void);
SDX_LLM_API int sdxLlmDestroyRuntime(sdx_llm_runtime_t* runtime);
SDX_LLM_API int sdxLlmAbiVersion(sdx_llm_runtime_t* runtime);

SDX_LLM_API sdx_llm_status_t sdxLlmPrepareGguf(
    sdx_llm_runtime_t* runtime,
    const char* source_gguf,
    const char* tokenizer_path,
    const char* target_profile,
    const char* cache_directory,
    const char* options_json,
    char** out_json);

SDX_LLM_API sdx_llm_status_t sdxLlmResolveModelBundle(
    sdx_llm_runtime_t* runtime,
    const char* source_sdz,
    const char* target_profile,
    const char* cache_directory,
    char** out_json);

SDX_LLM_API sdx_llm_model_t* sdxLlmLoadModel(
    sdx_llm_runtime_t* runtime,
    const char* model_path,
    const char* tokenizer_path,
    const char* options_json);

SDX_LLM_API sdx_llm_model_t* sdxLlmLoadCompiledModel(
    sdx_llm_runtime_t* runtime,
    const char* bundle_path,
    const char* tokenizer_path,
    const char* target_profile,
    const char* options_json);

SDX_LLM_API sdx_llm_status_t sdxLlmUnloadModel(sdx_llm_runtime_t* runtime, sdx_llm_model_t* model);

SDX_LLM_API sdx_llm_status_t sdxLlmGenerate(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    const char* prompt,
    const char* options_json,
    char** out_text);

typedef void (*sdx_llm_chunk_callback_t)(const char* utf8_chunk);
typedef int32_t (*sdx_llm_cancel_callback_t)(void);

SDX_LLM_API sdx_llm_status_t sdxLlmGenerateStreaming(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    const char* prompt,
    const char* options_json,
    sdx_llm_chunk_callback_t on_chunk,
    sdx_llm_cancel_callback_t should_cancel,
    char** out_text);

SDX_LLM_API sdx_llm_status_t sdxLlmGenerateChat(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    const char* request_json,
    const char* options_json,
    char** out_json);

SDX_LLM_API sdx_llm_status_t sdxLlmParseChatResult(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    const char* request_json,
    const char* raw_text,
    char** out_json);

SDX_LLM_API sdx_llm_status_t sdxLlmRenderChatPrompt(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    const char* messages_or_context_json,
    int32_t add_generation_prompt,
    char** out_prompt);

SDX_LLM_API sdx_llm_status_t sdxLlmLastResultJson(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    char** out_json);

SDX_LLM_API sdx_llm_status_t sdxLlmInfoJson(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    char** out_json);

SDX_LLM_API sdx_llm_status_t sdxLlmTokenize(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    const char* text,
    int32_t add_special_tokens,
    int32_t** out_ids,
    int32_t* out_count);

SDX_LLM_API sdx_llm_status_t sdxLlmDetokenize(
    sdx_llm_runtime_t* runtime,
    sdx_llm_model_t* model,
    const int32_t* ids,
    int32_t count,
    int32_t skip_special_tokens,
    char** out_text);

SDX_LLM_API sdx_llm_status_t sdxVlmExtract(
    sdx_llm_runtime_t* runtime,
    const char* model_path,
    const char* tokenizer_path,
    const char* input_path,
    const char* options_json,
    char** out_text);

SDX_LLM_API sdx_llm_status_t sdxAudioTranscribe(
    sdx_llm_runtime_t* runtime,
    const char* model_path,
    const char* audio_path,
    const char* options_json,
    char** out_text);

SDX_LLM_API void sdxLlmFree(sdx_llm_runtime_t* runtime, void* pointer);
SDX_LLM_API int sdxLlmGetLastError(sdx_llm_runtime_t* runtime, char* buffer, int32_t capacity);

#ifdef __cplusplus
}
#endif

#endif /* SDX_LLM_C_H */
