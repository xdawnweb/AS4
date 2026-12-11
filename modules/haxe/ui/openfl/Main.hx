package;

import as4.ui.WorkbenchView;
import as4.geometry.TriangleMesh;
import haxe.ui.components.Label;
import haxe.ui.components.TextArea;
import haxe.ui.Toolkit;
import haxe.ui.core.Screen;
import haxe.Http;
import haxe.Json;
import openfl.display.Sprite;

class Main extends Sprite {
    public function new() {
        super();
        Toolkit.init();
        Screen.instance.addComponent(WorkbenchView.create(analyzeSampleMesh, convertMesh));
    }

    static function analyzeSampleMesh(result:Label, mesh:TriangleMesh):Void {
        result.text = "Sending mesh to the local Julia analysis service...";
        var request = new Http("http://127.0.0.1:8765/v1/mesh/analyze");
        request.setHeader("Content-Type", "application/json");
        request.setPostData(Json.stringify(meshPayload(mesh)));
        request.onData = function(data:String) {
            try {
                var response:Dynamic = Json.parse(data);
                var analysis:Dynamic = Reflect.field(response, "result");
                result.text = "Julia " + Reflect.field(response, "backend") + ": " +
                    Reflect.field(analysis, "triangleCount") + " triangles, area " +
                    Reflect.field(analysis, "surfaceArea") + ".";
            } catch (error:haxe.Exception) {
                result.text = "Could not read the Julia service response: " + error.message;
            }
        };
        request.onError = function(message:String) {
            result.text = "Julia service unavailable: " + message;
        };
        request.request(true);
    }

    static function convertMesh(result:TextArea, mesh:TriangleMesh):Void {
        result.text = "Converting mesh with the local Julia service...";
        var request = new Http("http://127.0.0.1:8765/v1/mesh/convert");
        request.setHeader("Content-Type", "application/json");
        var payload = meshPayload(mesh);
        payload.format = "stl";
        request.setPostData(Json.stringify(payload));
        request.onData = function(data:String) {
            try {
                var response:Dynamic = Json.parse(data);
                result.text = Std.string(Reflect.field(response, "content"));
            } catch (error:haxe.Exception) {
                result.text = "Could not read the Julia service response: " + error.message;
            }
        };
        request.onError = function(message:String) {
            result.text = "Julia service unavailable: " + message;
        };
        request.request(true);
    }

    static function meshPayload(mesh:TriangleMesh):Dynamic {
        var vertices = mesh.vertices().map(vertex -> [vertex.x, vertex.y, vertex.z]);
        var indices = mesh.indices();
        var faces = new Array<Array<Int>>();
        for (face in 0...mesh.getTriangleCount()) {
            var offset = face * 3;
            faces.push([indices[offset] + 1, indices[offset + 1] + 1, indices[offset + 2] + 1]);
        }
        return { vertices: vertices, faces: faces };
    }
}
