package as4.animation;

class Tween {
    public final from:Float;
    public final to:Float;
    public final durationSeconds:Float;
    public final easing:Easing;

    public function new(from:Float, to:Float, durationSeconds:Float, easing:Easing = Easing.LINEAR) {
        if (!Math.isFinite(from) || !Math.isFinite(to)) {
            throw new haxe.Exception("Tween endpoints must be finite.");
        }
        if (!Math.isFinite(durationSeconds) || durationSeconds <= 0) {
            throw new haxe.Exception("Tween duration must be finite and positive.");
        }
        this.from = from;
        this.to = to;
        this.durationSeconds = durationSeconds;
        this.easing = easing;
    }

    public function valueAt(elapsedSeconds:Float):Float {
        if (!Math.isFinite(elapsedSeconds)) {
            throw new haxe.Exception("Elapsed time must be finite.");
        }
        var progress = Math.max(0, Math.min(1, elapsedSeconds / durationSeconds));
        return from + (to - from) * easing.apply(progress);
    }
}
