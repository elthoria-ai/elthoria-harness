package ai.elthoria.mobile.model;

import java.nio.charset.StandardCharsets;

/**
 * Direct zero-JavaCPP JNI bridge to {@code libsdx_llm.so} via {@code libjnisdx_llm.so}.
 *
 * <p>Ported from Kompile's {@code kompile-chat-local} Android local model runtime:
 * bypasses JavaCPP process-global JNI caches so ART and GraalVM single-isolate native
 * libraries coexist cleanly on Android arm64-v8a across Vulkan, Hexagon HTP, Tensor G3,
 * and Tensor G5 accelerators.
 */
public final class SdxAndroidLlmNative {
    public static final int SDX_LLM_ABI_VERSION = 2;

    public static final int SDX_LLM_STATUS_OK = 0;
    public static final int SDX_LLM_STATUS_INVALID_ARGUMENT = 1;
    public static final int SDX_LLM_STATUS_UNSUPPORTED = 2;
    public static final int SDX_LLM_STATUS_IO_ERROR = 3;
    public static final int SDX_LLM_STATUS_RUNTIME_ERROR = 4;
    public static final int SDX_LLM_STATUS_CANCELLED = 5;

    private static volatile boolean loaded = false;
    private static volatile Throwable loadError = null;

    static {
        try {
            System.loadLibrary("sdx_llm");
            System.loadLibrary("jnisdx_llm");
            loaded = true;
        } catch (Throwable t) {
            loadError = t;
            loaded = false;
        }
    }

    private SdxAndroidLlmNative() {}

    public static boolean isLoaded() {
        return loaded;
    }

    public static Throwable loadError() {
        return loadError;
    }

    public static void ensureLoaded() {
        if (!loaded) {
            String msg = "SDX local model native libraries (libsdx_llm.so + libjnisdx_llm.so) are not packaged in this APK";
            if (loadError != null) {
                throw new UnsatisfiedLinkError(msg + ": " + loadError.getMessage());
            }
            throw new UnsatisfiedLinkError(msg);
        }
    }

    public interface ChunkCallback {
        void onChunk(byte[] utf8Bytes);
    }

    public interface CancelCallback {
        int shouldCancel();
    }

    public static byte[] utf8(String value) {
        return value == null ? null : value.getBytes(StandardCharsets.UTF_8);
    }

    public static String fromUtf8(byte[] bytes) {
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    public static native long nativeCreateRuntime();

    public static native int nativeDestroyRuntime(long runtime);

    public static native int nativeAbiVersion(long runtime);

    public static native int nativePrepareGguf(
            long runtime,
            byte[] sourceGguf,
            byte[] tokenizerPath,
            byte[] targetProfile,
            byte[] cacheDirectory,
            byte[] optionsJson,
            long[] outJson);

    public static native int nativeResolveModelBundle(
            long runtime,
            byte[] sourceSdz,
            byte[] targetProfile,
            byte[] cacheDirectory,
            long[] outJson);

    public static native long nativeLoadCompiledModel(
            long runtime,
            byte[] bundlePath,
            byte[] tokenizerPath,
            byte[] targetProfile,
            byte[] optionsJson);

    public static native int nativeUnloadModel(long runtime, long model);

    public static native int nativeRenderChatPrompt(
            long runtime,
            long model,
            byte[] messagesJson,
            int addGenerationPrompt,
            long[] outPrompt);

    public static native int nativeTokenCount(
            long runtime,
            long model,
            byte[] text,
            int addSpecialTokens,
            int[] outCount);

    public static native int nativeParseChatResult(
            long runtime,
            long model,
            byte[] requestJson,
            byte[] rawText,
            long[] outJson);

    public static native int nativeLastResultJson(long runtime, long model, long[] outJson);

    public static native int nativeGenerateStreaming(
            long runtime,
            long model,
            byte[] prompt,
            byte[] optionsJson,
            ChunkCallback onChunk,
            CancelCallback shouldCancel,
            long[] outText);

    public static native int nativeVlmExtract(
            long runtime,
            byte[] modelPath,
            byte[] tokenizerPath,
            byte[] inputPath,
            byte[] optionsJson,
            long[] outText);

    public static native int nativeAudioTranscribe(
            long runtime,
            byte[] modelPath,
            byte[] audioPath,
            byte[] optionsJson,
            long[] outText);

    public static native byte[] nativeReadUtf8(long pointer);

    public static native void nativeFree(long runtime, long pointer);

    public static native int nativeGetLastError(long runtime, byte[] buffer, int capacity);
}
