package io.github.logeshlodi.apiframework.resilience;

import java.time.Duration;
import java.util.function.Supplier;

import io.restassured.response.Response;

/**
 * Calls an endpoint and, on 429 Too Many Requests, waits for the server's
 * {@code Retry-After} seconds before trying again, up to a fixed number of attempts.
 * Honouring Retry-After (instead of hammering the API) is what well-behaved clients do.
 */
public final class RetryAfterHandler {

    private final int maxAttempts;
    private final Duration maxWait;

    public RetryAfterHandler(int maxAttempts, Duration maxWait) {
        this.maxAttempts = maxAttempts;
        this.maxWait = maxWait;
    }

    public Response call(Supplier<Response> request) throws InterruptedException {
        Response response = request.get();
        for (int attempt = 1; attempt < maxAttempts && response.getStatusCode() == 429; attempt++) {
            String header = response.getHeader("Retry-After");
            long seconds = header == null ? 1 : Long.parseLong(header.trim());
            Duration wait = Duration.ofSeconds(seconds);
            Thread.sleep((wait.compareTo(maxWait) > 0 ? maxWait : wait).toMillis());
            response = request.get();
        }
        return response;
    }
}
