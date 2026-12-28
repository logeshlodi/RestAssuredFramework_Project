package io.github.logeshlodi.apiframework.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * A small, deterministic HTTP API that runs inside the test JVM.
 *
 * <p>Why it exists: public demo APIs go offline, change data and rate-limit CI
 * (the old {@code dummy.restapiexample.com} example is now a suspended site).
 * A local fixture keeps every learning example runnable offline, in parallel and
 * in CI. Real public APIs are still covered by the opt-in {@code live} group.
 *
 * <p>Enterprise note: teams usually use a mocking tool such as WireMock for this
 * (see {@code io.github.logeshlodi.apiframework.mocking.WireMockStubbingTest}); this hand-written
 * server is kept because it shows what a mock server does underneath.
 */
public final class LearningApiFixture implements AutoCloseable {

    /** Fake credentials, deliberately public. Never put real secrets in source code. */
    public static final String OAUTH_CLIENT_ID = "learning-client";
    public static final String OAUTH_CLIENT_SECRET = "learning-secret";
    public static final String OAUTH_ACCESS_TOKEN = "learning-access-token";

    private static final Map<String, String> USER_NAMES = Map.of(
            "1", "Ada Lovelace",
            "42", "Interview User",
            "99", "Grace Hopper");

    /** Digest login for {@code /secure/digest}; the same fake values as config/local.properties. */
    public static final String DIGEST_USER = "learner";
    public static final String DIGEST_PASSWORD = "digest-password";
    public static final String DIGEST_REALM = "learning-fixture";

    private static final Pattern DIGEST_PART = Pattern.compile("(\\w+)=(?:\"([^\"]*)\"|([^,\\s]+))");
    private static final Pattern HOPS = Pattern.compile("/redirects/hops/(\\d+)");

    private final Set<String> digestNonces = ConcurrentHashMap.newKeySet();
    private HttpServer server;

    public synchronized void start() throws IOException {
        if (server != null) {
            return;
        }
        // Port 0 asks the OS for any free port, so parallel runs never collide.
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::handleRequest);
        server.start();
    }

    public synchronized String baseUrl() {
        if (server == null) {
            throw new IllegalStateException("The local API fixture has not been started.");
        }
        return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        try (exchange) {
            route(exchange);
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        exchange.getResponseHeaders().set("X-Correlation-Id", "learning-fixture-001");

        // ---- Module 1: the original friends CRUD flow --------------------------------------
        if ("POST".equals(method) && "/friends".equals(path)) {
            String body = readBody(exchange);
            if (!body.matches("(?s).*\"firstName\"\\s*:\\s*\".*")) { // must be a JSON string, not null
                writeJson(exchange, 400, "{\"error\":\"firstName is required\"}");
                return;
            }
            writeJson(exchange, 201, "{\"id\":\"999\",\"firstName\":\"Arshbir\",\"lastName\":\"Singh\"}");
            return;
        }
        if ("GET".equals(method) && "/friends".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"firstName\":\"Arshbir\",\"lastName\":\"Singh Bhatti\"}");
            return;
        }
        if ("GET".equals(method) && "/friends/999".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"firstName\":\"Arshbir\",\"lastName\":\"Singh\"}");
            return;
        }
        if ("PUT".equals(method) && "/friends/999".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"firstName\":\"Logesh\",\"lastName\":\"Singh Bhatti\"}");
            return;
        }
        if ("PATCH".equals(method) && "/friends/999".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"firstName\":\"Arshbir\",\"lastName\":\"Singh\",\"profession\":\"QA Engineer\"}");
            return;
        }
        if ("DELETE".equals(method) && "/friends/999".equals(path)) {
            writeJson(exchange, 200, "{\"id\":\"999\",\"deleted\":true}");
            return;
        }

        // ---- Users: JSON, XML, collections, HEAD and OPTIONS ---------------------------------
        if ("GET".equals(method) && "/users".equals(path)) {
            writeJson(exchange, 200, """
                    {"page":1,"total":3,"data":[
                      {"id":1,"name":"Ada Lovelace","age":36,"active":true,"roles":["admin","tester"]},
                      {"id":42,"name":"Interview User","age":30,"active":true,"roles":["reader","tester"]},
                      {"id":99,"name":"Grace Hopper","age":85,"active":false,"roles":["reader"]}
                    ]}""");
            return;
        }
        if (("GET".equals(method) || "HEAD".equals(method)) && path.startsWith("/users/")) {
            String id = path.substring("/users/".length());
            String name = USER_NAMES.getOrDefault(id, "Interview User");
            writeJson(exchange, 200, "{\"id\":\"" + id + "\",\"name\":\"" + name
                    + "\",\"roles\":[\"reader\",\"tester\"],\"query\":\"" + rawQuery(exchange) + "\"}");
            return;
        }
        if ("OPTIONS".equals(method) && "/users".equals(path)) {
            exchange.getResponseHeaders().set("Allow", "GET, HEAD, OPTIONS");
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        if ("GET".equals(method) && "/search".equals(path)) {
            writeJson(exchange, 200, "{\"status\":\"" + queryValue(rawQuery(exchange), "status") + "\",\"page\":\""
                    + queryValue(rawQuery(exchange), "page") + "\",\"limit\":\"" + queryValue(rawQuery(exchange), "limit") + "\"}");
            return;
        }
        if ("GET".equals(method) && "/xml/users/42".equals(path)) {
            writeXml(exchange, 200, "<user><id>42</id><name>Interview User</name><role>tester</role></user>");
            return;
        }
        // API versioning: a versioned route plus a version header (used by OAuthAndProfilesTest).
        if ("GET".equals(method) && "/versioned/v1/users/42".equals(path)) {
            exchange.getResponseHeaders().set("X-API-Version", "1");
            writeJson(exchange, 200, "{\"id\":\"42\",\"name\":\"Versioned User\",\"version\":1}");
            return;
        }

        // ---- Authentication -----------------------------------------------------------------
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
        if ("POST".equals(method) && "/oauth/token".equals(path)) {
            String form = readBody(exchange);
            boolean valid = "client_credentials".equals(queryValue(form, "grant_type"))
                    && OAUTH_CLIENT_ID.equals(queryValue(form, "client_id"))
                    && OAUTH_CLIENT_SECRET.equals(queryValue(form, "client_secret"));
            if (valid) {
                writeJson(exchange, 200, "{\"access_token\":\"" + OAUTH_ACCESS_TOKEN
                        + "\",\"token_type\":\"Bearer\",\"expires_in\":3600}");
            } else {
                writeJson(exchange, 401, "{\"error\":\"invalid_client\"}");
            }
            return;
        }
        if ("GET".equals(method) && "/secure/oauth".equals(path)) {
            authorize(exchange, "Bearer " + OAUTH_ACCESS_TOKEN);
            return;
        }

        if ("GET".equals(method) && "/secure/digest".equals(path)) {
            digest(exchange);
            return;
        }

        // ---- Redirects and compression (Module 11c) -----------------------------------------
        if ("GET".equals(method) && "/redirects/old-users".equals(path)) {
            exchange.getResponseHeaders().set("Location", "/users");
            exchange.sendResponseHeaders(301, -1);
            return;
        }
        Matcher hops = HOPS.matcher(path);
        if ("GET".equals(method) && hops.matches()) {
            int left = Integer.parseInt(hops.group(1));
            if (left == 0) {
                writeJson(exchange, 200, "{\"arrived\":true}");
            } else {
                exchange.getResponseHeaders().set("Location", "/redirects/hops/" + (left - 1));
                exchange.sendResponseHeaders(302, -1);
            }
            return;
        }
        if ("GET".equals(method) && "/compressed/users".equals(path)) {
            compressed(exchange);
            return;
        }

        if ("GET".equals(method) && "/debug/headers".equals(path)) {
            // Lets tests check which headers a client really sent (used by the filter example).
            String correlationId = exchange.getRequestHeaders().getFirst("X-Correlation-Id");
            writeJson(exchange, 200, "{\"correlationId\":\"" + (correlationId == null ? "" : correlationId) + "\"}");
            return;
        }

        // ---- Cookies, forms, errors, uploads and mapping ------------------------------------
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
        if ("POST".equals(method) && "/forms/login".equals(path)) {
            String form = readBody(exchange);
            writeJson(exchange, 200, "{\"username\":\"" + queryValue(form, "username") + "\",\"loggedIn\":true}");
            return;
        }
        if ("GET".equals(method) && "/errors/validation".equals(path)) {
            writeJson(exchange, 422, "{\"error\":{\"code\":\"VALIDATION_ERROR\",\"message\":\"email is required\"}}");
            return;
        }
        if ("POST".equals(method) && "/upload".equals(path)) {
            String contentType = String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type"));
            boolean multipart = contentType.startsWith("multipart/form-data");
            writeJson(exchange, multipart ? 201 : 415,
                    multipart ? "{\"uploaded\":true,\"fileName\":\"sample.txt\"}" : "{\"error\":\"UNSUPPORTED_MEDIA_TYPE\"}");
            return;
        }
        if ("POST".equals(method) && "/profiles".equals(path)) {
            writeJson(exchange, 201, "{\"id\":\"42\",\"name\":\"Interview User\",\"address\":{\"line1\":\"42 API Street\",\"city\":\"Chennai\",\"country\":\"India\"},\"roles\":[\"reader\",\"tester\"]}");
            return;
        }
        if ("POST".equals(method) && "/echo".equals(path)) {
            // Returns exactly what the client sent, so payload examples can assert on it.
            writeJson(exchange, 200, readBody(exchange));
            return;
        }

        writeJson(exchange, 404, "{\"error\":\"ROUTE_NOT_FOUND\"}");
    }

    /** Digest (RFC 7616, MD5, qop=auth): a fresh nonce on each 401, checked on the retry. */
    private void digest(HttpExchange exchange) throws IOException {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header != null && header.startsWith("Digest ") && digestMatches(header.substring(7), exchange.getRequestMethod())) {
            writeJson(exchange, 200, "{\"authenticated\":true,\"scheme\":\"digest\"}");
            return;
        }
        String nonce = UUID.randomUUID().toString().replace("-", "");
        digestNonces.add(nonce);
        exchange.getResponseHeaders().set("WWW-Authenticate",
                "Digest realm=\"" + DIGEST_REALM + "\", qop=\"auth\", algorithm=MD5, nonce=\"" + nonce + "\"");
        writeJson(exchange, 401, "{\"error\":\"UNAUTHORIZED\"}");
    }

    private boolean digestMatches(String header, String method) {
        Map<String, String> parts = new LinkedHashMap<>();
        Matcher part = DIGEST_PART.matcher(header);
        while (part.find()) {
            parts.put(part.group(1), part.group(2) != null ? part.group(2) : part.group(3));
        }
        if (!DIGEST_USER.equals(parts.get("username")) || !digestNonces.contains(parts.get("nonce"))) {
            return false;
        }
        String ha1 = md5(DIGEST_USER + ":" + DIGEST_REALM + ":" + DIGEST_PASSWORD);
        String ha2 = md5(method + ":" + parts.get("uri"));
        String expected = parts.containsKey("qop")
                ? md5(ha1 + ":" + parts.get("nonce") + ":" + parts.get("nc") + ":" + parts.get("cnonce") + ":" + parts.get("qop") + ":" + ha2)
                : md5(ha1 + ":" + parts.get("nonce") + ":" + ha2);
        return expected.equals(parts.get("response"));
    }

    private static String md5(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The users list, gzip-compressed when the client accepts gzip. */
    private static void compressed(HttpExchange exchange) throws IOException {
        byte[] json = "{\"compressed\":true,\"total\":3,\"names\":[\"Ada Lovelace\",\"Interview User\",\"Grace Hopper\"]}"
                .getBytes(StandardCharsets.UTF_8);
        String accepts = String.valueOf(exchange.getRequestHeaders().getFirst("Accept-Encoding"));
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Vary", "Accept-Encoding");
        byte[] body = json;
        if (accepts.contains("gzip")) {
            ByteArrayOutputStream zipped = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(zipped)) {
                gzip.write(json);
            }
            body = zipped.toByteArray();
            exchange.getResponseHeaders().set("Content-Encoding", "gzip");
            exchange.getResponseHeaders().set("X-Uncompressed-Length", String.valueOf(json.length));
        }
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream responseBody = exchange.getResponseBody()) {
            responseBody.write(body);
        }
    }

    private static void authorize(HttpExchange exchange, String expectedAuthorization) throws IOException {
        if (expectedAuthorization.equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
            writeJson(exchange, 200, "{\"authenticated\":true}");
        } else {
            writeJson(exchange, 401, "{\"error\":\"UNAUTHORIZED\"}");
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream body = exchange.getRequestBody()) {
            return new String(body.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String rawQuery(HttpExchange exchange) {
        String query = exchange.getRequestURI().getRawQuery();
        return query == null ? "" : query;
    }

    /** Reads one value from a query string or an application/x-www-form-urlencoded body. */
    private static String queryValue(String encodedPairs, String name) {
        for (String pair : encodedPairs.split("&")) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2 && name.equals(URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8))) {
                return URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
            }
        }
        return "";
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
        if ("HEAD".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Content-Length", String.valueOf(bytes.length));
            exchange.sendResponseHeaders(status, -1);
            return;
        }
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
