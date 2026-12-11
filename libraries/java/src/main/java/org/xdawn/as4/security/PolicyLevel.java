package org.xdawn.as4.security;

import java.util.Locale;

public enum PolicyLevel {
    BASIC,
    ELEVATED,
    STRICT;

    public static PolicyLevel parse(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Security level is required");
        }
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Security level must be basic, elevated, or strict", exception);
        }
    }

    public String formatName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
