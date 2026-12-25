package ai.elthoria.mobile.nativeapi;

import ai.elthoria.mobile.ElthoriaMobileEngine;
import org.graalvm.nativeimage.Isolate;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.UnmanagedMemory;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Stable C ABI ({@code emh_*}) for the stock-GraalVM 21 AOT Elthoria mobile harness
 * ({@code libelthoria_harness_android.so} on Android arm64-v8a and
 * {@code ElthoriaHarness.xcframework} on iOS arm64 + Simulator).
 *
 * <p>Mirrors Kompile's {@code kmh_*} single-isolate, thread-affine C ABI so Android JNI
 * and iOS Swift/Objective-C hosts can embed Elthoria's deterministic world simulation,
 * Kompile graph reasoning, world-building diagnostics, and bot world-state hooks natively
 * with zero JVM or Spring Boot runtime.</p>
 */
public final class ElthoriaMobileCApi {

    public static final int ABI_VERSION = 1;

    private static final AtomicReference<ElthoriaMobileEngine> ENGINE = new AtomicReference<>();
    private static final ThreadLocal<String> LAST_ERROR = ThreadLocal.withInitial(() -> "");

    private ElthoriaMobileCApi() {
    }

    @CEntryPoint(name = "emh_abi_version")
    public static int emhAbiVersion(IsolateThread thread) {
        return ABI_VERSION;
    }

    @CEntryPoint(name = "emh_create_isolate", builtin = CEntryPoint.Builtin.CREATE_ISOLATE)
    public static native IsolateThread emhCreateIsolate();

    @CEntryPoint(name = "emh_attach_thread", builtin = CEntryPoint.Builtin.ATTACH_THREAD)
    public static native IsolateThread emhAttachThread(Isolate isolate);

    @CEntryPoint(name = "emh_detach_thread", builtin = CEntryPoint.Builtin.DETACH_THREAD)
    public static native int emhDetachThread(IsolateThread thread);

    @CEntryPoint(name = "emh_tear_down_isolate", builtin = CEntryPoint.Builtin.TEAR_DOWN_ISOLATE)
    public static native int emhTearDownIsolate(IsolateThread thread);

    @CEntryPoint(name = "emh_init")
    public static int emhInit(IsolateThread thread, CCharPointer dataDir) {
        try {
            LAST_ERROR.set("");
            String dir = dataDir.isNull() ? "" : CTypeConversion.toJavaString(dataDir);
            if (dir.isBlank()) {
                LAST_ERROR.set("emh_init requires a non-empty data_dir path");
                return -1;
            }
            ElthoriaMobileEngine created = new ElthoriaMobileEngine(Path.of(dir));
            ElthoriaMobileEngine previous = ENGINE.getAndSet(created);
            if (previous != null) {
                previous.close();
            }
            return 0;
        } catch (Throwable t) {
            LAST_ERROR.set(failureDetails(t));
            return -1;
        }
    }

    @CEntryPoint(name = "emh_shutdown")
    public static int emhShutdown(IsolateThread thread) {
        try {
            ElthoriaMobileEngine engine = ENGINE.getAndSet(null);
            if (engine != null) {
                engine.close();
            }
            return 0;
        } catch (Throwable t) {
            LAST_ERROR.set(failureDetails(t));
            return -1;
        }
    }

    @CEntryPoint(name = "emh_call")
    public static CCharPointer emhCall(
            IsolateThread thread,
            CCharPointer method,
            CCharPointer paramsJson) {
        try {
            ElthoriaMobileEngine engine = ENGINE.get();
            if (engine == null) {
                return copyToUnmanaged("{\"ok\":false,\"error\":\"Elthoria mobile harness not initialized\"}");
            }
            String m = method.isNull() ? "" : CTypeConversion.toJavaString(method);
            String p = paramsJson.isNull() ? "{}" : CTypeConversion.toJavaString(paramsJson);
            return copyToUnmanaged(engine.callJson(m, p));
        } catch (Throwable t) {
            LAST_ERROR.set(failureDetails(t));
            return copyToUnmanaged("{\"ok\":false,\"error\":\"" + escapeJson(t.getMessage()) + "\"}");
        }
    }

    @CEntryPoint(name = "emh_last_error")
    public static CCharPointer emhLastError(IsolateThread thread) {
        String err = LAST_ERROR.get();
        return copyToUnmanaged(err == null ? "" : err);
    }

    @CEntryPoint(name = "emh_free")
    public static void emhFree(IsolateThread thread, CCharPointer ptr) {
        if (ptr.isNonNull()) {
            UnmanagedMemory.free(ptr);
        }
    }

    private static CCharPointer copyToUnmanaged(String value) {
        byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
        CCharPointer buffer = UnmanagedMemory.malloc(bytes.length + 1);
        if (buffer.isNull()) {
            return WordFactory.nullPointer();
        }
        for (int i = 0; i < bytes.length; i++) {
            buffer.write(i, bytes[i]);
        }
        buffer.write(bytes.length, (byte) 0);
        return buffer;
    }

    private static String failureDetails(Throwable t) {
        String msg = t.getMessage();
        return t.getClass().getName() + (msg == null || msg.isBlank() ? "" : ": " + msg);
    }

    private static String escapeJson(String value) {
        if (value == null) return "unknown error";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
