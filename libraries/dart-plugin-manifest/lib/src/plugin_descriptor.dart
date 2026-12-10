import 'dart:convert';

final _pluginIdPattern = RegExp(r'^[a-z][a-z0-9]*(?:[.-][a-z0-9]+)+$');
final _versionPattern = RegExp(r'^\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?$');

/// Optional host-side metadata for discovering Dart-authored IDE plugins.
///
/// This describes plugins only; it does not load Dart into AS4 or the runtime.
class PluginDescriptor {
  PluginDescriptor({
    required this.id,
    required this.version,
    required this.entrypoint,
    required this.as4Api,
  }) {
    if (!_pluginIdPattern.hasMatch(id)) {
      throw FormatException('Plugin id is not a valid reverse-DNS-style identifier.');
    }
    if (!_versionPattern.hasMatch(version)) {
      throw FormatException('Plugin version must use a semantic version.');
    }
    _validateRelativePath(entrypoint);
    if (!_versionPattern.hasMatch(as4Api)) {
      throw FormatException('AS4 API version must use a semantic version.');
    }
  }

  final String id;
  final String version;
  final String entrypoint;
  final String as4Api;

  static PluginDescriptor fromJson(String source) {
    final decoded = jsonDecode(source);
    if (decoded is! Map<String, dynamic>) {
      throw const FormatException('Plugin descriptor must be a JSON object.');
    }
    return PluginDescriptor(
      id: _requiredString(decoded, 'id'),
      version: _requiredString(decoded, 'version'),
      entrypoint: _requiredString(decoded, 'entrypoint'),
      as4Api: _requiredString(decoded, 'as4Api'),
    );
  }

  Map<String, String> toJson() => {
        'id': id,
        'version': version,
        'entrypoint': entrypoint,
        'as4Api': as4Api,
      };

  static String _requiredString(Map<String, dynamic> value, String key) {
    final field = value[key];
    if (field is! String || field.isEmpty) {
      throw FormatException('Plugin descriptor field "$key" must be a non-empty string.');
    }
    return field;
  }

  static void _validateRelativePath(String value) {
    if (value.isEmpty ||
        value.startsWith('/') ||
        value.contains(r'\') ||
        value.contains(':') ||
        value.split('/').any((part) => part.isEmpty || part == '.' || part == '..')) {
      throw const FormatException('Plugin entrypoint must be a safe relative POSIX path.');
    }
  }
}
