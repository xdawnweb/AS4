package as4.framework.scene;

interface Scene {
    public function enter():Void;
    public function update(deltaSeconds:Float):Void;
    public function render(interpolationAlpha:Float):Void;
    public function exit():Void;
}
