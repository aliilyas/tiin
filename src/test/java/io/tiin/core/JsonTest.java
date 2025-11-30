package io.tiin.core;

import io.tiin.test.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.tiin.test.Test.Runner.*;

@SuppressWarnings("unused")
public class JsonTest {

    @Test
    void testStringify_null() {
        String result = Json.stringify(null);
        assertEquals("null", result);
    }

    @Test
    void testStringify_string() {
        String result = Json.stringify("hello");
        assertEquals("""
            "hello"\
            """, result);
        
        String empty = Json.stringify("");
        assertEquals("""
            ""\
            """, empty);
    }

    @Test
    void testStringify_stringWithEscapes() {
        String newline = Json.stringify("hello\nworld");
        assertTrue(newline.contains("\\n"));
        
        String quotes = Json.stringify("quote: \"test\"");
        assertTrue(quotes.contains("\\\""));
        
        String backslash = Json.stringify("backslash: \\");
        assertTrue(backslash.contains("\\\\"));
    }

    @Test
    void testStringify_numbers() {
        assertEquals("42", Json.stringify(42));
        assertEquals("3.14", Json.stringify(3.14));
        assertEquals("-100", Json.stringify(-100));
        assertEquals("0", Json.stringify(0));
    }

    @Test
    void testStringify_boolean() {
        assertEquals("true", Json.stringify(true));
        assertEquals("false", Json.stringify(false));
    }

    @Test
    void testStringify_map() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", "John");
        map.put("age", 30);
        map.put("active", true);
        
        String result = Json.stringify(map);
        String expected = """
            {"name":"John","age":30,"active":true}\
            """;
        assertEquals(expected, result);
    }

    @Test
    void testStringify_emptyMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        String result = Json.stringify(map);
        assertEquals("{}", result);
    }

    @Test
    void testStringify_nestedMap() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("city", "NYC");
        
        Map<String, Object> outer = new LinkedHashMap<>();
        outer.put("person", "Jane");
        outer.put("location", inner);
        
        String result = Json.stringify(outer);
        String expected = """
            {"person":"Jane","location":{"city":"NYC"}}\
            """;
        assertEquals(expected, result);
    }

    @Test
    void testStringify_list() {
        List<Object> list = Arrays.asList(1, "two", 3.0, true, null);
        String result = Json.stringify(list);
        String expected = """
            [1,"two",3.0,true,null]\
            """;
        assertEquals(expected, result);
    }

    @Test
    void testStringify_emptyList() {
        String result = Json.stringify(List.of());
        assertEquals("[]", result);
    }

    @Test
    void testStringify_array() {
        Object[] array = {1, 2, 3};
        String result = Json.stringify(array);
        assertEquals("[1,2,3]", result);
    }

    @Test
    void testObj_simple() {
        String result = Json.obj("name", "Alice", "age", 25);
        String expected = """
            {"name":"Alice","age":25}\
            """;
        assertEquals(expected, result);
    }

    @Test
    void testObj_emptyObject() {
        String result = Json.obj();
        assertEquals("{}", result);
    }

    @Test
    void testObj_withNull() {
        String result = Json.obj("key", null);
        assertEquals("""
            {"key":null}\
            """, result);
    }

    @Test
    void testObj_withNestedObjects() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("name", "Bob");
        inner.put("id", 123);
        
        String result = Json.obj("user", inner, "active", true);
        assertTrue(result.contains("\"user\""));
        assertTrue(result.contains("\"name\":\"Bob\""));
        assertTrue(result.contains("\"id\":123"));
        assertTrue(result.contains("\"active\":true"));
    }

    @Test
    void testObj_oddNumberOfArguments() {
        assertThrows(IllegalArgumentException.class, () -> 
            Json.obj("key1", "value1", "key2")
        );
    }

    @Test
    void testArr_simple() {
        String result = Json.arr(1, 2, 3);
        assertEquals("[1,2,3]", result);
    }

    @Test
    void testArr_mixed() {
        String result = Json.arr("hello", 42, true, null);
        String expected = """
            ["hello",42,true,null]\
            """;
        assertEquals(expected, result);
    }

    @Test
    void testArr_empty() {
        String result = Json.arr();
        assertEquals("[]", result);
    }

    @Test
    void testArr_nested() {
        String result = Json.arr(1, Arrays.asList(2, 3), 4);
        assertEquals("[1,[2,3],4]", result);
    }

    @Test
    void testStringify_record() {
        record Person(String name, int age) {}
        Person person = new Person("Charlie", 30);
        
        String result = Json.stringify(person);
        assertTrue(result.contains("\"name\":\"Charlie\""));
        assertTrue(result.contains("\"age\":30"));
    }

    @Test
    void testStringify_complexStructure() {
        Map<String, Object> user1 = new LinkedHashMap<>();
        user1.put("name", "Alice");
        user1.put("admin", true);
        
        Map<String, Object> user2 = new LinkedHashMap<>();
        user2.put("name", "Bob");
        user2.put("admin", false);
        
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("users", Arrays.asList(user1, user2));
        data.put("count", 2);
        
        String result = Json.stringify(data);
        assertTrue(result.contains("\"users\""));
        assertTrue(result.contains("\"count\":2"));
        assertTrue(result.contains("\"Alice\""));
        assertTrue(result.contains("\"Bob\""));
    }

    @Test
    void testStringify_pojo() {
        class SimplePojo {
            @SuppressWarnings("unused")
            private final String name = "Test";
            @SuppressWarnings("unused")
            private final int value = 42;
        }
        
        SimplePojo pojo = new SimplePojo();
        String result = Json.stringify(pojo);
        assertTrue(result.contains("\"name\":\"Test\""));
        assertTrue(result.contains("\"value\":42"));
    }
}
