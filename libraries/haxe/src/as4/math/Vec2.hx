package as4.math;

class Vec2 {
    public final x:Float;
    public final y:Float;

    public function new(x:Float, y:Float) {
        if (!Math.isFinite(x) || !Math.isFinite(y)) {
            throw new haxe.Exception("Vector components must be finite.");
        }
        this.x = x;
        this.y = y;
    }

    public function add(other:Vec2):Vec2 {
        return new Vec2(x + other.x, y + other.y);
    }

    public function subtract(other:Vec2):Vec2 {
        return new Vec2(x - other.x, y - other.y);
    }

    public function scale(factor:Float):Vec2 {
        if (!Math.isFinite(factor)) {
            throw new haxe.Exception("Scale must be finite.");
        }
        return new Vec2(x * factor, y * factor);
    }

    public function dot(other:Vec2):Float {
        return x * other.x + y * other.y;
    }

    public function length():Float {
        return Math.sqrt(dot(this));
    }

    public function normalized():Vec2 {
        var magnitude = length();
        if (magnitude == 0) {
            throw new haxe.Exception("Cannot normalize a zero vector.");
        }
        return scale(1 / magnitude);
    }
}
