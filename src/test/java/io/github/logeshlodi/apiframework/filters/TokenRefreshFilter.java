package io.github.logeshlodi.apiframework.filters;

import java.util.function.Supplier;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

/**
 * Adds a bearer token and, if the server answers 401 (token expired or revoked),
 * fetches a fresh token and replays the request ONCE.
 *
 * <p>Why a filter: every client and every test gets the behaviour for free, and the
 * retry is limited to one replay, so a genuinely wrong credential still fails fast.
 */
public final class TokenRefreshFilter implements Filter {

    private final Supplier<String> tokenSource;
    private String token;
    private int refreshes;
    private boolean replaying;

    public TokenRefreshFilter(Supplier<String> tokenSource) {
        this.tokenSource = tokenSource;
    }

    @Override
    public synchronized Response filter(FilterableRequestSpecification request, FilterableResponseSpecification response,
            FilterContext context) {
        if (token == null) {
            token = tokenSource.get();
        }
        request.replaceHeader("Authorization", "Bearer " + token);
        Response first = context.next(request, response);
        if (first.getStatusCode() != 401 || replaying) {
            return first;
        }
        token = tokenSource.get();
        refreshes++;
        request.replaceHeader("Authorization", "Bearer " + token);
        // next() works once per chain, so the replay is a fresh send. That send runs the filters
        // again (including this one); the flag stops the replay from triggering another refresh.
        replaying = true;
        try {
            return context.send(request);
        } finally {
            replaying = false;
        }
    }

    public synchronized int refreshes() {
        return refreshes;
    }
}
