package as4.geometry;

class PlyWriter {
    public static function toAscii(mesh:TriangleMesh):String {
        var vertices = mesh.vertices();
        var indices = mesh.indices();
        var output = new StringBuf();
        output.add("ply\n");
        output.add("format ascii 1.0\n");
        output.add("element vertex ");
        output.add(Std.string(vertices.length));
        output.add("\nproperty float x\nproperty float y\nproperty float z\n");
        output.add("element face ");
        output.add(Std.string(mesh.getTriangleCount()));
        output.add("\nproperty list uchar int vertex_indices\nend_header\n");

        for (vertex in vertices) {
            output.add(Std.string(vertex.x));
            output.add(" ");
            output.add(Std.string(vertex.y));
            output.add(" ");
            output.add(Std.string(vertex.z));
            output.add("\n");
        }
        for (face in 0...mesh.getTriangleCount()) {
            var offset = face * 3;
            output.add("3 ");
            output.add(Std.string(indices[offset]));
            output.add(" ");
            output.add(Std.string(indices[offset + 1]));
            output.add(" ");
            output.add(Std.string(indices[offset + 2]));
            output.add("\n");
        }
        return output.toString();
    }
}
