package as4.packaging;

class SwcPackagerMain {
    static function main():Void {
        var args = Sys.args();
        if (args.length != 4) {
            Sys.println("Usage: haxe --run as4.packaging.SwcPackagerMain <library.swf> <catalog.xml> <source-dir> <output.swc>");
            Sys.exit(2);
        }
        try {
            SwcPackager.create(args[0], args[1], args[2], args[3]);
            Sys.println("Haxe SWC package created: " + args[3]);
        } catch (error:Dynamic) {
            Sys.stderr().writeString("as4: SWC packaging failed: " + Std.string(error) + "\n");
            Sys.exit(1);
        }
    }
}
