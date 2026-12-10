package as4.packaging;

import haxe.ds.List;
import haxe.io.Bytes;
import haxe.zip.Entry;
import haxe.zip.Writer;
import sys.FileSystem;
import sys.io.File;

class SwzCacheMain {
    static function main():Void {
        var args = Sys.args();
        if (args.length != 2) {
            Sys.println("Usage: haxe --run as4.packaging.SwzCacheMain <source.swf> <output.swz>");
            Sys.exit(2);
        }
        try {
            create(args[0], args[1]);
            Sys.println("AS4 SWF cache created: " + args[1]);
        } catch (error:Dynamic) {
            Sys.stderr().writeString("as4: SWZ cache creation failed: " + Std.string(error) + "\n");
            Sys.exit(1);
        }
    }

    static function create(sourcePath:String, outputPath:String):Void {
        if (!StringTools.endsWith(outputPath.toLowerCase(), ".swz")) {
            throw new haxe.Exception("Cache output must use the .swz extension.");
        }
        if (!FileSystem.exists(sourcePath) || FileSystem.isDirectory(sourcePath)) {
            throw new haxe.Exception("Source SWF must be an existing regular file.");
        }
        if (FileSystem.exists(outputPath)) {
            throw new haxe.Exception("Refusing to overwrite an existing cache.");
        }
        var swf = File.getBytes(sourcePath);
        if (swf.length < 8 || swf.getString(0, 3) != "FWS" &&
            swf.getString(0, 3) != "CWS" && swf.getString(0, 3) != "ZWS") {
            throw new haxe.Exception("Input does not have a recognized SWF signature.");
        }
        var manifest = haxe.Json.stringify({
            format: "AS4-SWZ-Cache",
            formatVersion: 1,
            swfEntry: "program.swf",
            swfBytes: swf.length,
            sha256: haxe.crypto.Sha256.make(swf).toHex()
        }, null, "  ");
        var entries = new List<Entry>();
        entries.add(entry("cache.json", Bytes.ofString(manifest + "\n")));
        entries.add(entry("program.swf", swf));
        var output = File.write(outputPath, true);
        try {
            new Writer(output).write(entries);
            output.close();
        } catch (error:Dynamic) {
            output.close();
            throw error;
        }
    }

    static function entry(name:String, data:Bytes):Entry {
        return {
            fileName: name,
            fileSize: data.length,
            fileTime: Date.now(),
            compressed: false,
            dataSize: data.length,
            data: data,
            crc32: null,
            extraFields: null
        };
    }
}
