import 'dart:convert';

import 'package:as4_dart_plugin_manifest/as4_dart_plugin_manifest.dart';

void check(bool condition, String message) {
  if (!condition) {
    throw StateError(message);
  }
}

void expectFormatException(void Function() action, String message) {
  try {
    action();
  } on FormatException {
    return;
  }
  throw StateError(message);
}

void main() {
  final descriptor = PluginDescriptor.fromJson('''
    {"id":"org.xdawn.tools.formatter","version":"1.2.0","entrypoint":"bin/plugin.dart","as4Api":"0.1.0"}
  ''');
  check(descriptor.id == 'org.xdawn.tools.formatter', 'parses plugin metadata');
  check(PluginDescriptor.fromJson(jsonEncode(descriptor.toJson())).id == descriptor.id,
      'retains descriptor fields');

  expectFormatException(
      () => PluginDescriptor(
          id: 'org.example.bad',
          version: '1.0.0',
          entrypoint: '../escape.dart',
          as4Api: '0.1.0'),
      'rejects path traversal');
  expectFormatException(
      () => PluginDescriptor(
          id: 'org.example.bad',
          version: 'not-a-version',
          entrypoint: 'bin/plugin.dart',
          as4Api: '0.1.0'),
      'rejects invalid version');
  print('Dart plugin-manifest tests passed.');
}
