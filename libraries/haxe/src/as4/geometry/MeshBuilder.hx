package as4.geometry;

class MeshBuilder {
    final vertices:Array<Vec3> = [];
    final indices:Array<Int> = [];

    public function new() {}

    public function addVertex(vertex:Vec3):Int {
        if (vertex == null) {
            throw new haxe.Exception("Mesh vertex must not be null.");
        }
        vertices.push(vertex);
        return vertices.length - 1;
    }

    public function addTriangle(first:Int, second:Int, third:Int):Void {
        for (index in [first, second, third]) {
            if (index < 0 || index >= vertices.length) {
                throw new haxe.Exception("Triangle index is outside the vertex array.");
            }
        }
        indices.push(first);
        indices.push(second);
        indices.push(third);
    }

    public function build():TriangleMesh {
        return new TriangleMesh(vertices, indices);
    }
}
