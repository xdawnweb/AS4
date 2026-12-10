package org.xdawn.as4.assets;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

public record AssetKey(String value) {
    public AssetKey {
        Objects.requireNonNull(value, "value");
        if (value.isBlank() || value.startsWith("/") || value.contains("\\") || value.contains(":")) {
            throw new IllegalArgumentException("Asset key must be a non-empty relative slash-separated path");
        }
        Deque<String> segments = new ArrayDeque<>();
        for (String segment : value.split("/")) {
            if (segment.isEmpty() || segment.equals(".")) {
                continue;
            }
            if (segment.equals("..")) {
                throw new IllegalArgumentException("Asset key must not escape its asset root");
            }
            segments.addLast(segment);
        }
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("Asset key must contain a path segment");
        }
        value = String.join("/", segments);
    }
}
