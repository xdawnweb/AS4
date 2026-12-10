package as4.game;

class FixedStepGameLoop {
    final stepSeconds:Float;
    final maxFrameSeconds:Float;
    final maxUpdatesPerFrame:Int;
    var accumulator:Float = 0;

    public function new(stepSeconds:Float, maxFrameSeconds:Float, maxUpdatesPerFrame:Int) {
        if (!Math.isFinite(stepSeconds) || stepSeconds <= 0) {
            throw new haxe.Exception("Step duration must be finite and positive.");
        }
        if (!Math.isFinite(maxFrameSeconds) || maxFrameSeconds < stepSeconds) {
            throw new haxe.Exception("Maximum frame duration must be finite and at least one step.");
        }
        if (maxUpdatesPerFrame <= 0) {
            throw new haxe.Exception("Maximum updates per frame must be positive.");
        }
        this.stepSeconds = stepSeconds;
        this.maxFrameSeconds = maxFrameSeconds;
        this.maxUpdatesPerFrame = maxUpdatesPerFrame;
    }

    public function advance(frameSeconds:Float, update:Float->Void):FrameResult {
        if (!Math.isFinite(frameSeconds) || frameSeconds < 0) {
            throw new haxe.Exception("Frame duration must be finite and non-negative.");
        }
        if (update == null) {
            throw new haxe.Exception("Update callback must not be null.");
        }

        var acceptedFrameSeconds = Math.min(frameSeconds, maxFrameSeconds);
        var droppedSeconds = frameSeconds - acceptedFrameSeconds;
        accumulator += acceptedFrameSeconds;
        var updates = 0;
        var stepTolerance = stepSeconds * 1e-12;
        while (accumulator >= stepSeconds - stepTolerance && updates < maxUpdatesPerFrame) {
            update(stepSeconds);
            accumulator -= stepSeconds;
            if (accumulator < 0 && Math.abs(accumulator) <= stepTolerance) {
                accumulator = 0;
            }
            updates++;
        }
        if (accumulator >= stepSeconds) {
            var retained = accumulator % stepSeconds;
            droppedSeconds += accumulator - retained;
            accumulator = retained;
        }
        return new FrameResult(updates, accumulator / stepSeconds, droppedSeconds);
    }
}
