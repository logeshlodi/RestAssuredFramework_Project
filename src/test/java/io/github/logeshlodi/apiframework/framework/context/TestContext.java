package io.github.logeshlodi.apiframework.framework.context;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Module 13b: per-thread test state with {@link ThreadLocal}.
 *
 * <p>When TestNG runs tests in parallel, every {@code static} or shared field is seen by
 * several threads at once: one test overwrites another's token, id or response, and the
 * failures look random. A {@code ThreadLocal} gives each thread its own copy, so code can
 * keep the convenience of a static accessor without sharing data between tests.
 *
 * <p>Always {@link #clear()} after each test: thread pools reuse threads, and a value left
 * behind leaks into the next test that runs on the same thread.
 */
public final class TestContext {

    private static final ThreadLocal<Map<String, Object>> VALUES = ThreadLocal.withInitial(HashMap::new);
    private static final ThreadLocal<String> CORRELATION_ID =
            ThreadLocal.withInitial(() -> "test-" + UUID.randomUUID());

    private TestContext() {
    }

    public static String correlationId() {
        return CORRELATION_ID.get();
    }

    public static void put(String key, Object value) {
        VALUES.get().put(key, value);
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(String key) {
        return (T) VALUES.get().get(key);
    }

    /** Removes this thread's values; call it in an {@code @AfterMethod(alwaysRun = true)}. */
    public static void clear() {
        VALUES.remove();
        CORRELATION_ID.remove();
    }
}
