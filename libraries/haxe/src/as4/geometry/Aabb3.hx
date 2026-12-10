package as4.geometry;

class Aabb3 {
    public final minimum:Vec3;
    public final maximum:Vec3;

    public function new(minimum:Vec3, maximum:Vec3) {
        if (minimum == null || maximum == null ||
            minimum.x > maximum.x || minimum.y > maximum.y || minimum.z > maximum.z) {
            throw new haxe.Exception("Bounds minimum must not exceed maximum.");
        }
        this.minimum = minimum;
        this.maximum = maximum;
    }

    public function contains(point:Vec3):Bool {
        return point.x >= minimum.x && point.x <= maximum.x &&
            point.y >= minimum.y && point.y <= maximum.y &&
            point.z >= minimum.z && point.z <= maximum.z;
    }

    public function intersects(other:Aabb3):Bool {
        return minimum.x <= other.maximum.x && maximum.x >= other.minimum.x &&
            minimum.y <= other.maximum.y && maximum.y >= other.minimum.y &&
            minimum.z <= other.maximum.z && maximum.z >= other.minimum.z;
    }
}
