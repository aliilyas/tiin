# Tiin

A tiny, zero-dependency web server for Java 21+. The entire framework is just **~20KB** of compiled code with no external libraries. 

## Quick Start

```java
import io.tiin.core.Json;
import io.tiin.core.Tiin;

public class Main {
    public static void main(String[] args) throws Exception {
        Tiin.create(8080)
            .get("/hello", (req, res) ->
                res.json(200, Json.obj(
                    "message", "Hello from Tiin",
                    "version", "1.0"
                ))
            )
            .startAndBlock();
    }
}
```

Visit `http://localhost:8080/hello` to see your API in action.

## Installation

### Maven

```xml
<dependency>
    <groupId>io.tiin</groupId>
    <artifactId>webserver</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### Requirements

- Java 21 or higher
- Maven 3.6+ (for building)

## API Reference

### Creating a Server

```java
Tiin server = Tiin.create(8080);  // Create server on port 8080
server.start();                    // Start in background
// or
server.startAndBlock();            // Start and block main thread
```

### Routing

Define routes with HTTP method handlers:

```java
Tiin.create(8080)
    .get("/users", (req, res) -> { /* ... */ })
    .post("/users", (req, res) -> { /* ... */ })
    .put("/users/:id", (req, res) -> { /* ... */ })
    .delete("/users/:id", (req, res) -> { /* ... */ })
    .any("/ping", (req, res) -> { /* ... */ })  // Match any method
    .start();
```

### Request API

```java
.get("/greet", (req, res) -> {
    // Get HTTP method
    String method = req.method();  // "GET"
    
    // Get path
    String path = req.path();  // "/greet"
    
    // Get query parameters
    String name = req.queryParam("name").orElse("stranger");
    
    // Read request body
    String body = req.bodyAsString();
    
    res.text(200, "Hello, " + name);
})
```

### Response API

```java
// Send JSON response
res.json(200, Json.obj("status", "success"));

// Send plain text
res.text(200, "Hello World");

// Set custom headers
res.header("X-Custom-Header", "value");
res.json(200, myData);
```

### JSON Serialization

The `Json` utility provides simple JSON generation:

```java
// Create JSON objects
String json = Json.obj(
    "name", "Alice",
    "age", 25,
    "active", true
);
// {"name":"Alice","age":25,"active":true}

// Create JSON arrays
String arr = Json.arr(1, 2, 3);
// [1,2,3]

// Stringify any Java object
Map<String, Object> data = Map.of("key", "value");
String json = Json.stringify(data);

// Works with Records
record User(String name, int age) {}
User user = new User("Bob", 30);
String json = Json.stringify(user);
// {"name":"Bob","age":30}
```

### Static Files

Serve static files from a directory:

```java
Tiin.create(8080)
    .staticFiles("/", "src/test/resources/public")
    .start();
```

Files in `public/` are served at the root. For example:
- `public/index.html` → `http://localhost:8080/index.html`
- `public/css/style.css` → `http://localhost:8080/css/style.css`

### Query Parameters

```java
.get("/search", (req, res) -> {
    String query = req.queryParam("q").orElse("");
    int page = req.queryParam("page")
        .map(Integer::parseInt)
        .orElse(1);
    
    res.json(200, Json.obj("query", query, "page", page));
})
```

Request: `GET /search?q=java&page=2`

### POST Requests

```java
.post("/echo", (req, res) -> {
    String body = req.bodyAsString();
    res.json(200, Json.obj(
        "received", body,
        "length", body.length()
    ));
})
```

## Running the Example

```bash
# Compile the project
mvn clean compile test-compile

# Run the example server
java -cp target/classes:target/test-classes io.tiin.examples.TiinExampleMain

# Run with optimized memory settings (reduces footprint to ~45MB)
java -Xms8m -Xmx32m -XX:+UseSerialGC -XX:MaxMetaspaceSize=32m \
  -cp target/classes:target/test-classes io.tiin.examples.TiinExampleMain
```

The example server runs on port 8080 with the following endpoints:

- `GET /hello` - Simple JSON greeting
- `GET /greet?name=YourName` - Personalized greeting
- `POST /echo` - Echo back the request body
- `GET /` - Serves static files from `src/test/resources/public`

## Running Tests

Tiin includes a custom lightweight test framework:

```bash
# Compile and run all tests
mvn test-compile && java -cp target/classes:target/test-classes io.tiin.test.TestRunner
```

Tests include:
- **JsonTest** - JSON serialization tests (23 tests)
- **TiinTest** - HTTP server functionality tests (8 tests)

## Project Structure

```
src/
├── main/java/io/tiin/core/
│   ├── Tiin.java          # Core web server
│   └── Json.java          # JSON utilities
└── test/java/io/tiin/
    ├── core/
    │   ├── JsonTest.java  # JSON tests
    │   └── TiinTest.java  # Server tests
    ├── test/
    │   ├── Test.java      # Custom test framework
    │   └── TestRunner.java
    └── examples/
        └── TiinExampleMain.java  # Example application
```

## Design Philosophy

Tiin is designed to be:

1. **Tiny** - Small codebase (~500 lines), easy to understand
2. **Zero Dependencies** - Uses only JDK classes
3. **Modern** - Leverages Java 21 features (Records, Text Blocks, Pattern Matching)
4. **Practical** - Covers common web development needs
5. **Educational** - Simple enough to learn from the source

## Performance

Tiin uses a cached thread pool executor for concurrent request handling. While not designed for extreme scale, it handles typical web application workloads efficiently.

**Memory optimization tips:**
- Use `-Xms8m -Xmx32m` to limit heap size
- Use `-XX:+UseSerialGC` for lower memory overhead
- Use `-XX:MaxMetaspaceSize=32m` to limit metaspace
- With these settings, footprint can be reduced to ~45-50MB

**Note:** The 50MB baseline includes JVM overhead (~30-35MB) which is unavoidable in Java applications. The framework itself only uses ~20KB.

## Limitations

- No routing parameters (e.g., `/users/:id`) - paths are exact matches
- No middleware/filter chain
- No template engine
- No form/multipart parsing
- Basic content-type detection for static files

For production applications with complex requirements, consider frameworks like Spring Boot or Javalin.

## License

MIT License - see LICENSE file for details

## Contributing

Contributions are welcome! This is a learning project, so keep changes simple and well-documented.

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

---

**Built with ❤️ using Java 21**

