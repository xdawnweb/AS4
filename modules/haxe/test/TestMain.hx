import as4.geometry.ObjReader;
import as4.geometry.PlyWriter;
import as4.geometry.TriangleMesh;
import as4.geometry.Vec3;
import as4.animation.Easing;
import as4.animation.Tween;
import as4.game.FixedStepGameLoop;
import as4.math.Vec2;
import as4.color.ColorRgba;
import as4.events.EventBus;
import as4.assets.AssetPath;
import as4.collections.ObjectPool;
import as4.geometry.Aabb3;
import as4.geometry.MeshBuilder;
import as4.animation.TimelineTrack;
import as4.framework.scene.SceneStack;
import as4.packaging.SwcPackager;
import as4.packaging.PackageManager;
import as4.packaging.PackageArchive;
import haxe.io.Path;
import haxe.zip.Reader;
import sys.FileSystem;
import sys.io.File;

class TestMain {
    static function main() {
        testVectorMath();
        testMeshCopiesInputsAndOutputs();
        testObjTriangulationAndNegativeIndices();
        testObjToPlyConversion();
        testObjRejectsInvalidIndices();
        testTweenInterpolation();
        testFixedStepGameLoop();
        testAdditionalLibraries();
        testSceneStackFramework();
        testSwcPackaging();
        testPackageManager();
        trace("Haxe module tests passed.");
    }

    static function testSwcPackaging() {
        var temporaryDirectory = Path.join([Sys.getCwd(), ".as4-swc-test-" + Std.random(1000000000)]);
        FileSystem.createDirectory(temporaryDirectory);
        try {
            var sourceRoot = Path.join([temporaryDirectory, "sources"]);
            FileSystem.createDirectory(sourceRoot);
            File.saveContent(Path.join([sourceRoot, "Library.as4"]), "let answer = 42;");
            var generated = Path.join([sourceRoot, "target"]);
            FileSystem.createDirectory(generated);
            File.saveContent(Path.join([generated, "ignored.class"]), "generated");
            var swf = Path.join([temporaryDirectory, "library.swf"]);
            var swfBytes = haxe.io.Bytes.alloc(8);
            swfBytes.set(0, 70);
            swfBytes.set(1, 87);
            swfBytes.set(2, 83);
            swfBytes.set(3, 10);
            swfBytes.set(4, 8);
            File.saveBytes(swf, swfBytes);
            var catalog = Path.join([temporaryDirectory, "catalog.xml"]);
            File.saveContent(catalog, "<swc/>");
            var output = Path.join([temporaryDirectory, "library.swc"]);

            SwcPackager.create(swf, catalog, sourceRoot, output);

            var input = File.read(output);
            var entries:haxe.ds.List<haxe.zip.Entry>;
            try {
                entries = Reader.readZip(input);
            } catch (error:Dynamic) {
                input.close();
                throw error;
            }
            input.close();
            var names = [for (entry in entries) entry.fileName];
            assert(names.join(",") == "library.swf,catalog.xml,src/Library.as4",
                "SWC structure and generated-file exclusion");
            var sourceEntry = entries.filter(entry -> entry.fileName == "src/Library.as4").first();
            assert(Reader.unzip(sourceEntry).toString() == "let answer = 42;", "SWC contains editable source");
            expectFailure(function() SwcPackager.create(swf, catalog, sourceRoot, output), "SWC overwrite refusal");

            var invalidCatalog = Path.join([temporaryDirectory, "invalid-catalog.xml"]);
            File.saveContent(invalidCatalog,
                "<!DOCTYPE swc [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><swc>&x;</swc>");
            expectFailure(function() {
                SwcPackager.create(swf, invalidCatalog, sourceRoot,
                    Path.join([temporaryDirectory, "invalid.swc"]));
            },
                "SWC rejects DTD and entities");
        } catch (error:Dynamic) {
            removeTree(temporaryDirectory);
            throw error;
        }
        removeTree(temporaryDirectory);
    }

    static function testPackageManager() {
        var root = Path.join([Sys.getCwd(), ".as4-package-manager-test-" + Std.random(1000000000)]);
        FileSystem.createDirectory(root);
        try {
            var framework = Path.join([root, "framework"]);
            FileSystem.createDirectory(framework);
            File.saveContent(Path.join([framework, "Framework.as4"]), "let ready = true;");
            var fxpl = Path.join([root, "framework.fxpl"]);
            PackageManager.createFxpl("test-framework", "1.0.0", framework, fxpl);
            assert(PackageManager.validate(fxpl) == "FXPL v2 (7z/LZMA2 framework archive)", "FXPL v2 validation");
            var signature = File.getBytes(fxpl);
            assert(signature.length >= 6 && signature.get(0) == 0x37 && signature.get(1) == 0x7A && signature.get(2) == 0xBC && signature.get(3) == 0xAF && signature.get(4) == 0x27 && signature.get(5) == 0x1C, "FXPL 7z signature");
            assert(PackageManager.list(fxpl).join(",") == "fxpl.json,src/Framework.as4", "FXPL listing");
            assert(File.getBytes(fxpl).get(0) == 0x37, "FXPL is a 7z container");
            var replacement = Path.join([root, "replacement.as4"]);
            File.saveContent(replacement, "let ready = false;");
            PackageManager.put(fxpl, "src/Framework.as4", replacement);
            var extracted = Path.join([root, "extracted.as4"]);
            PackageManager.extract(fxpl, "src/Framework.as4", extracted);
            assert(File.getContent(extracted) == "let ready = false;", "FXPL edit and extraction");
            var obsolete = Path.join([root, "obsolete.as4"]);
            File.saveContent(obsolete, "let obsolete = true;");
            PackageManager.put(fxpl, "src/Obsolete.as4", obsolete);
            PackageManager.remove(fxpl, "src/Obsolete.as4");
            assert(PackageManager.validate(fxpl) == "FXPL v2 (7z/LZMA2 framework archive)", "FXPL remains 7z after remove");
            var swf = Path.join([root, "library.swf"]);
            var bytes = haxe.io.Bytes.alloc(8);
            bytes.set(0, 70); bytes.set(1, 87); bytes.set(2, 83); bytes.set(3, 10); bytes.set(4, 8);
            File.saveBytes(swf, bytes);
            var catalog = Path.join([root, "catalog.xml"]);
            File.saveContent(catalog, "<swc/>");
            var sources = Path.join([root, "library-source"]);
            FileSystem.createDirectory(sources);
            File.saveContent(Path.join([sources, "Library.as4"]), "let library = true;");
            var swc = Path.join([root, "library.swc"]);
            PackageManager.createSwc(swf, catalog, sources, swc);
            assert(PackageManager.validate(swc) == "SWC (library.swf + catalog.xml + source)", "SWC validation");
            assert(File.getBytes(swc).get(0) == 0x50 && File.getBytes(swc).get(1) == 0x4B, "SWC remains ZIP");
        } catch (error:Dynamic) {
            PackageArchive.deleteTree(root);
            throw error;
        }
        PackageArchive.deleteTree(root);
    }
    static function removeTree(path:String):Void {
        if (!FileSystem.exists(path)) {
            return;
        }
        if (FileSystem.isDirectory(path)) {
            for (name in FileSystem.readDirectory(path)) {
                removeTree(Path.join([path, name]));
            }
            FileSystem.deleteDirectory(path);
        } else {
            FileSystem.deleteFile(path);
        }
    }

    static function testAdditionalLibraries() {
        var vector = new Vec2(3, 4);
        assert(vector.length() == 5, "2D vector length");
        assert(vector.normalized().length() == 1, "2D vector normalization");
        assert(new ColorRgba(1, 0, 0.5, 0.5).toArgb() == 0x80ff0080, "RGBA packing");
        assert(new AssetPath("./images//hero.png").value == "images/hero.png", "asset path normalization");
        expectFailure(function() new AssetPath("../outside"), "asset path traversal");

        var events = new EventBus<String>();
        var received = "";
        var unsubscribe = events.subscribe(function(value) received = value);
        events.publish("ready");
        unsubscribe();
        events.publish("ignored");
        assert(received == "ready" && events.listenerCount() == 0, "event bus subscription");

        var nextId = 0;
        var pool = new ObjectPool(function() return nextId++, 1);
        var first = pool.acquire();
        pool.release(first);
        assert(pool.acquire() == first && pool.totalCreated() == 1, "object pool reuse");

        var bounds = new Aabb3(new Vec3(0, 0, 0), new Vec3(1, 1, 1));
        assert(bounds.contains(new Vec3(0.5, 0.5, 0.5)), "bounds containment");
        assert(bounds.intersects(new Aabb3(new Vec3(1, 1, 1), new Vec3(2, 2, 2))), "bounds intersection");

        var builder = new MeshBuilder();
        builder.addVertex(new Vec3(0, 0, 0));
        builder.addVertex(new Vec3(1, 0, 0));
        builder.addVertex(new Vec3(0, 1, 0));
        builder.addTriangle(0, 1, 2);
        assert(builder.build().getTriangleCount() == 1, "mesh builder");
        assert(new TimelineTrack(0, 10, 2).valueAt(1) == 5, "timeline track");
    }

    static function testSceneStackFramework() {
        var lifecycle = [];
        var scene = new TestScene(lifecycle);
        var stack = new SceneStack();
        stack.push(scene);
        stack.update(0.1);
        stack.render(0.5);
        stack.pop();
        assert(lifecycle.join(",") == "enter,update,render,exit", "scene stack lifecycle");
        expectFailure(function() stack.pop(), "empty scene stack");
    }

    static function testVectorMath() {
        var a = new Vec3(1, 0, 0);
        var b = new Vec3(0, 1, 0);
        var cross = a.cross(b);
        assert(cross.x == 0 && cross.y == 0 && cross.z == 1, "cross product");
        assert(a.dot(b) == 0, "dot product");
        assert(Math.abs(new Vec3(3, 0, 0).normalized().x - 1) < 1e-12, "normalization");
        expectFailure(function() new Vec3(0, 0, 0).normalized(), "zero vector normalization");
        expectFailure(function() new Vec3(Math.NaN, 0, 0), "non-finite vector");
    }

    static function testMeshCopiesInputsAndOutputs() {
        var vertices = [new Vec3(0, 0, 0), new Vec3(1, 0, 0), new Vec3(0, 1, 0)];
        var indices = [0, 1, 2];
        var mesh = new TriangleMesh(vertices, indices);
        vertices.pop();
        indices[0] = 2;
        var returnedIndices = mesh.indices();
        returnedIndices[0] = 1;
        assert(mesh.getVertexCount() == 3, "mesh copies input vertices");
        assert(mesh.getTriangleCount() == 1, "mesh triangle count");
        assert(mesh.indices()[0] == 0, "mesh copies input and output indices");
        expectFailure(function() new TriangleMesh([], [0, 1, 2]), "out-of-range mesh index");
    }

    static function testObjTriangulationAndNegativeIndices() {
        var mesh = ObjReader.parse(
            "# quad\n" +
            "v 0 0 0\n" +
            "v 1 0 0\n" +
            "v 1 1 0\n" +
            "v 0 1 0\n" +
            "f -4 -3 -2 -1\n"
        );
        assert(mesh.getVertexCount() == 4, "OBJ vertex count");
        assert(mesh.getTriangleCount() == 2, "OBJ polygon fan triangulation");
        assert(mesh.indices().join(",") == "0,1,2,0,2,3", "OBJ negative indices");
    }

    static function testObjRejectsInvalidIndices() {
        expectFailure(function() ObjReader.parse("v 0 0 0\nf 1 2 3\n"), "out-of-range OBJ index");
        expectFailure(function() ObjReader.parse("v 0 0 0\nf 0 1 1\n"), "zero OBJ index");
        expectFailure(function() ObjReader.parse("v NaN 0 0\n"), "non-finite OBJ coordinate");
        expectFailure(function() ObjReader.parse("v 1x 0 0\n"), "malformed OBJ coordinate");
        expectFailure(function() ObjReader.parse("curv 1 2\n"), "unsupported OBJ record");
    }

    static function testObjToPlyConversion() {
        var mesh = ObjReader.parse(
            "v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 3\n"
        );
        var ply = PlyWriter.toAscii(mesh);
        assert(ply.indexOf("format ascii 1.0") >= 0, "PLY format header");
        assert(ply.indexOf("element vertex 3") >= 0, "PLY vertex count");
        assert(ply.indexOf("element face 1") >= 0, "PLY face count");
        assert(ply.indexOf("3 0 1 2") >= 0, "PLY zero-based triangle indices");
    }

    static function testTweenInterpolation() {
        var tween = new Tween(10, 20, 2, Easing.LINEAR);
        assert(tween.valueAt(-1) == 10, "tween clamps before start");
        assert(tween.valueAt(1) == 15, "tween interpolates midpoint");
        assert(tween.valueAt(3) == 20, "tween clamps after end");
        var eased = new Tween(0, 1, 1, Easing.EASE_IN_CUBIC);
        assert(Math.abs(eased.valueAt(0.5) - 0.125) < 1e-12, "tween easing");
        expectFailure(function() new Tween(0, 1, 0), "invalid tween duration");
    }

    static function testFixedStepGameLoop() {
        var loop = new FixedStepGameLoop(0.1, 0.5, 5);
        var updates = 0;
        var first = loop.advance(0.25, function(_) updates++);
        var second = loop.advance(0.05, function(_) updates++);
        assert(first.updates == 2, "fixed loop runs complete steps");
        assert(updates == 3, "fixed loop carries fractional remainder");
        assert(second.updates == 1, "fixed loop carries fractional remainder");
        assert(Math.abs(second.interpolationAlpha) < 1e-12, "fixed loop interpolation alpha");

        var limited = new FixedStepGameLoop(0.1, 0.3, 2);
        var dropped = limited.advance(1, function(_) {});
        assert(dropped.updates == 2, "fixed loop caps updates");
        assert(Math.abs(dropped.droppedSeconds - 0.7) < 1e-12, "fixed loop reports dropped time");
    }

    static function assert(condition:Bool, label:String) {
        if (!condition) {
            throw new haxe.Exception("Assertion failed: " + label);
        }
    }

    static function expectFailure(action:Void->Void, label:String) {
        var failed = false;
        try {
            action();
        } catch (_:haxe.Exception) {
            failed = true;
        }
        assert(failed, label);
    }
}
