package org.xdawn.as4.color;

public record ColorRgba(double red, double green, double blue, double alpha) {
    public ColorRgba {
        requireChannel(red, "red");
        requireChannel(green, "green");
        requireChannel(blue, "blue");
        requireChannel(alpha, "alpha");
    }

    public int toArgb() {
        int a = (int) Math.round(alpha * 255);
        int r = (int) Math.round(red * 255);
        int g = (int) Math.round(green * 255);
        int b = (int) Math.round(blue * 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void requireChannel(double value, String channel) {
        if (!Double.isFinite(value) || value < 0 || value > 1) {
            throw new IllegalArgumentException(channel + " must be finite and between 0 and 1");
        }
    }
}
