package as4.framework.scene;

class SceneStack {
    final scenes:Array<Scene> = [];

    public function new() {}

    public function push(scene:Scene):Void {
        if (scene == null) {
            throw new haxe.Exception("Scene must not be null.");
        }
        scenes.push(scene);
        scene.enter();
    }

    public function pop():Scene {
        if (scenes.length == 0) {
            throw new haxe.Exception("Cannot pop an empty scene stack.");
        }
        var scene = scenes.pop();
        scene.exit();
        return scene;
    }

    public function current():Null<Scene> {
        return scenes.length == 0 ? null : scenes[scenes.length - 1];
    }

    public function update(deltaSeconds:Float):Void {
        var scene = current();
        if (scene != null) {
            scene.update(deltaSeconds);
        }
    }

    public function render(interpolationAlpha:Float):Void {
        var scene = current();
        if (scene != null) {
            scene.render(interpolationAlpha);
        }
    }

    public function length():Int {
        return scenes.length;
    }
}
