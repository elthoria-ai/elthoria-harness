#include <jni.h>

#include "elthoria_harness.h"

#include <cstdint>
#include <string>

namespace {

template <typename T>
T* from_handle(jlong value) {
    return reinterpret_cast<T*>(static_cast<uintptr_t>(static_cast<uint64_t>(value)));
}

jlong to_handle(const void* value) {
    return static_cast<jlong>(reinterpret_cast<uintptr_t>(value));
}

std::string from_jstring(JNIEnv* env, jstring value) {
    if (value == nullptr) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) return {};
    std::string out(chars);
    env->ReleaseStringUTFChars(value, chars);
    return out;
}

jstring copy_and_free(JNIEnv* env, graal_isolatethread_t* thread, char* native_str) {
    if (native_str == nullptr) {
        return env->NewStringUTF("{\"ok\":false,\"error\":\"Elthoria native harness returned null\"}");
    }
    jstring res = env->NewStringUTF(native_str);
    emh_free(thread, native_str);
    return res;
}

}  // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_harness_ElthoriaHarnessNative_abiVersion(JNIEnv*, jclass, jlong thread_handle) {
    return emh_abi_version(from_handle<graal_isolatethread_t>(thread_handle));
}

JNIEXPORT jlong JNICALL
Java_ai_elthoria_mobile_harness_ElthoriaHarnessNative_createIsolate(JNIEnv*, jclass) {
    return to_handle(emh_create_isolate());
}

JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_harness_ElthoriaHarnessNative_tearDownIsolate(JNIEnv*, jclass, jlong thread_handle) {
    auto* thread = from_handle<graal_isolatethread_t>(thread_handle);
    return thread == nullptr ? 0 : emh_tear_down_isolate(thread);
}

JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_harness_ElthoriaHarnessNative_init(
        JNIEnv* env, jclass, jlong thread_handle, jstring data_dir) {
    auto* thread = from_handle<graal_isolatethread_t>(thread_handle);
    std::string dir = from_jstring(env, data_dir);
    return emh_init(thread, dir.c_str());
}

JNIEXPORT jint JNICALL
Java_ai_elthoria_mobile_harness_ElthoriaHarnessNative_shutdown(JNIEnv*, jclass, jlong thread_handle) {
    auto* thread = from_handle<graal_isolatethread_t>(thread_handle);
    return thread == nullptr ? 0 : emh_shutdown(thread);
}

JNIEXPORT jstring JNICALL
Java_ai_elthoria_mobile_harness_ElthoriaHarnessNative_callJson(
        JNIEnv* env, jclass, jlong thread_handle, jstring method, jstring params_json) {
    auto* thread = from_handle<graal_isolatethread_t>(thread_handle);
    std::string m = from_jstring(env, method);
    std::string p = from_jstring(env, params_json);
    return copy_and_free(env, thread, emh_call(thread, m.c_str(), p.c_str()));
}

JNIEXPORT jstring JNICALL
Java_ai_elthoria_mobile_harness_ElthoriaHarnessNative_lastError(JNIEnv* env, jclass, jlong thread_handle) {
    auto* thread = from_handle<graal_isolatethread_t>(thread_handle);
    return copy_and_free(env, thread, emh_last_error(thread));
}

}  // extern "C"
