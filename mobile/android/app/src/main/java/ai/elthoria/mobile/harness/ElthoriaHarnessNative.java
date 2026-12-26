package ai.elthoria.mobile.harness;

/**
 * Direct zero-JavaCPP JNI bridge to Elthoria's GraalVM AOT mobile harness
 * ({@code libelthoria_harness_android.so} via {@code libjnielthoria_harness.so}).
 */
public final class ElthoriaHarnessNative {
    private static volatile boolean loaded = false;
    private static volatile Throwable loadError = null;

    static {
        try {
            System.loadLibrary("elthoria_harness_android");
            System.loadLibrary("jnielthoria_harness");
            loaded = true;
        } catch (Throwable t) {
            loadError = t;
            loaded = false;
        }
    }

    private ElthoriaHarnessNative() {}

    public static boolean isLoaded() {
        return loaded;
    }

    public static Throwable loadError() {
        return loadError;
    }

    public static void ensureLoaded() {
        if (!loaded) {
            String msg = "Elthoria AOT harness native libraries (libelthoria_harness_android.so + libjnielthoria_harness.so) are not loaded";
            if (loadError != null) {
                throw new UnsatisfiedLinkError(msg + ": " + loadError.getMessage());
            }
            throw new UnsatisfiedLinkError(msg);
        }
    }

    public static native int abiVersion(long threadHandle);

    public static native long createIsolate();

    public static native int tearDownIsolate(long threadHandle);

    public static native int init(long threadHandle, String dataDir);

    public static native int shutdown(long threadHandle);

    public static native String callJson(long threadHandle, String method, String paramsJson);

    public static native String lastError(long threadHandle);
}
