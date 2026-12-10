package as4.color;

class ColorRgba {
    public final red:Float;
    public final green:Float;
    public final blue:Float;
    public final alpha:Float;

    public function new(red:Float, green:Float, blue:Float, alpha:Float = 1) {
        validate(red, "red");
        validate(green, "green");
        validate(blue, "blue");
        validate(alpha, "alpha");
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
    }

    public function toArgb():Int {
        return channel(alpha) << 24 | channel(red) << 16 | channel(green) << 8 | channel(blue);
    }

    static function channel(value:Float):Int {
        return Std.int(Math.floor(value * 255 + 0.5));
    }

    static function validate(value:Float, name:String):Void {
        if (!Math.isFinite(value) || value < 0 || value > 1) {
            throw new haxe.Exception(name + " channel must be finite and between 0 and 1.");
        }
    }
}
