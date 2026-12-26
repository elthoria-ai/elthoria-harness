package ai.elthoria.mobile.model

import java.io.Closeable
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Single-OS-thread owner for GraalVM AOT single-isolate libraries ({@code -H:-SpawnIsolates}).
 *
 * <p>Ported from Kompile's {@code SdxOwnerThreadLifecycle}: every isolate creation, native call,
 * unload, and teardown executes on the exact same dedicated daemon thread so GraalVM's thread-local
 * isolate context is never violated across coroutine dispatchers.
 */
class SdxOwnerThreadLifecycle(
    private val threadName: String,
) : Closeable {

    private val closed = AtomicBoolean(false)
    @Volatile
    private var ownerThreadId: Long = -1L

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread({
            ownerThreadId = Thread.currentThread().id
            runnable.run()
        }, threadName).apply {
            isDaemon = true
        }
    }

    fun isClosed(): Boolean = closed.get()

    fun <T> submit(block: () -> T): T {
        check(!closed.get()) { "$threadName has been closed" }
        if (Thread.currentThread().id == ownerThreadId) {
            return block()
        }
        return executor.submit(Callable { block() }).get()
    }

    fun closeWith(cleanupOnOwnerThread: () -> Unit) {
        if (!closed.compareAndSet(false, true)) return
        try {
            if (Thread.currentThread().id == ownerThreadId) {
                cleanupOnOwnerThread()
            } else {
                executor.submit { cleanupOnOwnerThread() }.get(10, TimeUnit.SECONDS)
            }
        } catch (_: Throwable) {
            // Best-effort native cleanup on shutdown.
        } finally {
            executor.shutdown()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }
    }

    override fun close() {
        closeWith {}
    }
}
