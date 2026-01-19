package com.people.cli.data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class JsonParser {
    private final String input;
    private int index;

    private JsonParser(String input) {
        this.input = input;
    }

    public static Object parse(String input) {
        JsonParser parser = new JsonParser(input);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isAtEnd()) {
            throw new IllegalArgumentException("Unexpected trailing JSON content");
        }
        return value;
    }

    private Object parseValue() {
        skipWhitespace();
        if (isAtEnd()) {
            throw new IllegalArgumentException("Unexpected end of JSON");
        }
        char ch = peek();
        if (ch == '"') {
            return parseString();
        }
        if (ch == '{') {
            return parseObject();
        }
        if (ch == '[') {
            return parseArray();
        }
        if (ch == 't' || ch == 'f') {
            return parseBoolean();
        }
        if (ch == 'n') {
            return parseNull();
        }
        return parseNumber();
    }

    private Map<String, Object> parseObject() {
        expect('{');
        Map<String, Object> obj = new HashMap<>();
        skipWhitespace();
        if (peek() == '}') {
            index++;
            return obj;
        }
        while (true) {
            skipWhitespace();
            String key = parseString();
            skipWhitespace();
            expect(':');
            Object value = parseValue();
            obj.put(key, value);
            skipWhitespace();
            char ch = peek();
            if (ch == ',') {
                index++;
                continue;
            }
            if (ch == '}') {
                index++;
                break;
            }
            throw new IllegalArgumentException("Expected ',' or '}' in object");
        }
        return obj;
    }

    private List<Object> parseArray() {
        expect('[');
        List<Object> list = new ArrayList<>();
        skipWhitespace();
        if (peek() == ']') {
            index++;
            return list;
        }
        while (true) {
            Object value = parseValue();
            list.add(value);
            skipWhitespace();
            char ch = peek();
            if (ch == ',') {
                index++;
                continue;
            }
            if (ch == ']') {
                index++;
                break;
            }
            throw new IllegalArgumentException("Expected ',' or ']' in array");
        }
        return list;
    }

    private String parseString() {
        expect('"');
        StringBuilder sb = new StringBuilder();
        while (!isAtEnd()) {
            char ch = next();
            if (ch == '"') {
                return sb.toString();
            }
            if (ch == '\\') {
                if (isAtEnd()) {
                    throw new IllegalArgumentException("Unterminated escape sequence");
                }
                char escaped = next();
                switch (escaped) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> sb.append(parseUnicode());
                    default -> throw new IllegalArgumentException("Invalid escape sequence: \\" + escaped);
                }
            } else {
                sb.append(ch);
            }
        }
        throw new IllegalArgumentException("Unterminated string");
    }

    private char parseUnicode() {
        if (index + 4 > input.length()) {
            throw new IllegalArgumentException("Invalid unicode escape");
        }
        String hex = input.substring(index, index + 4);
        index += 4;
        return (char) Integer.parseInt(hex, 16);
    }

    private Boolean parseBoolean() {
        if (input.startsWith("true", index)) {
            index += 4;
            return Boolean.TRUE;
        }
        if (input.startsWith("false", index)) {
            index += 5;
            return Boolean.FALSE;
        }
        throw new IllegalArgumentException("Invalid boolean value");
    }

    private Object parseNull() {
        if (input.startsWith("null", index)) {
            index += 4;
            return null;
        }
        throw new IllegalArgumentException("Invalid null value");
    }

    private BigDecimal parseNumber() {
        int start = index;
        if (peek() == '-') {
            index++;
        }
        while (!isAtEnd() && Character.isDigit(peek())) {
            index++;
        }
        if (!isAtEnd() && peek() == '.') {
            index++;
            while (!isAtEnd() && Character.isDigit(peek())) {
                index++;
            }
        }
        if (!isAtEnd() && (peek() == 'e' || peek() == 'E')) {
            index++;
            if (!isAtEnd() && (peek() == '+' || peek() == '-')) {
                index++;
            }
            while (!isAtEnd() && Character.isDigit(peek())) {
                index++;
            }
        }
        String value = input.substring(start, index);
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid number: " + value);
        }
    }

    private void skipWhitespace() {
        while (!isAtEnd()) {
            char ch = input.charAt(index);
            if (!Character.isWhitespace(ch)) {
                return;
            }
            index++;
        }
    }

    private void expect(char expected) {
        skipWhitespace();
        if (isAtEnd() || input.charAt(index) != expected) {
            throw new IllegalArgumentException("Expected '" + expected + "'");
        }
        index++;
    }

    private char next() {
        return input.charAt(index++);
    }

    private char peek() {
        return input.charAt(index);
    }

    private boolean isAtEnd() {
        return index >= input.length();
    }
}
