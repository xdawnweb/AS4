import 'dart:math' as math;

final class Vec2 {
  Vec2(this.x, this.y) {
    if (!x.isFinite || !y.isFinite) {
      throw ArgumentError('Vector components must be finite.');
    }
  }

  final double x;
  final double y;

  Vec2 operator +(Vec2 other) => Vec2(x + other.x, y + other.y);
  Vec2 operator -(Vec2 other) => Vec2(x - other.x, y - other.y);
  Vec2 scale(double factor) => Vec2(x * factor, y * factor);
  double dot(Vec2 other) => x * other.x + y * other.y;
  double get length => math.sqrt(dot(this));

  Vec2 normalized() {
    final magnitude = length;
    if (magnitude == 0) {
      throw StateError('Cannot normalize a zero vector.');
    }
    return scale(1 / magnitude);
  }
}
