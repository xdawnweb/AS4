package as4.framework.game;

import as4.game.FixedStepGameLoop;

interface GameApplication {
    public function initialize():Void;
    public function update(fixedDeltaSeconds:Float):Void;
    public function render(interpolationAlpha:Float):Void;
    public function shutdown():Void;
}

class GameFramework {
    final application:GameApplication;
    final loop:FixedStepGameLoop;
    public var running(default, null):Bool = false;

    public function new(application:GameApplication, stepSeconds:Float, maxFrameSeconds:Float, maxUpdatesPerFrame:Int) {
        if (application == null) {
            throw new haxe.Exception("Game application must not be null.");
        }
        this.application = application;
        loop = new FixedStepGameLoop(stepSeconds, maxFrameSeconds, maxUpdatesPerFrame);
    }

    public function start():Void {
        if (running) {
            throw new haxe.Exception("Game framework has already started.");
        }
        application.initialize();
        running = true;
    }

    public function tick(frameSeconds:Float):FrameResult {
        if (!running) {
            throw new haxe.Exception("Game framework is not running.");
        }
        var result = loop.advance(frameSeconds, application.update);
        application.render(result.interpolationAlpha);
        return result;
    }

    public function stop():Void {
        if (!running) {
            throw new haxe.Exception("Game framework is not running.");
        }
        running = false;
        application.shutdown();
    }
}
