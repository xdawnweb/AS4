package as4.animation;

class TimelineTrack {
    final startValue:Float;
    final endValue:Float;
    final durationSeconds:Float;
    final easing:Easing;

    public function new(startValue:Float, endValue:Float, durationSeconds:Float, easing:Easing = Easing.LINEAR) {
        if (!Math.isFinite(startValue) || !Math.isFinite(endValue) ||
            !Math.isFinite(durationSeconds) || durationSeconds <= 0) {
            throw new haxe.Exception("Timeline values must be finite and duration must be positive.");
        }
        this.startValue = startValue;
        this.endValue = endValue;
        this.durationSeconds = durationSeconds;
        this.easing = easing;
    }

    public function valueAt(timeSeconds:Float):Float {
        if (!Math.isFinite(timeSeconds)) {
            throw new haxe.Exception("Timeline time must be finite.");
        }
        var progress = Math.max(0, Math.min(1, timeSeconds / durationSeconds));
        return startValue + (endValue - startValue) * easing.apply(progress);
    }
}
