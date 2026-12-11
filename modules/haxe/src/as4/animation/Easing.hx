package as4.animation;

enum abstract Easing(String) from String to String {
    var LINEAR = "linear";
    var EASE_IN_CUBIC = "easeInCubic";
    var EASE_OUT_CUBIC = "easeOutCubic";
    var EASE_IN_OUT_CUBIC = "easeInOutCubic";

    public inline function apply(progress:Float):Float {
        return switch (cast this:String) {
            case "linear": progress;
            case "easeInCubic": progress * progress * progress;
            case "easeOutCubic":
                var inverse = 1 - progress;
                1 - inverse * inverse * inverse;
            case "easeInOutCubic":
                progress < 0.5
                    ? 4 * progress * progress * progress
                    : 1 - Math.pow(-2 * progress + 2, 3) / 2;
            default: throw new haxe.Exception("Unsupported easing curve.");
        }
    }
}
