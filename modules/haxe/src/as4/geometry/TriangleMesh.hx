package as4.geometry;

class TriangleMesh {
    final vertexData:Array<Vec3>;
    final indexData:Array<Int>;

    public function new(vertices:Array<Vec3>, indices:Array<Int>) {
        if (indices.length % 3 != 0) {
            throw new haxe.Exception("Triangle index count must be divisible by three.");
        }
        for (index in indices) {
            if (index < 0 || index >= vertices.length) {
                throw new haxe.Exception("Triangle index is outside the vertex array.");
            }
        }
        vertexData = vertices.copy();
        indexData = indices.copy();
    }

    public function vertices():Array<Vec3> {
        return vertexData.copy();
    }

    public function indices():Array<Int> {
        return indexData.copy();
    }

    public function getVertexCount():Int {
        return vertexData.length;
    }

    public function getTriangleCount():Int {
        return Std.int(indexData.length / 3);
    }
}
