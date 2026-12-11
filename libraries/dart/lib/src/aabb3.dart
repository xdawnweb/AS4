import 'mesh_builder.dart';

final class Aabb3 {
  Aabb3(this.minimum, this.maximum) {
    if (minimum.x > maximum.x ||
        minimum.y > maximum.y ||
        minimum.z > maximum.z) {
      throw ArgumentError('Bounds minimum must not exceed maximum.');
    }
  }

  final Vec3 minimum;
  final Vec3 maximum;

  bool contains(Vec3 point) =>
      point.x >= minimum.x &&
      point.x <= maximum.x &&
      point.y >= minimum.y &&
      point.y <= maximum.y &&
      point.z >= minimum.z &&
      point.z <= maximum.z;

  bool intersects(Aabb3 other) =>
      minimum.x <= other.maximum.x &&
      maximum.x >= other.minimum.x &&
      minimum.y <= other.maximum.y &&
      maximum.y >= other.minimum.y &&
      minimum.z <= other.maximum.z &&
      maximum.z >= other.minimum.z;
}
