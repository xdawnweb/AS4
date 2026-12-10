final class TimelineTrack {
  TimelineTrack(this.startValue, this.endValue, this.durationSeconds) {
    if (!startValue.isFinite ||
        !endValue.isFinite ||
        !durationSeconds.isFinite ||
        durationSeconds <= 0) {
      throw ArgumentError(
          'Timeline values must be finite and duration positive.');
    }
  }

  final double startValue;
  final double endValue;
  final double durationSeconds;

  double valueAt(double timeSeconds) {
    if (!timeSeconds.isFinite) {
      throw ArgumentError.value(timeSeconds, 'timeSeconds');
    }
    final progress = (timeSeconds / durationSeconds).clamp(0.0, 1.0);
    final eased = progress * progress * (3 - 2 * progress);
    return startValue + (endValue - startValue) * eased;
  }
}
