package io.tiin.examples;

import io.tiin.core.Json;
import io.tiin.core.Tiin;

public class TiinExampleMain {

    public static void main(String[] args) throws Exception {

        Tiin.create(8080)
                .get("/hello", (req, res) ->
                        res.json(200, Json.obj(
                                "message", "Hello from Tiin",
                                "version", "1.0"
                        ))
                )
                .get("/greet", (req, res) -> {
                    String name = req.queryParam("name").orElse("stranger");
                    res.json(200, Json.obj(
                            "greeting", "Hello, " + name + "!",
                            "timestamp", System.currentTimeMillis()
                    ));
                })
                .post("/echo", (req, res) -> {
                    String body = req.bodyAsString();
                    res.json(200, Json.obj(
                            "received", body,
                            "length", body.length()
                    ));
                })
                .staticFiles("/", "src/test/resources/public")
                .startAndBlock();
    }
}
