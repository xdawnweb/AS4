import 'package:as4_dart_libraries/as4_dart_libraries.dart';

abstract interface class As4GameApplication {
  void initialize();
  void update(double fixedDeltaSeconds);
  void render(double interpolationAlpha);
  void shutdown();
}

enum GameFrameworkState { created, running, failed, stopped }

final class GameFramework {
  GameFramework(
    this.application, {
    required double stepSeconds,
    required double maxFrameSeconds,
    required int maxUpdatesPerFrame,
  }) : _loop = FixedStepGameLoop(
          stepSeconds: stepSeconds,
          maxFrameSeconds: maxFrameSeconds,
          maxUpdatesPerFrame: maxUpdatesPerFrame,
        );

  final As4GameApplication application;
  final FixedStepGameLoop _loop;
  GameFrameworkState state = GameFrameworkState.created;

  void start() {
    if (state != GameFrameworkState.created) {
      throw StateError('Game framework can only be started once.');
    }
    try {
      application.initialize();
      state = GameFrameworkState.running;
    } on Object {
      state = GameFrameworkState.failed;
      rethrow;
    }
  }

  FrameResult tick(double frameSeconds) {
    if (state != GameFrameworkState.running) {
      throw StateError('Game framework is not running.');
    }
    final result = _loop.advance(frameSeconds, application.update);
    application.render(result.interpolationAlpha);
    return result;
  }

  void stop() {
    if (state == GameFrameworkState.stopped) {
      return;
    }
    if (state != GameFrameworkState.running) {
      throw StateError('Game framework is not running.');
    }
    state = GameFrameworkState.stopped;
    application.shutdown();
  }
}
