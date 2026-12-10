package as4.game;

class FrameResult {
    public final updates:Int;
    public final interpolationAlpha:Float;
    public final droppedSeconds:Float;

    public function new(updates:Int, interpolationAlpha:Float, droppedSeconds:Float) {
        this.updates = updates;
        this.interpolationAlpha = interpolationAlpha;
        this.droppedSeconds = droppedSeconds;
    }
}
