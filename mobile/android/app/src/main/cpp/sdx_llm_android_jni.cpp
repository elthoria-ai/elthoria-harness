#include <jni.h>

#include "sdx_llm_c.h"

#include <cstdint>
#include <cstring>
#include <limits>
#include <vector>

namespace {

template <typename T>
T* from_handle(jlong value) {
    return reinterpret_cast<T*>(static_cast<uintptr_t>(static_cast<uint64_t>(value)));
}

jlong to_handle(const void* value) {
    return static_cast<jlong>(reinterpret_cast<uintptr_t>(value));
}

void throw_exception(JNIEnv* env, const char* class_name, const char* message) {
    jclass exception_class = env->FindClass(class_name);
    if (exception_class != nullptr) {
        env->ThrowNew(exception_class, message);
        env->DeleteLocalRef(exception_class);
    }
}

class Utf8Bytes {
 public:
    Utf8Bytes(JNIEnv* env, jbyteArray value) : env_(env), present_(value != nullptr) {
        if (!present_) return;
        const jsize length = env_->GetArrayLength(value);
        if (env_->ExceptionCheck()) return;
        bytes_.resize(static_cast<size_t>(length) + 1U);
        if (length > 0) {
            env_->GetByteArrayRegion(value, 0, length, reinterpret_cast<jbyte*>(bytes_.data()));
        }
        bytes_[static_cast<size_t>(length)] = '\0';
    }
    const char* get() const { return present_ && !bytes_.empty() ? bytes_.data() : nullptr; }
    bool valid() const { return !env_->ExceptionCheck(); }
 private:
    JNIEnv* env_;
    bool present_;
    std::vector<char> bytes_;
};

bool prepare_output(JNIEnv* env, jlongArray output) {
    if (output == nullptr || env->GetArrayLength(output) < 1) {
        if (!env->ExceptionCheck()) {
            throw_exception(env, "java/lang/IllegalArgumentException",
                            "SDX output handle array must contain one element");
        }
        return false;
    }
    const jlong zero = 0;
    env->SetLongArrayRegion(output, 0, 1, &zero);
    return !env->ExceptionCheck();
}

bool publish_output(JNIEnv* env, jlongArray output, const void* value) {
    const jlong handle = to_handle(value);
    env->SetLongArrayRegion(output, 0, 1, &handle);
    return !env->ExceptionCheck();
}

struct CallbackContext {
    JNIEnv* env;
    jobject chunk_callback;
    jmethodID chunk_method;
    jobject cancel_callback;
    jmethodID cancel_method;
};

thread_local CallbackContext* active_callbacks = nullptr;

class CallbackScope {
 public:
    explicit CallbackScope(CallbackContext* current) : previous_(active_callbacks) {
        active_callbacks = current;
    }
    ~CallbackScope() { active_callbacks = previous_; }
 private:
    CallbackContext* previous_;
};

void deliver_chunk(const char* utf8_chunk) {
    CallbackContext* ctx = active_callbacks;
    if (ctx == nullptr || ctx->chunk_callback == nullptr || utf8_chunk == nullptr || ctx->env->ExceptionCheck()) {
        return;
    }
    const size_t length = std::strlen(utf8_chunk);
    if (length > static_cast<size_t>(std::numeric_limits<jsize>::max())) return;
    jbyteArray bytes = ctx->env->NewByteArray(static_cast<jsize>(length));
    if (bytes == nullptr) return;
    if (length > 0) {
        ctx->env->SetByteArrayRegion(bytes, 0, static_cast<jsize>(length),
                                     reinterpret_cast<const jbyte*>(utf8_chunk));
    }
    if (!ctx->env->ExceptionCheck()) {
        ctx->env->CallVoidMethod(ctx->chunk_callback, ctx->chunk_method, bytes);
    }
    ctx->env->DeleteLocalRef(bytes);
}

int32_t cancellation_requested() {
    CallbackContext* ctx = active_callbacks;
    if (ctx == nullptr) return 0;
    if (ctx->env->ExceptionCheck()) return 1;
    if (ctx->cancel_callback == nullptr) return 0;
    const jint res = ctx->env->CallIntMethod(ctx->cancel_callback, ctx->cancel_method);
    return ctx->env->ExceptionCheck() ? 1 : static_cast<int32_t>(res);
}

}  // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeCreateRuntime(JNIEnv*, jclass) {
    return to_handle(sdxLlmCreateRuntime());
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeDestroyRuntime(JNIEnv*, jclass, jlong runtime) {
    return sdxLlmDestroyRuntime(from_handle<sdx_llm_runtime_t>(runtime));
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeAbiVersion(JNIEnv*, jclass, jlong runtime) {
    return sdxLlmAbiVersion(from_handle<sdx_llm_runtime_t>(runtime));
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativePrepareGguf(
        JNIEnv* env, jclass, jlong runtime, jbyteArray source_gguf, jbyteArray tokenizer_path,
        jbyteArray target_profile, jbyteArray cache_directory, jbyteArray options_json, jlongArray out_json) {
    if (!prepare_output(env, out_json)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    Utf8Bytes source(env, source_gguf), tokenizer(env, tokenizer_path), target(env, target_profile),
              cache(env, cache_directory), options(env, options_json);
    if (!source.valid() || !tokenizer.valid() || !target.valid() || !cache.valid() || !options.valid()) {
        return SDX_LLM_STATUS_INVALID_ARGUMENT;
    }
    char* output = nullptr;
    const sdx_llm_status_t status = sdxLlmPrepareGguf(
            from_handle<sdx_llm_runtime_t>(runtime), source.get(), tokenizer.get(),
            target.get(), cache.get(), options.get(), &output);
    if (!env->ExceptionCheck()) publish_output(env, out_json, output);
    return status;
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeResolveModelBundle(
        JNIEnv* env, jclass, jlong runtime, jbyteArray source_sdz,
        jbyteArray target_profile, jbyteArray cache_directory, jlongArray out_json) {
    if (!prepare_output(env, out_json)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    Utf8Bytes source(env, source_sdz), target(env, target_profile), cache(env, cache_directory);
    if (!source.valid() || !target.valid() || !cache.valid()) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    char* output = nullptr;
    const sdx_llm_status_t status = sdxLlmResolveModelBundle(
            from_handle<sdx_llm_runtime_t>(runtime), source.get(), target.get(), cache.get(), &output);
    if (!env->ExceptionCheck()) publish_output(env, out_json, output);
    return status;
}

extern "C" JNIEXPORT jlong JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeLoadCompiledModel(
        JNIEnv* env, jclass, jlong runtime, jbyteArray bundle_path,
        jbyteArray tokenizer_path, jbyteArray target_profile, jbyteArray options_json) {
    Utf8Bytes bundle(env, bundle_path), tokenizer(env, tokenizer_path),
              target(env, target_profile), options(env, options_json);
    if (!bundle.valid() || !tokenizer.valid() || !target.valid() || !options.valid()) return 0;
    return to_handle(sdxLlmLoadCompiledModel(
            from_handle<sdx_llm_runtime_t>(runtime), bundle.get(), tokenizer.get(),
            target.get(), options.get()));
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeUnloadModel(JNIEnv*, jclass, jlong runtime, jlong model) {
    return sdxLlmUnloadModel(from_handle<sdx_llm_runtime_t>(runtime), from_handle<sdx_llm_model_t>(model));
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeRenderChatPrompt(
        JNIEnv* env, jclass, jlong runtime, jlong model, jbyteArray messages_json,
        jint add_generation_prompt, jlongArray out_prompt) {
    if (!prepare_output(env, out_prompt)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    Utf8Bytes messages(env, messages_json);
    if (!messages.valid()) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    char* output = nullptr;
    const sdx_llm_status_t status = sdxLlmRenderChatPrompt(
            from_handle<sdx_llm_runtime_t>(runtime), from_handle<sdx_llm_model_t>(model),
            messages.get(), static_cast<int32_t>(add_generation_prompt), &output);
    if (!env->ExceptionCheck()) publish_output(env, out_prompt, output);
    return status;
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeTokenCount(
        JNIEnv* env, jclass, jlong runtime, jlong model, jbyteArray text,
        jint add_special_tokens, jintArray out_count) {
    if (out_count == nullptr || env->GetArrayLength(out_count) < 1) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    const jint zero = 0;
    env->SetIntArrayRegion(out_count, 0, 1, &zero);
    Utf8Bytes text_value(env, text);
    if (!text_value.valid()) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    auto* rt = from_handle<sdx_llm_runtime_t>(runtime);
    int32_t* ids = nullptr;
    int32_t count = 0;
    const sdx_llm_status_t status = sdxLlmTokenize(
            rt, from_handle<sdx_llm_model_t>(model), text_value.get(),
            static_cast<int32_t>(add_special_tokens), &ids, &count);
    if (ids != nullptr) sdxLlmFree(rt, ids);
    if (status == SDX_LLM_STATUS_OK && !env->ExceptionCheck()) {
        const jint result = static_cast<jint>(count);
        env->SetIntArrayRegion(out_count, 0, 1, &result);
    }
    return status;
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeParseChatResult(
        JNIEnv* env, jclass, jlong runtime, jlong model, jbyteArray request_json,
        jbyteArray raw_text, jlongArray out_json) {
    if (!prepare_output(env, out_json)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    Utf8Bytes request(env, request_json), raw(env, raw_text);
    if (!request.valid() || !raw.valid()) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    char* output = nullptr;
    const sdx_llm_status_t status = sdxLlmParseChatResult(
            from_handle<sdx_llm_runtime_t>(runtime), from_handle<sdx_llm_model_t>(model),
            request.get(), raw.get(), &output);
    if (!env->ExceptionCheck()) publish_output(env, out_json, output);
    return status;
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeLastResultJson(
        JNIEnv* env, jclass, jlong runtime, jlong model, jlongArray out_json) {
    if (!prepare_output(env, out_json)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    char* output = nullptr;
    const sdx_llm_status_t status = sdxLlmLastResultJson(
            from_handle<sdx_llm_runtime_t>(runtime), from_handle<sdx_llm_model_t>(model), &output);
    if (!env->ExceptionCheck()) publish_output(env, out_json, output);
    return status;
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeGenerateStreaming(
        JNIEnv* env, jclass, jlong runtime, jlong model, jbyteArray prompt,
        jbyteArray options_json, jobject on_chunk, jobject should_cancel, jlongArray out_text) {
    if (!prepare_output(env, out_text)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    Utf8Bytes prompt_value(env, prompt), options(env, options_json);
    if (!prompt_value.valid() || !options.valid()) return SDX_LLM_STATUS_INVALID_ARGUMENT;

    jmethodID chunk_method = nullptr;
    if (on_chunk != nullptr) {
        jclass chunk_class = env->GetObjectClass(on_chunk);
        if (chunk_class == nullptr) return SDX_LLM_STATUS_INVALID_ARGUMENT;
        chunk_method = env->GetMethodID(chunk_class, "onChunk", "([B)V");
        env->DeleteLocalRef(chunk_class);
        if (chunk_method == nullptr) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    }

    jmethodID cancel_method = nullptr;
    if (should_cancel != nullptr) {
        jclass cancel_class = env->GetObjectClass(should_cancel);
        if (cancel_class == nullptr) return SDX_LLM_STATUS_INVALID_ARGUMENT;
        cancel_method = env->GetMethodID(cancel_class, "shouldCancel", "()I");
        env->DeleteLocalRef(cancel_class);
        if (cancel_method == nullptr) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    }

    CallbackContext callbacks{env, on_chunk, chunk_method, should_cancel, cancel_method};
    CallbackScope scope(&callbacks);
    char* output = nullptr;
    const sdx_llm_status_t status = sdxLlmGenerateStreaming(
            from_handle<sdx_llm_runtime_t>(runtime), from_handle<sdx_llm_model_t>(model),
            prompt_value.get(), options.get(),
            on_chunk == nullptr ? nullptr : deliver_chunk,
            should_cancel == nullptr ? nullptr : cancellation_requested, &output);
    if (env->ExceptionCheck()) {
        if (output != nullptr) sdxLlmFree(from_handle<sdx_llm_runtime_t>(runtime), output);
        return status;
    }
    publish_output(env, out_text, output);
    return status;
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeVlmExtract(
        JNIEnv* env, jclass, jlong runtime, jbyteArray model_path, jbyteArray tokenizer_path,
        jbyteArray input_path, jbyteArray options_json, jlongArray out_text) {
    if (!prepare_output(env, out_text)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    Utf8Bytes model(env, model_path), tok(env, tokenizer_path), inp(env, input_path), opt(env, options_json);
    if (!model.valid() || !tok.valid() || !inp.valid() || !opt.valid()) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    char* output = nullptr;
    const sdx_llm_status_t status = sdxVlmExtract(
            from_handle<sdx_llm_runtime_t>(runtime), model.get(), tok.get(), inp.get(), opt.get(), &output);
    if (!env->ExceptionCheck()) publish_output(env, out_text, output);
    return status;
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeAudioTranscribe(
        JNIEnv* env, jclass, jlong runtime, jbyteArray model_path,
        jbyteArray audio_path, jbyteArray options_json, jlongArray out_text) {
    if (!prepare_output(env, out_text)) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    Utf8Bytes model(env, model_path), audio(env, audio_path), opt(env, options_json);
    if (!model.valid() || !audio.valid() || !opt.valid()) return SDX_LLM_STATUS_INVALID_ARGUMENT;
    char* output = nullptr;
    const sdx_llm_status_t status = sdxAudioTranscribe(
            from_handle<sdx_llm_runtime_t>(runtime), model.get(), audio.get(), opt.get(), &output);
    if (!env->ExceptionCheck()) publish_output(env, out_text, output);
    return status;
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeReadUtf8(JNIEnv* env, jclass, jlong pointer) {
    const char* value = from_handle<char>(pointer);
    if (value == nullptr) return nullptr;
    const size_t length = std::strlen(value);
    if (length > static_cast<size_t>(std::numeric_limits<jsize>::max())) return nullptr;
    jbyteArray result = env->NewByteArray(static_cast<jsize>(length));
    if (result != nullptr && length > 0) {
        env->SetByteArrayRegion(result, 0, static_cast<jsize>(length),
                                reinterpret_cast<const jbyte*>(value));
    }
    return result;
}

extern "C" JNIEXPORT void JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeFree(JNIEnv*, jclass, jlong runtime, jlong pointer) {
    sdxLlmFree(from_handle<sdx_llm_runtime_t>(runtime), from_handle<void>(pointer));
}

extern "C" JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_nativeGetLastError(
        JNIEnv* env, jclass, jlong runtime, jbyteArray buffer, jint capacity) {
    if (buffer == nullptr || capacity < 0 || capacity > env->GetArrayLength(buffer)) return -1;
    std::vector<char> native_buf(static_cast<size_t>(capacity));
    char* dst = capacity == 0 ? nullptr : native_buf.data();
    const int result = sdxLlmGetLastError(
            from_handle<sdx_llm_runtime_t>(runtime), dst, static_cast<int32_t>(capacity));
    if (capacity > 0 && !env->ExceptionCheck()) {
        env->SetByteArrayRegion(buffer, 0, capacity, reinterpret_cast<const jbyte*>(native_buf.data()));
    }
    return result;
}
