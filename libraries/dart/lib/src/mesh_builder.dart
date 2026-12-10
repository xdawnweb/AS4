final class Vec3 {
  Vec3(this.x, this.y, this.z) {
    if (!x.isFinite || !y.isFinite || !z.isFinite) {
      throw ArgumentError('Vector components must be finite.');
    }
  }

  final double x;
  final double y;
  final double z;
}

final class TriangleMesh {
  TriangleMesh(List<Vec3> vertices, List<int> indices)
      : vertices = List.unmodifiable(vertices),
        indices = List.unmodifiable(indices) {
    if (indices.length % 3 != 0 ||
        indices.any((index) => index < 0 || index >= vertices.length)) {
      throw ArgumentError('Mesh indices must be valid triangles.');
    }
  }

  final List<Vec3> vertices;
  final List<int> indices;
  int get triangleCount => indices.length ~/ 3;
}

final class MeshBuilder {
  final List<Vec3> _vertices = [];
  final List<int> _indices = [];

  int addVertex(Vec3 vertex) {
    _vertices.add(vertex);
    return _vertices.length - 1;
  }

  void addTriangle(int first, int second, int third) {
    for (final index in [first, second, third]) {
      if (index < 0 || index >= _vertices.length) {
        throw RangeError.index(index, _vertices, 'vertex');
      }
    }
    _indices.addAll([first, second, third]);
  }

  TriangleMesh build() => TriangleMesh(_vertices, _indices);
}
