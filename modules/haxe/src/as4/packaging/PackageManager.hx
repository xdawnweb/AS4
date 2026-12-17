package as4.packaging;

import haxe.ds.StringMap;
import haxe.io.Bytes;
import haxe.io.Path;
import sys.FileSystem;
import sys.io.File;

/**
 * High-level SWC and FXPL package creation, validation and editing API.
 * SWC uses the standard ZIP layout. New FXPL v2 packages use a Haxe-native
 * ZIP container. Legacy FXPL v1 7-Zip packages are identified but not
 * extracted by this Haxe reader; convert them with the legacy Java tool.
 */
class PackageManager {
    static final GENERATED_DIRECTORIES = [
        ".dart_tool", ".git", "bin", "build", "dist", "node_modules", "obj", "target"
    ];

    public static function createSwc(swfPath:String, catalogPath:String, sourceDirectory:String, outputPath:String):Void {
        var swf = requireFile(swfPath, "Compiled SWF");
        var catalog = requireFile(catalogPath, "SWC catalog");
        var sourceRoot = requireDirectory(sourceDirectory);
        var sources = collectSources(sourceRoot);
        if (sources.length == 0) throw new haxe.Exception("SWC library source directory must not be empty.");
        var entries = new StringMap<Bytes>();
        entries.set("library.swf", File.getBytes(swf));
        entries.set("catalog.xml", File.getBytes(catalog));
        for (source in sources) entries.set("src/" + source.relative, File.getBytes(source.path));
        validateSwc(entries);
        PackageArchive.writeSevenZip(outputPath, entries, false);
    }

    public static function createFxpl(name:String, version:String, sourceDirectory:String, outputPath:String):Void {
        validateMetadata(name, version);
        var sourceRoot = requireDirectory(sourceDirectory);
        var sources = collectSources(sourceRoot);
        if (sources.length == 0) {
            throw new haxe.Exception("Framework source directory must not be empty.");
        }

        var entries = new StringMap<Bytes>();
        for (source in sources) {
            entries.set("src/" + source.relative, File.getBytes(source.path));
        }
        entries.set("fxpl.json", Bytes.ofString(buildManifest(name, version, sources)));
        validateFxpl(entries);
        PackageArchive.writeZip(outputPath, entries, false);
    }

    public static function list(packagePath:String):Array<String> {
        var entries = readPackage(packagePath);
        validatePackage(packagePath, entries);
        var names = [for (name in entries.keys()) name];
        names.sort(Reflect.compare);
        return names;
    }

    public static function validate(packagePath:String):String {
        var entries = readPackage(packagePath);
        var kind = validatePackage(packagePath, entries);
        if (kind == "fxpl") {
            var manifest:Dynamic = haxe.Json.parse(entries.get("fxpl.json").toString());
            var version = Std.int(Reflect.field(manifest, "formatVersion"));
            return "FXPL v" + version + " (7z/LZMA2 framework archive)";
        }
        return "SWC (library.swf + catalog.xml + source)";
    }

    public static function extract(packagePath:String, entryPath:String, outputPath:String):Void {
        var entries = readPackage(packagePath);
        validatePackage(packagePath, entries);
        var name = PackageArchive.validateEntryPath(entryPath);
        var content = entries.get(name);
        if (content == null) {
            throw new haxe.Exception("Package entry does not exist: " + name);
        }
        var output = Path.normalize(FileSystem.absolutePath(outputPath));
        if (FileSystem.exists(output)) {
            throw new haxe.Exception("Refusing to overwrite existing extraction target: " + output);
        }
        PackageArchive.ensureDirectory(Path.directory(output));
        File.saveBytes(output, content);
    }

    public static function put(packagePath:String, entryPath:String, sourcePath:String):Void {
        var entries = readPackage(packagePath);
        var kind = validatePackage(packagePath, entries);
        var name = PackageArchive.validateEntryPath(entryPath);
        if (kind == "fxpl" && (!StringTools.startsWith(name, "src/") || name == "src/")) {
            throw new haxe.Exception("FXPL editing is limited to source entries under src/.");
        }
        if (!FileSystem.exists(sourcePath) || FileSystem.isDirectory(sourcePath)) {
            throw new haxe.Exception("Replacement source must be an existing regular file: " + sourcePath);
        }
        entries.set(name, File.getBytes(sourcePath));
        if (kind == "fxpl") {
            refreshFxplManifest(entries);
            validateFxpl(entries);
        } else {
            validateSwc(entries);
        }
        if (kind == "fxpl") PackageArchive.writeSevenZip(packagePath, entries, true); else PackageArchive.writeZip(packagePath, entries, true);
    }

    public static function remove(packagePath:String, entryPath:String):Void {
        var entries = readPackage(packagePath);
        var kind = validatePackage(packagePath, entries);
        var name = PackageArchive.validateEntryPath(entryPath);
        if (kind == "swc" && (name == "library.swf" || name == "catalog.xml")) {
            throw new haxe.Exception("The SWC library.swf and catalog.xml entries are required and cannot be removed.");
        }
        if (kind == "fxpl" && (!StringTools.startsWith(name, "src/") || name == "src/")) {
            throw new haxe.Exception("FXPL editing is limited to source entries under src/.");
        }
        if (!entries.exists(name)) {
            throw new haxe.Exception("Package entry does not exist: " + name);
        }
        entries.remove(name);
        if (kind == "fxpl") {
            refreshFxplManifest(entries);
            validateFxpl(entries);
        } else {
            validateSwc(entries);
        }
        PackageArchive.writeZip(packagePath, entries, true);
    }

    static function readPackage(path:String):StringMap<Bytes> {
        if (!FileSystem.exists(path) || FileSystem.isDirectory(path)) {
            throw new haxe.Exception("Package must be an existing regular file: " + path);
        }
        var input = File.getBytes(path);
        if (isSevenZip(input)) return PackageArchive.readSevenZip(path);
        // Read transitional ZIP FXPL archives; editing rewrites them as 7z/LZMA2.
        return PackageArchive.readZip(path);
    }

    /** Detects the 7-Zip container signature used by legacy FXPL v1 archives. */
    static function isSevenZip(input:Bytes):Bool {
        return input != null
            && input.length >= 6
            && input.get(0) == 0x37
            && input.get(1) == 0x7A
            && input.get(2) == 0xBC
            && input.get(3) == 0xAF
            && input.get(4) == 0x27
            && input.get(5) == 0x1C;
    }

    static function validatePackage(path:String, entries:StringMap<Bytes>):String {
        var lower = path.toLowerCase();
        if (StringTools.endsWith(lower, ".swc")) {
            validateSwc(entries);
            return "swc";
        }
        if (StringTools.endsWith(lower, ".fxpl")) {
            validateFxpl(entries);
            return "fxpl";
        }
        throw new haxe.Exception("Supported package extensions are .swc and .fxpl: " + path);
    }

    static function validateSwc(entries:StringMap<Bytes>):Void {
        var swf = entries.get("library.swf");
        var catalog = entries.get("catalog.xml");
        if (swf == null || catalog == null) {
            throw new haxe.Exception("SWC requires library.swf and catalog.xml at the archive root.");
        }
        if (swf.length < 8) {
            throw new haxe.Exception("SWC library.swf is shorter than its file header.");
        }
        var signature = swf.getString(0, 3);
        if (signature != "FWS" && signature != "CWS" && signature != "ZWS") {
            throw new haxe.Exception("SWC library.swf has an invalid SWF signature.");
        }
        var xml = catalog.toString();
        var upper = xml.toUpperCase();
        if (upper.indexOf("<!DOCTYPE") >= 0 || upper.indexOf("<!ENTITY") >= 0) {
            throw new haxe.Exception("SWC catalog must not contain DTD or entity declarations.");
        }
        try {
            var root = Xml.parse(xml).firstElement();
            if (root == null || root.nodeName != "swc") {
                throw new haxe.Exception("SWC catalog root element must be <swc>.");
            }
        } catch (error:Dynamic) {
            throw new haxe.Exception("SWC catalog.xml is invalid: " + Std.string(error));
        }
        var sourceCount = 0;
        for (name in entries.keys()) {
            if (StringTools.startsWith(name, "src/") && name.length > 4) sourceCount++;
        }
        if (sourceCount == 0) {
            throw new haxe.Exception("SWC must contain at least one source file under src/.");
        }
    }

    static function validateFxpl(entries:StringMap<Bytes>):Void {
        var manifestBytes = entries.get("fxpl.json");
        if (manifestBytes == null) {
            throw new haxe.Exception("FXPL requires fxpl.json at the archive root.");
        }
        var manifest:Dynamic;
        try {
            manifest = haxe.Json.parse(manifestBytes.toString());
        } catch (error:Dynamic) {
            throw new haxe.Exception("FXPL manifest is not valid JSON: " + Std.string(error));
        }
        if (Reflect.field(manifest, "format") != "FXPL"
            || Reflect.field(manifest, "kind") != "framework") {
            throw new haxe.Exception("FXPL manifest must identify format FXPL and kind framework.");
        }
        var formatVersion = Std.int(Reflect.field(manifest, "formatVersion"));
        if (formatVersion != 1 && formatVersion != 2) {
            throw new haxe.Exception("Unsupported FXPL formatVersion: " + formatVersion);
        }
        var name = Std.string(Reflect.field(manifest, "name"));
        var version = Std.string(Reflect.field(manifest, "version"));
        validateMetadata(name, version);

        var sourceFiles:Array<Dynamic> = cast Reflect.field(manifest, "sourceFiles");
        if (sourceFiles == null || sourceFiles.length == 0) {
            throw new haxe.Exception("FXPL manifest must list at least one source file.");
        }
        var seen = new StringMap<Bool>();
        for (source in sourceFiles) {
            var sourceName = PackageArchive.validateEntryPath(Std.string(source));
            if (!StringTools.startsWith(sourceName, "src/") || sourceName == "src/") {
                throw new haxe.Exception("FXPL sourceFiles entries must be below src/: " + sourceName);
            }
            if (seen.exists(sourceName) || !entries.exists(sourceName)) {
                throw new haxe.Exception("FXPL manifest has a duplicate or missing source entry: " + sourceName);
            }
            seen.set(sourceName, true);
        }
        for (entryName in entries.keys()) {
            if (StringTools.startsWith(entryName, "src/") && !seen.exists(entryName)) {
                throw new haxe.Exception("FXPL source entry is missing from fxpl.json: " + entryName);
            }
        }
    }

    static function refreshFxplManifest(entries:StringMap<Bytes>):Void {
        var oldManifest = entries.get("fxpl.json");
        if (oldManifest == null) throw new haxe.Exception("FXPL manifest is missing.");
        var manifest:Dynamic = haxe.Json.parse(oldManifest.toString());
        Reflect.setField(manifest, "formatVersion", 2);
        Reflect.setField(manifest, "container", "7z");
        Reflect.setField(manifest, "compression", "LZMA2");
        Reflect.setField(manifest, "createdBy", "Haxe");
        var sources = [for (name in entries.keys()) if (StringTools.startsWith(name, "src/")) name];
        sources.sort(Reflect.compare);
        Reflect.setField(manifest, "sourceFiles", sources);
        entries.set("fxpl.json", Bytes.ofString(haxe.Json.stringify(manifest, null, "  ") + "\n"));
    }

    static function buildManifest(name:String, version:String, sources:Array<{path:String, relative:String}>):String {
        var names = [for (source in sources) "src/" + source.relative];
        var manifest = {
            format: "FXPL",
            formatVersion: 2,
            container: "7z",
            compression: "LZMA2",
            createdBy: "Haxe",
            name: name,
            version: version,
            kind: "framework",
            sourceFiles: names
        };
        return haxe.Json.stringify(manifest, null, "  ") + "\n";
    }

    static function validateMetadata(name:String, version:String):Void {
        if (name == null || !~/^[A-Za-z][A-Za-z0-9._-]{0,79}$/.match(name)) {
            throw new haxe.Exception("Package name must use 1-80 safe filename characters.");
        }
        if (version == null || !~/^[A-Za-z0-9][A-Za-z0-9.+_-]{0,63}$/.match(version)) {
            throw new haxe.Exception("Package version must use 1-64 safe version characters.");
        }
    }

    static function requireFile(path:String, description:String):String {
        var absolute = Path.normalize(FileSystem.absolutePath(path));
        if (!FileSystem.exists(absolute) || FileSystem.isDirectory(absolute))
            throw new haxe.Exception(description + " must be an existing regular file: " + path);
        return absolute;
    }

    static function requireDirectory(path:String):String {
        var absolute = Path.normalize(FileSystem.absolutePath(path));
        if (!FileSystem.exists(absolute) || !FileSystem.isDirectory(absolute)) {
            throw new haxe.Exception("Source path must be a directory: " + path);
        }
        var canonical = Path.normalize(FileSystem.fullPath(absolute));
        if (canonical != absolute) throw new haxe.Exception("Source directory must not be a symbolic link.");
        return canonical;
    }

    static function collectSources(root:String):Array<{path:String, relative:String}> {
        var result = new Array<{path:String, relative:String}>();
        collectDirectory(root, "", result);
        result.sort((left, right) -> Reflect.compare(left.relative, right.relative));
        return result;
    }

    static function collectDirectory(directory:String, relativeDirectory:String,
            result:Array<{path:String, relative:String}>):Void {
        var names = FileSystem.readDirectory(directory);
        names.sort(Reflect.compare);
        for (name in names) {
            if (GENERATED_DIRECTORIES.indexOf(name) >= 0) continue;
            var path = Path.join([directory, name]);
            var canonical = Path.normalize(FileSystem.fullPath(path));
            if (canonical != Path.normalize(path)) {
                throw new haxe.Exception("Symbolic links are not allowed in package source trees: " + path);
            }
            var relative = relativeDirectory == "" ? name : relativeDirectory + "/" + name;
            if (FileSystem.isDirectory(path)) {
                collectDirectory(path, relative, result);
            } else {
                result.push({path: path, relative: relative.split("\\").join("/")});
            }
        }
    }


}
