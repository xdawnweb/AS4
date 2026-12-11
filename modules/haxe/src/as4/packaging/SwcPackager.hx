package as4.packaging;

import haxe.ds.List;
import haxe.io.Bytes;
import haxe.io.Path;
import haxe.zip.Entry;
import haxe.zip.Writer;
import sys.FileSystem;
import sys.io.File;

private typedef SourceFile = {
    var path:String;
    var archivePath:String;
}

class SwcPackager {
    static final GENERATED_DIRECTORIES = [".dart_tool", ".git", "node_modules", "target"];

    public static function create(swfPath:String, catalogPath:String, sourceDirectory:String, outputPath:String):Void {
        var sourceSwf = requireFile(swfPath, "Compiled SWF");
        var catalog = requireFile(catalogPath, "SWC catalog");
        var sourceRoot = requireDirectory(sourceDirectory);
        var output = Path.normalize(FileSystem.absolutePath(outputPath));
        if (!StringTools.endsWith(output.toLowerCase(), ".swc")) {
            throw new haxe.Exception("Output file must use the .swc extension.");
        }
        if (FileSystem.exists(output)) {
            throw new haxe.Exception("Refusing to overwrite an existing SWC package.");
        }

        validateSwf(sourceSwf);
        validateCatalog(catalog);
        var sources = collectSources(sourceRoot);
        if (sources.length == 0) {
            throw new haxe.Exception("Library source directory must not be empty.");
        }

        var parent = Path.directory(output);
        if (parent != "" && !FileSystem.exists(parent)) {
            FileSystem.createDirectory(parent);
        }
        var temporary = temporaryPath(parent, Path.withoutDirectory(output));
        try {
            var entries = new List<Entry>();
            entries.add(makeEntry("library.swf", File.getBytes(sourceSwf)));
            entries.add(makeEntry("catalog.xml", File.getBytes(catalog)));
            for (source in sources) {
                entries.add(makeEntry(source.archivePath, File.getBytes(source.path)));
            }
            var stream = File.write(temporary, true);
            try {
                new Writer(stream).write(entries);
                stream.close();
            } catch (error:Dynamic) {
                stream.close();
                throw error;
            }
            if (FileSystem.exists(output)) {
                throw new haxe.Exception("Refusing to overwrite an existing SWC package.");
            }
            FileSystem.rename(temporary, output);
        } catch (error:Dynamic) {
            if (FileSystem.exists(temporary)) {
                FileSystem.deleteFile(temporary);
            }
            throw error;
        }
    }

    static function requireFile(path:String, description:String):String {
        var absolute = Path.normalize(FileSystem.absolutePath(path));
        if (!FileSystem.exists(absolute) || FileSystem.isDirectory(absolute)) {
            throw new haxe.Exception(description + " must be an existing regular file: " + path);
        }
        rejectSymlink(absolute);
        return absolute;
    }

    static function requireDirectory(path:String):String {
        var absolute = Path.normalize(FileSystem.absolutePath(path));
        if (!FileSystem.exists(absolute) || !FileSystem.isDirectory(absolute)) {
            throw new haxe.Exception("Library source path must be a directory: " + path);
        }
        rejectSymlink(absolute);
        return Path.normalize(FileSystem.fullPath(absolute));
    }

    static function collectSources(root:String):Array<SourceFile> {
        var sources = new Array<SourceFile>();
        collectDirectory(root, "", sources);
        sources.sort((left, right) -> Reflect.compare(left.archivePath, right.archivePath));
        return sources;
    }

    static function collectDirectory(directory:String, relativeDirectory:String, sources:Array<SourceFile>):Void {
        var names = FileSystem.readDirectory(directory);
        names.sort(Reflect.compare);
        for (name in names) {
            if (GENERATED_DIRECTORIES.indexOf(name) >= 0) {
                continue;
            }
            var path = Path.join([directory, name]);
            rejectSymlink(path);
            var relativePath = relativeDirectory == "" ? name : relativeDirectory + "/" + name;
            if (FileSystem.isDirectory(path)) {
                collectDirectory(path, relativePath, sources);
            } else {
                var stat = FileSystem.stat(path);
                var fileType = stat.mode & 0xF000;
                if (stat.size < 0 || (fileType != 0 && fileType != 0x8000)) {
                    throw new haxe.Exception("Only regular files can be included in an SWC: " + path);
                }
                sources.push({
                    path: path,
                    archivePath: "src/" + relativePath.split("\\").join("/")
                });
            }
        }
    }

    static function rejectSymlink(path:String):Void {
        var absolute = Path.normalize(FileSystem.absolutePath(path));
        var resolved = Path.normalize(FileSystem.fullPath(path));
        if (absolute != resolved) {
            throw new haxe.Exception("Symbolic links are not allowed in SWC packages: " + path);
        }
    }

    static function validateSwf(path:String):Void {
        var swf = File.getBytes(path);
        if (swf.length < 8) {
            throw new haxe.Exception("Compiled SWF is shorter than its file header.");
        }
        var signature = swf.getString(0, 3);
        if (signature != "FWS" && signature != "CWS" && signature != "ZWS") {
            throw new haxe.Exception("Compiled SWF must use an FWS, CWS, or ZWS signature.");
        }
    }

    static function validateCatalog(path:String):Void {
        var contents = File.getContent(path);
        var upperContents = contents.toUpperCase();
        if (upperContents.indexOf("<!DOCTYPE") >= 0 || upperContents.indexOf("<!ENTITY") >= 0) {
            throw new haxe.Exception("SWC catalog must not contain a DTD or entity declaration.");
        }
        try {
            var root = Xml.parse(contents).firstElement();
            if (root == null || root.nodeName != "swc") {
                throw new haxe.Exception("SWC catalog root element must be <swc>.");
            }
        } catch (error:Dynamic) {
            if (Std.isOfType(error, haxe.Exception)) {
                throw error;
            }
            throw new haxe.Exception("SWC catalog is not valid XML: " + Std.string(error));
        }
    }

    static function temporaryPath(parent:String, outputName:String):String {
        var attempt = 0;
        while (attempt < 1000) {
            var name = "." + outputName + ".tmp-" + Std.string(Std.random(1000000000)) + "-" + attempt;
            var candidate = parent == "" ? name : Path.join([parent, name]);
            if (!FileSystem.exists(candidate)) {
                return candidate;
            }
            attempt++;
        }
        throw new haxe.Exception("Could not allocate a temporary SWC output path.");
    }

    static function makeEntry(name:String, bytes:Bytes):Entry {
        return {
            fileName: name,
            fileSize: bytes.length,
            fileTime: Date.now(),
            compressed: false,
            dataSize: bytes.length,
            data: bytes,
            crc32: null,
            extraFields: null
        };
    }
}
