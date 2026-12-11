package;

import as4.ui.WorkbenchView;
import as4.geometry.TriangleMesh;
import haxe.ui.components.Label;
import haxe.ui.components.TextArea;
import haxe.ui.Toolkit;
import haxe.ui.core.Screen;
#if js
import js.html.MessageEvent;
import js.Syntax;
#end

class GeometryWorkbench {
    #if js
    static var vscodeApi:Dynamic;
    #end

    static function main():Void {
        Toolkit.init();
        Screen.instance.addComponent(WorkbenchView.create(requestAnalysis, requestConversion));
        #if js
        vscodeApi = Syntax.code("acquireVsCodeApi()");
        Syntax.code("window.addEventListener('message', {0})", onHostMessage);
        vscodeApi.postMessage({ type: "ready" });
        #end
    }

    static function requestAnalysis(result:Label, mesh:TriangleMesh):Void {
        #if js
        var payload = meshPayload(mesh);
        vscodeApi.postMessage({
            type: "analyze-mesh",
            vertices: payload.vertices,
            faces: payload.faces
        });
        #else
        result.text = "Start the AS4 Julia service, then use the TypeScript IDE panel.";
        #end
    }

    static function requestConversion(result:TextArea, mesh:TriangleMesh):Void {
        #if js
        var payload = meshPayload(mesh);
        result.text = "Converting mesh to ASCII STL with Julia...";
        vscodeApi.postMessage({
            type: "convert-mesh",
            format: "stl",
            vertices: payload.vertices,
            faces: payload.faces
        });
        #else
        result.text = "Start the AS4 Julia service, then use the TypeScript IDE panel.";
        #end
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

    #if js
    static function onHostMessage(event:MessageEvent):Void {
        var message:Dynamic = event.data;
        if (message != null) {
            switch (Reflect.field(message, "type")) {
                case "analysis-result":
                    var result = Screen.instance.findComponent("analysis-result", true);
                    if (result != null && Std.isOfType(result, Label)) {
                        (cast result:Label).text = Std.string(Reflect.field(message, "text"));
                    }
                case "conversion-result":
                    var result = Screen.instance.findComponent("conversion-result", true);
                    if (result != null && Std.isOfType(result, TextArea)) {
                        (cast result:TextArea).text = Std.string(Reflect.field(message, "content"));
                    }
                default:
            }
        }
    }
    #end
}
