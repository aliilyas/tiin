package io.tiin.core;

import java.lang.reflect.RecordComponent;
import java.util.*;

public final class Json {

    private Json() { }

    public static String stringify(Object value) {
        StringBuilder sb = new StringBuilder();
        writeValue(value, sb);
        return sb.toString();
    }

    /**
     * Build a JSON object using varargs:
     * Json.obj("key", value, "another", value2, ...)
     */
    public static String obj(Object... keyValues) {
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException(
                    "obj() requires an even number of arguments: key, value, key, value..."
            );
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(keyValues[i].toString(), keyValues[i + 1]);
        }
        return stringify(map);
    }

    /**
     * Build a JSON array:
     * Json.arr(1, "two", 3)
     */
    public static String arr(Object... values) {
        return stringify(Arrays.asList(values));
    }

    private static void writeValue(Object value, StringBuilder sb) {
        if (value == null) {
            sb.append("null");
        }
        else if (value instanceof String s) {
            writeString(s, sb);
        }
        else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value.toString());
        }
        else if (value instanceof Map<?,?> map) {
            writeObject(map, sb);
        }
        else if (value instanceof List<?> list) {
            writeArray(list, sb);
        }
        else if (value.getClass().isArray()) {
            writeArray(Arrays.asList((Object[]) value), sb);
        }
        else if (value.getClass().isRecord()) {
            writeRecord(value, sb);
        }
        else {
            writePojo(value, sb);
        }
    }

    private static void writeString(String s, StringBuilder sb) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 32) {
                        sb.append(String.format("\\u%04x", (int)c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    private static void writeObject(Map<?,?> map, StringBuilder sb) {
        sb.append('{');
        boolean first = true;
        for (var entry : map.entrySet()) {
            if (!first) sb.append(',');
            first = false;

            writeString(entry.getKey().toString(), sb);
            sb.append(':');
            writeValue(entry.getValue(), sb);
        }
        sb.append('}');
    }

    private static void writeArray(List<?> list, StringBuilder sb) {
        sb.append('[');
        boolean first = true;
        for (Object val : list) {
            if (!first) sb.append(',');
            first = false;
            writeValue(val, sb);
        }
        sb.append(']');
    }

    private static void writeRecord(Object rec, StringBuilder sb) {
        sb.append('{');
        boolean first = true;

        for (RecordComponent rc : rec.getClass().getRecordComponents()) {
            if (!first) sb.append(',');
            first = false;

            writeString(rc.getName(), sb);
            sb.append(':');

            try {
                Object val = rc.getAccessor().invoke(rec);
                writeValue(val, sb);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        sb.append('}');
    }

    private static void writePojo(Object pojo, StringBuilder sb) {
        sb.append('{');
        boolean first = true;

        for (var field : pojo.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            try {
                Object value = field.get(pojo);

                if (!first) sb.append(',');
                first = false;

                writeString(field.getName(), sb);
                sb.append(':');
                writeValue(value, sb);

            } catch (Exception ignored) { }
        }

        sb.append('}');
    }
}
