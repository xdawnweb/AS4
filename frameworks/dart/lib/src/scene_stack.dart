abstract interface class As4Scene {
  void enter();
  void update(double deltaSeconds);
  void render(double interpolationAlpha);
  void exit();
}

final class SceneStack {
  final List<As4Scene> _scenes = [];

  int get length => _scenes.length;
  As4Scene? get current => _scenes.isEmpty ? null : _scenes.last;

  void push(As4Scene scene) {
    _scenes.add(scene);
    scene.enter();
  }

  As4Scene pop() {
    if (_scenes.isEmpty) {
      throw StateError('Cannot pop an empty scene stack.');
    }
    final scene = _scenes.removeLast();
    scene.exit();
    return scene;
  }

  void update(double deltaSeconds) => current?.update(deltaSeconds);
  void render(double interpolationAlpha) => current?.render(interpolationAlpha);
}
