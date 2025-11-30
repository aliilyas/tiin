package io.tiin.core;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public final class Tiin {

    @FunctionalInterface
    public interface RouteHandler {
        void handle(Request req, Response res) throws IOException;
    }

    public static final class Request {
        private final HttpExchange exchange;
        private Map<String, String> queryParams;

        private Request(HttpExchange exchange) {
            this.exchange = exchange;
        }

        public String method() {
            return exchange.getRequestMethod();
        }

        public String path() {
            return exchange.getRequestURI().getPath();
        }

        public Optional<String> queryParam(String name) {
            if (queryParams == null) {
                queryParams = parseQuery(exchange.getRequestURI());
            }
            return Optional.ofNullable(queryParams.get(name));
        }

        public String bodyAsString() throws IOException {
            try (InputStream is = exchange.getRequestBody()) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[1024];
                int read;
                while ((read = is.read(buf)) != -1) {
                    baos.write(buf, 0, read);
                }
                return baos.toString(StandardCharsets.UTF_8.name());
            }
        }

        private static Map<String, String> parseQuery(URI uri) {
            Map<String, String> result = new HashMap<>();
            String query = uri.getRawQuery();
            if (query == null || query.isEmpty()) return result;

            for (String pair : query.split("&")) {
                String[] parts = pair.split("=", 2);
                String key = urlDecode(parts[0]);
                String value = parts.length > 1 ? urlDecode(parts[1]) : "";
                result.put(key, value);
            }
            return result;
        }

        private static String urlDecode(String value) {
            try {
                return URLDecoder.decode(value, StandardCharsets.UTF_8.name());
            } catch (UnsupportedEncodingException e) {
                // UTF-8 is always supported
                return value;
            }
        }
    }

    public static final class Response {
        private final HttpExchange exchange;
        private boolean committed = false;

        private Response(HttpExchange exchange) {
            this.exchange = exchange;
        }

        public boolean isCommitted() {
            return committed;
        }

        public void header(String name, String value) {
            exchange.getResponseHeaders().add(name, value);
        }

        public void text(int status, String body) throws IOException {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            header("Content-Type", "text/plain; charset=utf-8");
            sendBytes(status, bytes);
        }

        public void json(int status, String jsonBody) throws IOException {
            byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
            header("Content-Type", "application/json; charset=utf-8");
            sendBytes(status, bytes);
        }

        private void sendBytes(int status, byte[] bytes) throws IOException {
            if (committed) return;
            committed = true;
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private final HttpServer server;

    private Tiin(int port, Executor executor) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Objects.requireNonNull(executor));
    }

    public static Tiin create(int port) throws IOException {
        return new Tiin(port, Executors.newCachedThreadPool());
    }

    public Tiin any(String path, RouteHandler handler) {
        register(null, path, handler);
        return this;
    }

    public Tiin get(String path, RouteHandler handler) {
        register("GET", path, handler);
        return this;
    }

    public Tiin post(String path, RouteHandler handler) {
        register("POST", path, handler);
        return this;
    }

    public Tiin put(String path, RouteHandler handler) {
        register("PUT", path, handler);
        return this;
    }

    public Tiin delete(String path, RouteHandler handler) {
        register("DELETE", path, handler);
        return this;
    }

    private void register(String method, String path, RouteHandler handler) {
        Objects.requireNonNull(path, "path must not be null");
        Objects.requireNonNull(handler, "handler must not be null");

        server.createContext(path, exchange -> {
            try {
                if (method != null && !method.equalsIgnoreCase(exchange.getRequestMethod())) {
                    sendMethodNotAllowed(exchange, method);
                    return;
                }

                Request req = new Request(exchange);
                Response res = new Response(exchange);

                try {
                    handler.handle(req, res);
                    if (!res.isCommitted()) {
                        // handler forgot to respond
                        res.text(500, "Handler did not send a response");
                    }
                } catch (Exception e) {
                    if (!res.isCommitted()) {
                        res.text(500, "Internal server error");
                    }
                    e.printStackTrace();
                }
            } finally {
                // If handler didn't send, HttpServer will handle closing;
                // we only ensure we don't leak streams.
            }
        });
    }

    private static void sendMethodNotAllowed(HttpExchange exchange, String allowedMethod) throws IOException {
        byte[] bytes = "{\"error\":\"Method not allowed\"}".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Allow", allowedMethod);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(405, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    public Tiin start() {
        server.start();
        System.out.println("Tiin started on port " + server.getAddress().getPort());
        return this;
    }

    public void stop(int delaySeconds) {
        server.stop(delaySeconds);
        System.out.println("Tiin stopped.");
    }

    /**
     * Start and block the main thread until the JVM is killed (Ctrl+C).
     */
    public void startAndBlock() throws InterruptedException {
        start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> stop(0)));
        Thread.currentThread().join();
    }

    public Tiin staticFiles(String urlPrefix, String folderPath) {
        Objects.requireNonNull(urlPrefix);
        Objects.requireNonNull(folderPath);

        // Normalize prefix: "/static" → "/static/"
        if (!urlPrefix.endsWith("/")) urlPrefix = urlPrefix + "/";

        final String finalPrefix = urlPrefix;
        final File baseDir = new File(folderPath);

        server.createContext(finalPrefix, exchange -> {
            try {
                String requestPath = exchange.getRequestURI().getPath();

                // Map URL → file on disk
                String relative = requestPath.substring(finalPrefix.length());
                File file = new File(baseDir, relative).getCanonicalFile();

                // Security: prevent "../../" escaping
                if (!file.getPath().startsWith(baseDir.getCanonicalPath())) {
                    sendError(exchange, 403, "Forbidden");
                    return;
                }

                if (!file.exists() || file.isDirectory()) {
                    sendError(exchange, 404, "Not Found");
                    return;
                }

                // Infer content type
                String contentType = mimeType(file.getName());
                exchange.getResponseHeaders().add("Content-Type", contentType);

                byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }

            } catch (Exception e) {
                sendError(exchange, 500, "Internal Server Error");
                e.printStackTrace();
            }
        });

        return this;
    }

    private static void sendError(HttpExchange exchange, int status, String msg) throws IOException {
        byte[] bytes = msg.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String mimeType(String filename) {
        filename = filename.toLowerCase();
        if (filename.endsWith(".html")) return "text/html";
        if (filename.endsWith(".css")) return "text/css";
        if (filename.endsWith(".js")) return "application/javascript";
        if (filename.endsWith(".json")) return "application/json";
        if (filename.endsWith(".png")) return "image/png";
        if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) return "image/jpeg";
        if (filename.endsWith(".gif")) return "image/gif";
        if (filename.endsWith(".svg")) return "image/svg+xml";
        if (filename.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }
}
