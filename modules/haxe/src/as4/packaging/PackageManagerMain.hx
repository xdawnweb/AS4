package as4.packaging;

class PackageManagerMain {
    static function usage():Void {
        Sys.println("Usage:");
        Sys.println("  create-swc <library.swf> <catalog.xml> <source-dir> <output.swc>");
        Sys.println("  create-fxpl <name> <version> <source-dir> <output.fxpl>");
        Sys.println("  list <package.swc|package.fxpl>");
        Sys.println("  validate <package.swc|package.fxpl>");
        Sys.println("  extract <package> <entry-path> <output-file>");
        Sys.println("  put <package> <entry-path> <source-file>");
        Sys.println("  remove <package> <entry-path>");
        Sys.println("");
        Sys.println("New SWC and FXPL v2 archives are written by the Haxe package engine.");
        Sys.println("Legacy FXPL v1 7-Zip archives can be imported when 7z is installed.");
    }

    static function main():Void {
        var args = Sys.args();
        if (args.length == 0) {
            usage();
            Sys.exit(2);
        }
        try {
            switch (args[0]) {
                case "create-swc":
                    if (args.length != 5) throw new haxe.Exception("Expected SWF, catalog, source directory and output.");
                    PackageManager.createSwc(args[1], args[2], args[3], args[4]);
                    Sys.println("SWC library package created: " + args[4]);
                case "create-fxpl":
                    if (args.length != 5) throw new haxe.Exception("Expected name, version, source directory and output path.");
                    PackageManager.createFxpl(args[1], args[2], args[3], args[4]);
                    Sys.println("FXPL v2 framework package created: " + args[4]);
                case "list":
                    if (args.length != 2) throw new haxe.Exception("Expected one package path.");
                    for (name in PackageManager.list(args[1])) Sys.println(name);
                case "validate":
                    if (args.length != 2) throw new haxe.Exception("Expected one package path.");
                    Sys.println(PackageManager.validate(args[1]));
                case "extract":
                    if (args.length != 4) throw new haxe.Exception("Expected package, entry path and output path.");
                    PackageManager.extract(args[1], args[2], args[3]);
                    Sys.println("Extracted " + args[2] + " to " + args[3]);
                case "put":
                    if (args.length != 4) throw new haxe.Exception("Expected package, entry path and source path.");
                    PackageManager.put(args[1], args[2], args[3]);
                    Sys.println("Updated package entry: " + args[2]);
                case "remove":
                    if (args.length != 3) throw new haxe.Exception("Expected package and entry path.");
                    PackageManager.remove(args[1], args[2]);
                    Sys.println("Removed package entry: " + args[2]);
                default:
                    usage();
                    Sys.exit(2);
            }
        } catch (error:Dynamic) {
            Sys.stderr().writeString("as4 package: " + Std.string(error) + "\n");
            Sys.exit(1);
        }
    }
}
