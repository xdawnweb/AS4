import 'package:as4_dart_frameworks/as4_dart_frameworks.dart';

void check(bool condition, String label) {
  if (!condition) {
    throw StateError('Failed: $label');
  }
}

void main() {
  final events = <String>[];
  final scene = _TestScene(events);
  final scenes = SceneStack()..push(scene);
  scenes.update(0.1);
  scenes.render(0.5);
  scenes.pop();
  check(events.join(',') == 'enter,update,render,exit', 'scene lifecycle');

  final app = _TestApplication(events);
  final game = GameFramework(
    app,
    stepSeconds: 0.1,
    maxFrameSeconds: 0.5,
    maxUpdatesPerFrame: 5,
  );
  game.start();
  check(game.tick(0.2).updates == 2, 'framework game tick');
  game.stop();
  check(game.state == GameFrameworkState.stopped, 'framework shutdown');
  print('Dart framework tests passed.');
}

final class _TestScene implements As4Scene {
  _TestScene(this.events);
  final List<String> events;
  @override
  void enter() => events.add('enter');
  @override
  void update(double deltaSeconds) => events.add('update');
  @override
  void render(double interpolationAlpha) => events.add('render');
  @override
  void exit() => events.add('exit');
}

final class _TestApplication implements As4GameApplication {
  _TestApplication(this.events);
  final List<String> events;
  @override
  void initialize() => events.add('initialize');
  @override
  void update(double fixedDeltaSeconds) => events.add('step');
  @override
  void render(double interpolationAlpha) => events.add('frame');
  @override
  void shutdown() => events.add('shutdown');
}
