package io.github.logeshlodi.apiframework.framework.filters;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

/**
 * <b>Chain of Responsibility</b>: Rest Assured passes every request through a chain of
 * filters; each one may change the request, then calls {@code ctx.next(...)} to hand it
 * to the next filter (the last link sends the HTTP call), and may inspect the response
 * on the way back. Logging, auth refresh and reporting tools (e.g. Allure) all plug in this way.
 *
 * <p>This filter tags each request with an {@code X-Correlation-Id}, so a failing test can be
 * traced through the server logs of every service the call touched.
 */
public final class CorrelationIdFilter implements Filter {

    public static final String HEADER = "X-Correlation-Id";
    private static final Logger LOG = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    public Response filter(FilterableRequestSpecification request, FilterableResponseSpecification response,
            FilterContext context) {
        if (!request.getHeaders().hasHeaderWithName(HEADER)) {
            request.header(HEADER, "ra-" + UUID.randomUUID());
        }
        Response result = context.next(request, response); // pass along the chain
        LOG.debug("{} {} -> {} [{}={}]", request.getMethod(), request.getURI(), result.getStatusCode(),
                HEADER, request.getHeaders().getValue(HEADER));
        return result;
    }
}
