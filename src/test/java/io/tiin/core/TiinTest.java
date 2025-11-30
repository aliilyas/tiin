package io.tiin.core;

import io.tiin.test.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static io.tiin.test.Test.Runner.*;

@SuppressWarnings("unused")
public class TiinTest {

    @Test
    void testServerStartsAndStops() throws Exception {
        Tiin server = Tiin.create(9001);
        server.get("/test", (req, res) -> res.text(200, "OK"));
        server.start();
        
        Thread.sleep(100); // Give server time to start
        
        server.stop(0);
    }

    @Test
    void testGetRequest() throws Exception {
        Tiin server = Tiin.create(9002);
        server.get("/hello", (req, res) -> res.text(200, "Hello World"));
        server.start();

        try {
            String response = httpGet("http://localhost:9002/hello");
            assertEquals("Hello World", response);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void testJsonResponse() throws Exception {
        Tiin server = Tiin.create(9003);
        server.get("/json", (req, res) -> 
            res.json(200, Json.obj("message", "test", "code", 42))
        );
        server.start();

        try {
            String response = httpGet("http://localhost:9003/json");
            assertTrue(response.contains("\"message\":\"test\""));
            assertTrue(response.contains("\"code\":42"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void testQueryParams() throws Exception {
        Tiin server = Tiin.create(9004);
        server.get("/greet", (req, res) -> {
            String name = req.queryParam("name").orElse("stranger");
            res.text(200, "Hello, " + name);
        });
        server.start();

        try {
            String response = httpGet("http://localhost:9004/greet?name=Alice");
            assertEquals("Hello, Alice", response);
            
            String defaultResponse = httpGet("http://localhost:9004/greet");
            assertEquals("Hello, stranger", defaultResponse);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void testPostRequest() throws Exception {
        Tiin server = Tiin.create(9005);
        server.post("/echo", (req, res) -> {
            String body = req.bodyAsString();
            res.text(200, "Received: " + body);
        });
        server.start();

        try {
            String response = httpPost("http://localhost:9005/echo", "test data");
            assertEquals("Received: test data", response);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void testMethodNotAllowed() throws Exception {
        Tiin server = Tiin.create(9006);
        server.get("/only-get", (req, res) -> res.text(200, "OK"));
        server.start();

        try {
            int statusCode = httpPostStatus("http://localhost:9006/only-get", "data");
            assertEquals(405, statusCode);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void testMultipleRoutes() throws Exception {
        Tiin server = Tiin.create(9007);
        server.get("/route1", (req, res) -> res.text(200, "Route 1"));
        server.get("/route2", (req, res) -> res.text(200, "Route 2"));
        server.post("/route3", (req, res) -> res.text(200, "Route 3"));
        server.start();

        try {
            assertEquals("Route 1", httpGet("http://localhost:9007/route1"));
            assertEquals("Route 2", httpGet("http://localhost:9007/route2"));
            assertEquals("Route 3", httpPost("http://localhost:9007/route3", ""));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void testConcurrentRequests() throws Exception {
        Tiin server = Tiin.create(9008);
        server.get("/concurrent", (req, res) -> {
            try {
                Thread.sleep(50); // Simulate some work
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            res.text(200, "Done");
        });
        server.start();

        try {
            int threads = 10;
            CountDownLatch latch = new CountDownLatch(threads);
            
            for (int i = 0; i < threads; i++) {
                new Thread(() -> {
                    try {
                        String response = httpGet("http://localhost:9008/concurrent");
                        assertEquals("Done", response);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    } finally {
                        latch.countDown();
                    }
                }).start();
            }
            
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } finally {
            server.stop(0);
        }
    }

    // Helper methods
    private String httpGet(String urlString) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        return readResponse(conn);
    }

    private String httpPost(String urlString, String body) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
        return readResponse(conn);
    }

    private int httpPostStatus(String urlString, String body) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
        return conn.getResponseCode();
    }

    private String readResponse(HttpURLConnection conn) throws IOException {
        try (InputStream is = conn.getInputStream()) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while ((length = is.read(buffer)) != -1) {
                baos.write(buffer, 0, length);
            }
            return baos.toString(StandardCharsets.UTF_8);
        }
    }
}
