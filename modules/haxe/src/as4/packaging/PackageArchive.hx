package as4.packaging;

import haxe.ds.StringMap;
import haxe.io.Bytes;
import haxe.io.Path;
import haxe.zip.Entry;
import haxe.zip.Reader;
import haxe.zip.Writer;
import sys.FileSystem;
import sys.io.File;

/**
 * Low-level Haxe-owned archive I/O used by the AS4 SWC and FXPL package tools.
 * SWC containers use ZIP. FXPL v2 containers use 7-Zip with LZMA2 compression.
 */
class PackageArchive {
    public static function readZip(path:String):StringMap<Bytes> {
        if (!FileSystem.exists(path) || FileSystem.isDirectory(path)) {
            throw new haxe.Exception("Package must be an existing regular file: " + path);
        }
        var input = File.read(path, true);
        var decoded:haxe.ds.List<Entry>;
        try {
            decoded = Reader.readZip(input);
        } catch (error:Dynamic) {
            input.close();
            throw new haxe.Exception("Could not read ZIP package: " + Std.string(error));
        }
        input.close();

        var entries = new StringMap<Bytes>();
        for (entry in decoded) {
            if (StringTools.endsWith(entry.fileName, "/")) {
                continue;
            }
            var name = validateEntryPath(entry.fileName);
            if (entries.exists(name)) {
                throw new haxe.Exception("Package contains a duplicate entry: " + name);
            }
            var content = Reader.unzip(entry);
            if (content == null) {
                throw new haxe.Exception("Could not decompress package entry: " + name);
            }
            entries.set(name, content);
        }
        return entries;
    }

    public static function writeZip(path:String, entries:StringMap<Bytes>, replaceExisting:Bool):Void {
        var target = Path.normalize(FileSystem.absolutePath(path));
        var parent = Path.directory(target);
        if (parent == "") {
            parent = Sys.getCwd();
        }
        ensureDirectory(parent);
        if (FileSystem.exists(target) && !replaceExisting) {
            throw new haxe.Exception("Refusing to overwrite existing package: " + target);
        }

        var temp = Path.join([parent, "." + Path.withoutDirectory(target) + ".tmp-" + Std.random(1000000000)]);
        var ordered = [for (name in entries.keys()) name];
        ordered.sort(Reflect.compare);
        var archiveEntries = new haxe.ds.List<Entry>();
        for (name in ordered) {
            var safeName = validateEntryPath(name);
            var bytes = entries.get(name);
            if (bytes == null) {
                throw new haxe.Exception("Package entry has no content: " + name);
            }
            archiveEntries.add({
                fileName: safeName,
                fileSize: bytes.length,
                fileTime: Date.now(),
                compressed: false,
                dataSize: bytes.length,
                data: bytes,
                crc32: null,
                extraFields: null
            });
        }

        var output = File.write(temp, true);
        try {
            new Writer(output).write(archiveEntries);
            output.close();
        } catch (error:Dynamic) {
            output.close();
            if (FileSystem.exists(temp)) {
                FileSystem.deleteFile(temp);
            }
            throw error;
        }

        if (!FileSystem.exists(target)) {
            try {
                FileSystem.rename(temp, target);
            } catch (error:Dynamic) {
                if (FileSystem.exists(temp)) FileSystem.deleteFile(temp);
                throw error;
            }
            return;
        }

        var backup = target + ".backup-" + Std.random(1000000000);
        try {
            FileSystem.rename(target, backup);
            FileSystem.rename(temp, target);
            FileSystem.deleteFile(backup);
        } catch (error:Dynamic) {
            if (FileSystem.exists(temp)) FileSystem.deleteFile(temp);
            if (FileSystem.exists(backup)) {
                if (FileSystem.exists(target)) FileSystem.deleteFile(target);
                FileSystem.rename(backup, target);
            }
            throw error;
        }
    }

    public static function readSevenZip(path:String):StringMap<Bytes> {
        var absolute = Path.normalize(FileSystem.absolutePath(path));
        if (!FileSystem.exists(absolute) || FileSystem.isDirectory(absolute)) throw new haxe.Exception("Package must be an existing regular file: " + path);
        var process = new sys.io.Process(sevenZipExecutable(), ["l", "-slt", absolute]);
        var listing = process.stdout.readAll().toString();
        var errors = process.stderr.readAll().toString();
        var code = process.exitCode(); process.close();
        if (code != 0) throw new haxe.Exception("7-Zip could not inspect FXPL: " + errors);
        var first = true;
        for (line in listing.split("\n")) if (StringTools.startsWith(line, "Path = ")) {
            if (first) { first = false; continue; }
            var entry = StringTools.trim(line.substr(7)).split("\r").join("");
            if (entry != "") {
                if (StringTools.endsWith(entry, "/")) entry = entry.substr(0, entry.length - 1);
                validateEntryPath(entry);
            }
        }
        if (first) throw new haxe.Exception("Invalid 7-Zip archive listing.");
        var temp = Path.join([Sys.getCwd(), ".as4-fxpl-extract-" + Std.random(1000000000)]);
        ensureDirectory(temp);
        var entries = new StringMap<Bytes>();
        try {
            var extractCode = Sys.command(sevenZipExecutable(), ["x", "-y", "-snl-", "-o" + temp, absolute]);
            if (extractCode != 0) throw new haxe.Exception("7-Zip extraction failed with exit code " + extractCode);
            collectExtracted(temp, temp, entries);
        } catch (error:Dynamic) {
            deleteTree(temp);
            throw error;
        }
        deleteTree(temp);
        return entries;
    }

    public static function writeSevenZip(path:String, entries:StringMap<Bytes>, replaceExisting:Bool):Void {
        var target = Path.normalize(FileSystem.absolutePath(path));
        var parent = Path.directory(target); if (parent == "") parent = Sys.getCwd();
        ensureDirectory(parent);
        if (FileSystem.exists(target) && !replaceExisting) throw new haxe.Exception("Refusing to overwrite existing package: " + target);
        var staging = Path.join([parent, ".as4-fxpl-stage-" + Std.random(1000000000)]);
        var temporary = target + ".tmp-" + Std.random(1000000000);
        ensureDirectory(staging);
        try {
            for (name in entries.keys()) {
                var safe = validateEntryPath(name);
                var destination = Path.join([staging, safe]);
                ensureDirectory(Path.directory(destination));
                File.saveBytes(destination, entries.get(name));
            }
            var cwd = Sys.getCwd();
            try {
                Sys.setCwd(staging);
                var code = Sys.command(sevenZipExecutable(), ["a", "-t7z", "-m0=LZMA2", "-mx=9", temporary, "."]);
                if (code != 0) throw new haxe.Exception("7-Zip LZMA2 archive creation failed with exit code " + code);
            } catch (error:Dynamic) {
                Sys.setCwd(cwd);
                throw error;
            }
            Sys.setCwd(cwd);
            if (!FileSystem.exists(temporary)) throw new haxe.Exception("7-Zip did not create the FXPL output.");
            if (!FileSystem.exists(target)) FileSystem.rename(temporary, target); else {
                var backup = target + ".backup-" + Std.random(1000000000);
                try { FileSystem.rename(target, backup); FileSystem.rename(temporary, target); FileSystem.deleteFile(backup); }
                catch (error:Dynamic) {
                    if (FileSystem.exists(temporary)) FileSystem.deleteFile(temporary);
                    if (FileSystem.exists(backup)) { if (FileSystem.exists(target)) FileSystem.deleteFile(target); FileSystem.rename(backup, target); }
                    throw error;
                }
            }
        } catch (error:Dynamic) {
            if (FileSystem.exists(temporary)) FileSystem.deleteFile(temporary);
            deleteTree(staging);
            throw error;
        }
        deleteTree(staging);
    }

    static function sevenZipExecutable():String {
        var configured = Sys.getEnv("AS4_7Z_BIN");
        return configured == null || configured == "" ? "7z" : configured;
    }

    public static function validateEntryPath(path:String):String {
        if (path == null || path == "" || path.indexOf("\u0000") >= 0) {
            throw new haxe.Exception("Package entry path must not be empty.");
        }
        if (StringTools.startsWith(path, "/") || StringTools.startsWith(path, "\\")
            || ~/^[A-Za-z]:/.match(path)) {
            throw new haxe.Exception("Absolute package entry paths are not allowed: " + path);
        }
        if (path.indexOf("\\") >= 0) {
            throw new haxe.Exception("Package entry paths must use forward slashes: " + path);
        }
        var parts = path.split("/");
        for (part in parts) {
            if (part == "" || part == "." || part == "..") {
                throw new haxe.Exception("Unsafe package entry path: " + path);
            }
        }
        return path;
    }

    public static function ensureDirectory(path:String):Void {
        var normalized = Path.normalize(path);
        if (normalized == "" || normalized == "." || FileSystem.exists(normalized)) {
            return;
        }
        var parent = Path.directory(normalized);
        if (parent != "" && parent != normalized && !FileSystem.exists(parent)) {
            ensureDirectory(parent);
        }
        FileSystem.createDirectory(normalized);
    }

    public static function deleteTree(path:String):Void {
        if (!FileSystem.exists(path)) return;
        if (FileSystem.isDirectory(path)) {
            for (name in FileSystem.readDirectory(path)) {
                deleteTree(Path.join([path, name]));
            }
            FileSystem.deleteDirectory(path);
        } else {
            FileSystem.deleteFile(path);
        }
    }

    static function collectExtracted(root:String, directory:String, entries:StringMap<Bytes>):Void {
        var names = FileSystem.readDirectory(directory);
        names.sort(Reflect.compare);
        for (name in names) {
            var full = Path.join([directory, name]);
            var relative = full.substr(root.length + 1).split("\\").join("/");
            if (FileSystem.isDirectory(full)) {
                collectExtracted(root, full, entries);
            } else {
                var safeName = validateEntryPath(relative);
                if (Path.normalize(FileSystem.fullPath(full)) != Path.normalize(full)) throw new haxe.Exception("Symbolic links are not allowed in FXPL archives: " + relative);
                if (entries.exists(safeName)) {
                    throw new haxe.Exception("Legacy FXPL contains duplicate entries: " + safeName);
                }
                entries.set(safeName, File.getBytes(full));
            }
        }
    }
}
