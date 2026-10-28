package ai.elthoria.mcp.server;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;

/** Product-only EOF handoff: never close Spring while inside the SDK's stream read lock. */
final class ProductStdinLifecycle extends InputStream {
    private final InputStream input;
    private final CountDownLatch closed = new CountDownLatch(1);
    private Runnable closeAction;
    private boolean requested;
    private boolean dispatched;
    private final Thread shutdownHook = new Thread(this::shutdown, "elthoria-product-shutdown");

    ProductStdinLifecycle(InputStream input) {
        this.input = Objects.requireNonNull(input);
    }

    void installShutdownHook() {
        Runtime.getRuntime().addShutdownHook(shutdownHook);
    }

    /** Bind only after SpringApplication.run returns, including its startup callbacks. */
    synchronized void started(Runnable closeAction) {
        if (this.closeAction != null || dispatched) {
            throw new IllegalStateException("Product context already bound or startup finished");
        }
        this.closeAction = Objects.requireNonNull(closeAction);
        dispatchIfReady();
    }

    synchronized void requestClose() {
        requested = true;
        dispatchIfReady();
    }

    private void dispatchIfReady() {
        if (!requested || dispatched || closeAction == null) {
            return;
        }
        dispatched = true;
        Thread closer = new Thread(() -> {
            try {
                closeAction.run();
            } finally {
                closed.countDown();
                removeShutdownHook();
            }
        }, "elthoria-product-context-close");
        // Non-daemon: a completed EOF read must not let the JVM abandon context teardown.
        closer.start();
    }

    /** Spring has already synchronously cleaned up its failed startup before this is called. */
    synchronized void startupFailed() {
        if (!dispatched) {
            dispatched = true;
            closed.countDown();
            removeShutdownHook();
        }
    }

    private void removeShutdownHook() {
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook);
        } catch (IllegalStateException shuttingDown) {
            // The hook is already waiting for this very same close, not a second close owner.
        }
    }

    private void shutdown() {
        requestClose();
        boolean interrupted = false;
        while (true) {
            try {
                closed.await();
                break;
            } catch (InterruptedException interruption) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public int read() throws IOException {
        int value = input.read();
        if (value == -1) {
            requestClose();
        }
        return value;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        int count = input.read(bytes, offset, length);
        if (count == -1) {
            requestClose();
        }
        return count;
    }

    @Override
    public int available() throws IOException {
        return input.available();
    }

    @Override
    public void close() throws IOException {
        try {
            input.close();
        } finally {
            requestClose();
        }
    }
}
