import as4.framework.scene.Scene;

class TestScene implements Scene {
    final events:Array<String>;

    public function new(events:Array<String>) {
        this.events = events;
    }

    public function enter():Void {
        events.push("enter");
    }

    public function update(deltaSeconds:Float):Void {
        events.push("update");
    }

    public function render(interpolationAlpha:Float):Void {
        events.push("render");
    }

    public function exit():Void {
        events.push("exit");
    }
}
