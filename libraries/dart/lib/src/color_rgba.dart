final class ColorRgba {
  ColorRgba(double red, double green, double blue, [double alpha = 1])
      : red = _channel(red),
        green = _channel(green),
        blue = _channel(blue),
        alpha = _channel(alpha);

  final double red;
  final double green;
  final double blue;
  final double alpha;

  int get argb =>
      (_byte(alpha) << 24) |
      (_byte(red) << 16) |
      (_byte(green) << 8) |
      _byte(blue);

  static double _channel(double value) {
    if (!value.isFinite || value < 0 || value > 1) {
      throw ArgumentError.value(
          value, 'channel', 'Must be finite and in [0, 1].');
    }
    return value;
  }

  static int _byte(double value) => (value * 255).round();
}
