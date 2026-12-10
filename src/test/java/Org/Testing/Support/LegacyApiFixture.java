package Org.Testing.Support;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Small in-process API used by the original TestNG flow and the Cucumber examples.
 * It removes the former localhost:3000 prerequisite, so the project is repeatable
 * on a developer machine and in CI.
 */
public final class LegacyApiFixture implements AutoCloseable {

    private HttpServer server;

    public synchronized void start() throws IOException {
        if (server != null) {
            return;
        }

        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/friends", this::handleFriends);
        server.start();
    }

    public String baseUrl() {
        if (server == null) {
            throw new IllegalStateException("The local API fixture has not been started.");
        }
        return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
    }

    private void handleFriends(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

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

        writeJson(exchange, 404, "{\"error\":\"Route not found\"}");
    }

    private static void writeJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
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
