final class FrameResult {
  const FrameResult(this.updates, this.interpolationAlpha, this.droppedSeconds);

  final int updates;
  final double interpolationAlpha;
  final double droppedSeconds;
}

final class FixedStepGameLoop {
  FixedStepGameLoop({
    required this.stepSeconds,
    required this.maxFrameSeconds,
    required this.maxUpdatesPerFrame,
  }) {
    if (!stepSeconds.isFinite ||
        stepSeconds <= 0 ||
        !maxFrameSeconds.isFinite ||
        maxFrameSeconds < stepSeconds ||
        maxUpdatesPerFrame <= 0) {
      throw ArgumentError('Invalid fixed-step loop configuration.');
    }
  }

  final double stepSeconds;
  final double maxFrameSeconds;
  final int maxUpdatesPerFrame;
  double _accumulator = 0;

  FrameResult advance(double frameSeconds, void Function(double) update) {
    if (!frameSeconds.isFinite || frameSeconds < 0) {
      throw ArgumentError.value(frameSeconds, 'frameSeconds');
    }
    final accepted = frameSeconds.clamp(0.0, maxFrameSeconds);
    var dropped = frameSeconds - accepted;
    _accumulator += accepted;
    var updates = 0;
    final tolerance = stepSeconds * 1e-12;
    while (_accumulator >= stepSeconds - tolerance &&
        updates < maxUpdatesPerFrame) {
      update(stepSeconds);
      _accumulator -= stepSeconds;
      if (_accumulator < 0 && _accumulator.abs() <= tolerance) {
        _accumulator = 0;
      }
      updates++;
    }
    if (_accumulator >= stepSeconds) {
      final retained = _accumulator % stepSeconds;
      dropped += _accumulator - retained;
      _accumulator = retained;
    }
    return FrameResult(updates, _accumulator / stepSeconds, dropped);
  }
}
