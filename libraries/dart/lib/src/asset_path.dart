final class AssetPath {
  AssetPath(String path) : value = _normalize(path);

  final String value;

  static String _normalize(String path) {
    if (path.isEmpty ||
        path.startsWith('/') ||
        path.contains(r'\') ||
        path.contains(':')) {
      throw ArgumentError.value(
          path, 'path', 'Expected a relative slash-separated path.');
    }
    final segments = <String>[];
    for (final segment in path.split('/')) {
      if (segment.isEmpty || segment == '.') {
        continue;
      }
      if (segment == '..') {
        throw ArgumentError.value(
            path, 'path', 'Path must not escape the asset root.');
      }
      segments.add(segment);
    }
    if (segments.isEmpty) {
      throw ArgumentError.value(path, 'path', 'Path must contain a segment.');
    }
    return segments.join('/');
  }
}
