package ai.elthoria.mcp.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.support.GenericApplicationContext;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ProductStdinLifecycleTest {
    @TempDir
    Path temp;

    @Test
    void eofBeforeStartupDefersActualContextCloseAndPreservesOwnershipThroughBeanDestruction() throws Exception {
        Map<String, String> env = Map.of("ELTHORIA_PRODUCT_BOOTSTRAP", "true",
                "ELTHORIA_KOMPILE_HARNESS_CHILD", "true", "ELTHORIA_HOME", temp.resolve("home").toString());
        String[] args = {"--mcp.server.transport=stdio"};
        ProductMcpBootstrap owner = ProductMcpBootstrap.prepare(env, args);
        ProductStdinLifecycle input = new ProductStdinLifecycle(new ByteArrayInputStream(new byte[0]));
        CountDownLatch destroyEntered = new CountDownLatch(1);
        CountDownLatch allowDestroy = new CountDownLatch(1);
        CountDownLatch complete = new CountDownLatch(1);
        AtomicInteger closes = new AtomicInteger();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean("destructionProbe", DestructionProbe.class, () -> new DestructionProbe(() -> {
            destroyEntered.countDown();
            await(allowDestroy);
        }));
        context.addApplicationListener(event -> {
            if (event instanceof ContextClosedEvent) {
                closes.incrementAndGet();
            }
        });
        context.refresh();
        try {
            assertEquals(-1, input.read());
            assertTrue(context.isActive(), "EOF during startup must be remembered, not lost or closed mid-refresh");
            assertEquals(1, destroyEntered.getCount());
            input.started(() -> {
                try {
                    StandaloneMcpServerApplication.closeProductContext(context, owner);
                } catch (Throwable problem) {
                    failure.set(problem);
                } finally {
                    complete.countDown();
                }
            });
            assertTrue(destroyEntered.await(5, TimeUnit.SECONDS));
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, args),
                    "ContextClosedEvent alone is too early to release the database lock");
            input.requestClose();
            input.close();
            allowDestroy.countDown();
            assertTrue(complete.await(5, TimeUnit.SECONDS));
            assertNull(failure.get());
            assertFalse(context.isActive());
            assertEquals(1, closes.get());
            try (ProductMcpBootstrap reopened = ProductMcpBootstrap.prepare(env, args)) {
                assertNotNull(reopened);
            }
        } finally {
            allowDestroy.countDown();
            context.close();
            owner.close();
        }
    }

    @Test
    void failedContextCloseCannotReleaseOwnershipAsThoughShutdownSucceeded() throws Exception {
        Map<String, String> env = Map.of("ELTHORIA_PRODUCT_BOOTSTRAP", "true",
                "ELTHORIA_KOMPILE_HARNESS_CHILD", "true", "ELTHORIA_HOME", temp.resolve("failed-close").toString());
        String[] args = {"--mcp.server.transport=stdio"};
        try (ProductMcpBootstrap owner = ProductMcpBootstrap.prepare(env, args)) {
            GenericApplicationContext failed = new GenericApplicationContext() {
                @Override
                public void close() {
                    throw new IllegalStateException("Simulated incomplete context shutdown");
                }
            };
            assertThrows(IllegalStateException.class,
                    () -> StandaloneMcpServerApplication.closeProductContext(failed, owner));
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(env, args));
        }
    }

    @Test
    void ordinaryContextCloseEventDefersReleaseUntilAllBeansHaveBeenDestroyed() throws Exception {
        Path home = temp.resolve("ordinary-close");
        Map<String, String> productEnv = Map.of("ELTHORIA_PRODUCT_BOOTSTRAP", "true",
                "ELTHORIA_KOMPILE_HARNESS_CHILD", "true", "ELTHORIA_HOME", home.toString());
        ServerDataOwnership owner = ServerDataOwnership.prepareOrdinary(Map.of(ServerDataOwnership.LOCK_ENV,
                home.resolve("data").resolve(ServerDataOwnership.LOCK_FILE).toString()));
        // This lifecycle is NOT installed as System.in: ordinary EOF semantics stay unchanged.
        ProductStdinLifecycle lifecycle = new ProductStdinLifecycle(new ByteArrayInputStream(new byte[0]));
        CountDownLatch destroyEntered = new CountDownLatch(1);
        CountDownLatch allowDestroy = new CountDownLatch(1);
        CountDownLatch complete = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean("destructionProbe", DestructionProbe.class, () -> new DestructionProbe(() -> {
            destroyEntered.countDown();
            await(allowDestroy);
        }));
        context.addApplicationListener(event -> {
            if (event instanceof ContextClosedEvent) {
                lifecycle.requestClose();
            }
        });
        context.refresh();
        Thread externalClose = new Thread(context::close, "ordinary-external-close");
        try {
            externalClose.start();
            assertTrue(destroyEntered.await(5, TimeUnit.SECONDS));
            // Cover an event arriving before SpringApplication.run hands back its context.
            lifecycle.started(() -> {
                try {
                    StandaloneMcpServerApplication.closeOwnedContext(context, owner);
                } catch (Throwable problem) {
                    failure.set(problem);
                } finally {
                    complete.countDown();
                }
            });
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(productEnv,
                    new String[]{"--mcp.server.transport=stdio"}));
            assertEquals(1, complete.getCount(), "ContextClosedEvent must not release before bean destruction");
            allowDestroy.countDown();
            externalClose.join(5000);
            assertFalse(externalClose.isAlive());
            assertTrue(complete.await(5, TimeUnit.SECONDS));
            assertNull(failure.get());
            try (ProductMcpBootstrap successor = ProductMcpBootstrap.prepare(productEnv,
                    new String[]{"--mcp.server.transport=stdio"})) {
                assertNotNull(successor);
            }
        } finally {
            allowDestroy.countDown();
            externalClose.join(5000);
            context.close();
            owner.close();
        }
    }

    @Test
    void failedOrdinaryContextCloseRetainsOwnershipAgainstProductEntry() throws Exception {
        Path home = temp.resolve("ordinary-failed-close");
        try (ServerDataOwnership owner = ServerDataOwnership.acquire(home.resolve("data"))) {
            GenericApplicationContext failed = new GenericApplicationContext() {
                @Override
                public void close() {
                    throw new IllegalStateException("Simulated incomplete ordinary context shutdown");
                }
            };
            assertThrows(IllegalStateException.class,
                    () -> StandaloneMcpServerApplication.closeOwnedContext(failed, owner));
            assertThrows(IOException.class, () -> ProductMcpBootstrap.prepare(Map.of(
                    "ELTHORIA_PRODUCT_BOOTSTRAP", "true", "ELTHORIA_KOMPILE_HARNESS_CHILD", "true",
                    "ELTHORIA_HOME", home.toString()), new String[]{"--mcp.server.transport=stdio"}));
        }
    }

    @Test
    void bulkAndSingleReadsPassThroughAndCloseOnlyOnceOnAnIndependentThread() throws Exception {
        ByteArrayInputStream delegate = new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8));
        ProductStdinLifecycle input = new ProductStdinLifecycle(delegate);
        Thread reader = Thread.currentThread();
        CountDownLatch closed = new CountDownLatch(1);
        AtomicInteger closes = new AtomicInteger();
        AtomicReference<Thread> closingThread = new AtomicReference<>();
        AtomicReference<Boolean> holdsReadLock = new AtomicReference<>();
        input.started(() -> {
            closingThread.set(Thread.currentThread());
            holdsReadLock.set(Thread.holdsLock(delegate) || Thread.holdsLock(input));
            closes.incrementAndGet();
            closed.countDown();
        });
        assertEquals(3, input.available());
        assertEquals('a', input.read());
        byte[] buffer = new byte[4];
        assertEquals(2, input.read(buffer, 1, 2));
        assertEquals('b', buffer[1]);
        assertEquals('c', buffer[2]);
        assertEquals(0, closes.get());
        assertEquals(-1, input.read(buffer));
        assertEquals(-1, input.read());
        input.close();
        input.requestClose();
        assertTrue(closed.await(5, TimeUnit.SECONDS));
        assertEquals(1, closes.get());
        assertNotSame(reader, closingThread.get());
        assertEquals(Boolean.FALSE, holdsReadLock.get());
    }

    @Test
    void concurrentStartupAndEofCannotLoseCloseOrDispatchTwice() throws Exception {
        for (int i = 0; i < 20; i++) {
            ProductStdinLifecycle input = new ProductStdinLifecycle(new ByteArrayInputStream(new byte[0]));
            CountDownLatch start = new CountDownLatch(1);
            CountDownLatch closed = new CountDownLatch(1);
            AtomicInteger closes = new AtomicInteger();
            Thread startup = new Thread(() -> {
                await(start);
                input.started(() -> {
                    closes.incrementAndGet();
                    closed.countDown();
                });
            });
            Thread eof = new Thread(() -> {
                await(start);
                input.requestClose();
                input.requestClose();
            });
            startup.start();
            eof.start();
            start.countDown();
            startup.join(5000);
            eof.join(5000);
            assertFalse(startup.isAlive());
            assertFalse(eof.isAlive());
            assertTrue(closed.await(5, TimeUnit.SECONDS));
            assertEquals(1, closes.get());
        }
    }

    @Test
    void failedStartupCompletesWithoutBindingOrRunningAContextClose() {
        ProductStdinLifecycle input = new ProductStdinLifecycle(new ByteArrayInputStream(new byte[0]));
        input.requestClose();
        input.startupFailed();
        input.requestClose();
        assertThrows(IllegalStateException.class, () -> input.started(() -> fail("No started context")));
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting for lifecycle handoff");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError(interrupted);
        }
    }

    static class DestructionProbe implements DisposableBean {
        private final Runnable destroy;

        DestructionProbe(Runnable destroy) {
            this.destroy = destroy;
        }

        @Override
        public void destroy() {
            destroy.run();
        }
    }
}
