package as4.geometry;

class Vec3 {
    public final x:Float;
    public final y:Float;
    public final z:Float;

    public function new(x:Float, y:Float, z:Float) {
        if (!Math.isFinite(x) || !Math.isFinite(y) || !Math.isFinite(z)) {
            throw new haxe.Exception("Vector components must be finite.");
        }
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public function add(other:Vec3):Vec3 {
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    public function subtract(other:Vec3):Vec3 {
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    public function scale(factor:Float):Vec3 {
        return new Vec3(x * factor, y * factor, z * factor);
    }

    public function dot(other:Vec3):Float {
        return x * other.x + y * other.y + z * other.z;
    }

    public function cross(other:Vec3):Vec3 {
        return new Vec3(
            y * other.z - z * other.y,
            z * other.x - x * other.z,
            x * other.y - y * other.x
        );
    }

    public function length():Float {
        return Math.sqrt(dot(this));
    }

    public function normalized():Vec3 {
        var magnitude = length();
        if (!Math.isFinite(magnitude) || magnitude == 0) {
            throw new haxe.Exception("Cannot normalize a zero or non-finite vector.");
        }
        return scale(1 / magnitude);
    }
}
