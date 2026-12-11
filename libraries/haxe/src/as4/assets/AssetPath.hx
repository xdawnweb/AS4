package as4.assets;

class AssetPath {
    public final value:String;

    public function new(path:String) {
        if (path == null || path.length == 0 || StringTools.startsWith(path, "/") ||
            path.indexOf("\\") >= 0 || path.indexOf(":") >= 0) {
            throw new haxe.Exception("Asset path must be a non-empty relative slash-separated path.");
        }
        var segments = new Array<String>();
        for (segment in path.split("/")) {
            if (segment == "" || segment == ".") {
                continue;
            }
            if (segment == "..") {
                throw new haxe.Exception("Asset path must not escape its root.");
            }
            segments.push(segment);
        }
        if (segments.length == 0) {
            throw new haxe.Exception("Asset path must contain a path segment.");
        }
        value = segments.join("/");
    }
}
