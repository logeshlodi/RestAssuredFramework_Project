package Org.Testing.Support;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Deterministic in-process API for the framework examples. It deliberately models
 * common API-testing concerns without relying on a shared public test service.
 */
public final class LegacyApiFixture implements AutoCloseable {

    private HttpServer server;

    public synchronized void start() throws IOException {
        if (server != null) {
            return;
        }

        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::handleRequest);
        server.start();
    }

    public String baseUrl() {
        if (server == null) {
            throw new IllegalStateException("The local API fixture has not been started.");
        }
        return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        exchange.getResponseHeaders().set("X-Correlation-Id", "learning-fixture-001");

        if ("POST".equals(method) && "/friends".equals(path)) {
            writeJson(exchange, 201, "{\"id\":\"999\",\"firstName\":\"Arshbir\",\"lastName\":\"Singh\"}");
            return;
        }
        if ("GET".equals(method) && "/friends".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"firstName\":\"Arshbir\",\"lastName\":\"Singh Bhatti\"}");
            return;
        }
        if ("PUT".equals(method) && "/friends/999".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"firstName\":\"Logesh\",\"lastName\":\"Singh Bhatti\"}");
            return;
        }
        if ("DELETE".equals(method) && "/friends/999".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"deleted\":true}");
            return;
        }

        if ("GET".equals(method) && path.startsWith("/users/")) {
            String id = path.substring("/users/".length());
            writeJson(exchange, 200, "{\"id\":\"" + id + "\",\"name\":\"Interview User\",\"roles\":[\"reader\",\"tester\"],\"query\":\"" + rawQuery(exchange) + "\"}");
            return;
        }
        if ("GET".equals(method) && "/search".equals(path)) {
            writeJson(exchange, 200, "{\"status\":\"" + queryValue(exchange, "status") + "\",\"page\":\"" + queryValue(exchange, "page") + "\",\"limit\":\"" + queryValue(exchange, "limit") + "\"}");
            return;
        }
        if ("GET".equals(method) && "/xml/users/42".equals(path)) {
            writeXml(exchange, 200, "<user><id>42</id><name>Interview User</name><role>tester</role></user>");
            return;
        }
        if ("GET".equals(method) && "/versioned/v1/users/42".equals(path)) {
            exchange.getResponseHeaders().set("X-API-Version", "1");
            writeJson(exchange, 200, "{\"id\":\"42\",\"name\":\"Versioned User\",\"version\":1}");
            return;
        }

        if ("POST".equals(method) && "/oauth/token".equals(path)) {
            String requestBody = readRequestBody(exchange);
            boolean validClientCredentials = requestBody.contains("grant_type=client_credentials")
                    && requestBody.contains("client_id=learning-client")
                    && requestBody.contains("client_secret=learning-secret");
            writeJson(exchange, validClientCredentials ? 200 : 401,
                    validClientCredentials
                            ? "{\"access_token\":\"fixture-oauth-token\",\"token_type\":\"Bearer\",\"expires_in\":3600}"
                            : "{\"error\":\"invalid_client\"}");
            return;
        }

        if ("GET".equals(method) && "/secure/basic".equals(path)) {
            String expected = "Basic " + Base64.getEncoder().encodeToString("learner:password".getBytes(StandardCharsets.UTF_8));
            authorize(exchange, expected);
            return;
        }
        if ("GET".equals(method) && "/secure/bearer".equals(path)) {
            authorize(exchange, "Bearer demo-token");
            return;
        }
        if ("GET".equals(method) && "/secure/api-key".equals(path)) {
            if ("demo-api-key".equals(exchange.getRequestHeaders().getFirst("X-API-Key"))) {
                writeJson(exchange, 200, "{\"authenticated\":true,\"scheme\":\"api-key\"}");
            } else {
                writeJson(exchange, 401, "{\"error\":\"UNAUTHORIZED\"}");
            }
            return;
        }
        if ("GET".equals(method) && "/secure/oauth".equals(path)) {
            authorize(exchange, "Bearer fixture-oauth-token");
            return;
        }

        if ("GET".equals(method) && "/session".equals(path)) {
            exchange.getResponseHeaders().add("Set-Cookie", "sessionId=demo-session; Path=/; HttpOnly");
            writeJson(exchange, 200, "{\"session\":\"created\"}");
            return;
        }
        if ("GET".equals(method) && "/session/validate".equals(path)) {
            boolean hasSession = String.valueOf(exchange.getRequestHeaders().getFirst("Cookie")).contains("sessionId=demo-session");
            writeJson(exchange, hasSession ? 200 : 401, hasSession ? "{\"session\":\"valid\"}" : "{\"error\":\"UNAUTHORIZED\"}");
            return;
        }
        if ("GET".equals(method) && "/errors/validation".equals(path)) {
            writeJson(exchange, 422, "{\"error\":{\"code\":\"VALIDATION_ERROR\",\"message\":\"email is required\"}}");
            return;
        }
        if ("POST".equals(method) && "/upload".equals(path)) {
            String contentType = String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type"));
            writeJson(exchange, contentType.startsWith("multipart/form-data") ? 201 : 415,
                    contentType.startsWith("multipart/form-data") ? "{\"uploaded\":true,\"fileName\":\"sample.txt\"}" : "{\"error\":\"UNSUPPORTED_MEDIA_TYPE\"}");
            return;
        }
        if ("POST".equals(method) && "/profiles".equals(path)) {
            writeJson(exchange, 201, "{\"id\":\"42\",\"name\":\"Interview User\",\"address\":{\"line1\":\"42 API Street\",\"city\":\"Chennai\",\"country\":\"India\"},\"roles\":[\"reader\",\"tester\"]}");
            return;
        }

        writeJson(exchange, 404, "{\"error\":\"ROUTE_NOT_FOUND\"}");
    }

    private static void authorize(HttpExchange exchange, String expectedAuthorization) throws IOException {
        if (expectedAuthorization.equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
            writeJson(exchange, 200, "{\"authenticated\":true}");
        } else {
            writeJson(exchange, 401, "{\"error\":\"UNAUTHORIZED\"}");
        }
    }

    private static String rawQuery(HttpExchange exchange) {
        String query = exchange.getRequestURI().getRawQuery();
        return query == null ? "" : query;
    }

    private static String queryValue(HttpExchange exchange, String name) {
        String query = rawQuery(exchange);
        for (String pair : query.split("&")) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2 && name.equals(URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8))) {
                return URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void writeJson(HttpExchange exchange, int status, String body) throws IOException {
        write(exchange, status, "application/json; charset=UTF-8", body);
    }

    private static void writeXml(HttpExchange exchange, int status, String body) throws IOException {
        write(exchange, status, "application/xml; charset=UTF-8", body);
    }

    private static void write(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream responseBody = exchange.getResponseBody()) {
            responseBody.write(bytes);
        }
    }

    @Override
    public synchronized void close() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }
}
