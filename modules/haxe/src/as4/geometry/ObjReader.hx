package as4.geometry;

import haxe.Exception;

class ObjReader {
    static final integerPattern:EReg = ~/^-?[0-9]+$/;
    static final floatPattern:EReg = ~/^[+-]?([0-9]+(\.[0-9]*)?|\.[0-9]+)([eE][+-]?[0-9]+)?$/;
    static final whitespacePattern:EReg = ~/[\t\r ]+/g;

    public static function parse(source:String):TriangleMesh {
        var vertices = new Array<Vec3>();
        var indices = new Array<Int>();
        var lines = source.split("\n");

        for (lineIndex in 0...lines.length) {
            var lineNumber = lineIndex + 1;
            var line = lines[lineIndex];
            var commentIndex = line.indexOf("#");
            if (commentIndex >= 0) {
                line = line.substr(0, commentIndex);
            }
            line = StringTools.trim(line);
            if (line.length == 0) {
                continue;
            }

            var parts = whitespacePattern.split(line);
            switch (parts[0]) {
                case "v":
                    if (parts.length < 4) {
                        throw parseError(lineNumber, "vertex requires three coordinates");
                    }
                    var x = parseFiniteFloat(parts[1], lineNumber);
                    var y = parseFiniteFloat(parts[2], lineNumber);
                    var z = parseFiniteFloat(parts[3], lineNumber);
                    vertices.push(new Vec3(x, y, z));
                case "f":
                    if (parts.length < 4) {
                        throw parseError(lineNumber, "face requires at least three vertices");
                    }
                    var polygon = new Array<Int>();
                    for (tokenIndex in 1...parts.length) {
                        polygon.push(parseVertexIndex(parts[tokenIndex], vertices.length, lineNumber));
                    }
                    for (corner in 1...(polygon.length - 1)) {
                        indices.push(polygon[0]);
                        indices.push(polygon[corner]);
                        indices.push(polygon[corner + 1]);
                    }
                case "vt", "vn", "o", "g", "s", "usemtl", "mtllib":
                    // These records do not affect the position-only triangle mesh.
                default:
                    throw parseError(lineNumber, "unsupported record '" + parts[0] + "'");
            }
        }

        return new TriangleMesh(vertices, indices);
    }

    static function parseFiniteFloat(text:String, lineNumber:Int):Float {
        if (!floatPattern.match(text)) {
            throw parseError(lineNumber, "invalid finite coordinate '" + text + "'");
        }
        var value = Std.parseFloat(text);
        if (!Math.isFinite(value)) {
            throw parseError(lineNumber, "invalid finite coordinate '" + text + "'");
        }
        return value;
    }

    static function parseVertexIndex(token:String, vertexCount:Int, lineNumber:Int):Int {
        var components = token.split("/");
        if (components.length > 3 || components[0].length == 0) {
            throw parseError(lineNumber, "invalid face index '" + token + "'");
        }
        for (componentIndex in 1...components.length) {
            var component = components[componentIndex];
            if (component.length == 0) {
                if (componentIndex != 1 || components.length != 3) {
                    throw parseError(lineNumber, "invalid face index '" + token + "'");
                }
            } else if (!integerPattern.match(component)) {
                throw parseError(lineNumber, "invalid face index '" + token + "'");
            }
        }
        if (!integerPattern.match(components[0])) {
            throw parseError(lineNumber, "invalid face index '" + token + "'");
        }

        var parsed = Std.parseInt(components[0]);
        if (parsed == null || parsed == 0) {
            throw parseError(lineNumber, "face indices are one-based and cannot be zero");
        }
        var resolved = parsed > 0 ? parsed - 1 : vertexCount + parsed;
        if (resolved < 0 || resolved >= vertexCount) {
            throw parseError(lineNumber, "face index is outside the vertices defined so far");
        }
        return resolved;
    }

    static function parseError(lineNumber:Int, message:String):Exception {
        return new Exception("OBJ line " + lineNumber + ": " + message + ".");
    }
}
