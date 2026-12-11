package as4.ui;

import haxe.ui.components.Button;
import haxe.ui.components.Label;
import haxe.ui.components.TextArea;
import haxe.ui.containers.VBox;
import haxe.ui.core.Component;
import haxe.Timer;
import as4.animation.Easing;
import as4.animation.TimelineTrack;
import as4.animation.Tween;
import as4.game.FixedStepGameLoop;
import as4.geometry.ObjReader;
import as4.geometry.TriangleMesh;

class WorkbenchView {
    public static function create(
        onAnalyze:Label->TriangleMesh->Void,
        onConvert:TextArea->TriangleMesh->Void
    ):Component {
        var root = new VBox();

        var heading = new Label();
        heading.text = "AS4 3D Geometry Workbench";

        var description = new Label();
        description.text = "Paste a Wavefront OBJ mesh. Haxe parses it; Julia computes and stores its surface area.";

        var source = new TextArea();
        source.id = "obj-source";
        source.width = 620;
        source.height = 200;
        source.text = "v 0 0 0\nv 1 0 0\nv 1 1 0\nv 0 1 0\nf 1 2 3 4\n";

        var analyzeButton = new Button();
        analyzeButton.text = "Parse OBJ and analyze mesh";

        var result = new Label();
        result.id = "analysis-result";
        result.text = "Start the Julia service, then paste or edit OBJ data above.";
        analyzeButton.onClick = function(_) {
            try {
                onAnalyze(result, ObjReader.parse(source.text));
            } catch (error:haxe.Exception) {
                result.text = "OBJ parse failed: " + error.message;
            }
        };

        var convertButton = new Button();
        convertButton.text = "Convert OBJ to STL";

        var converted = new TextArea();
        converted.id = "conversion-result";
        converted.width = 620;
        converted.height = 140;
        converted.text = "The converted ASCII STL will appear here.";

        convertButton.onClick = function(_) {
            try {
                onConvert(converted, ObjReader.parse(source.text));
            } catch (error:haxe.Exception) {
                converted.text = "OBJ parse failed: " + error.message;
            }
        };

        var animationHeading = new Label();
        animationHeading.text = "Animation and game preview";

        var animationDescription = new Label();
        animationDescription.text =
            "Play a Haxe Tween and TimelineTrack beside a capped fixed-step game loop.";

        var animationStatus = new Label();
        animationStatus.id = "animation-preview";
        animationStatus.text = "Tween: 0.0 | Timeline: 0.0 | Game updates: 0";

        var playButton = new Button();
        playButton.text = "Play animation and game loop";

        var stopButton = new Button();
        stopButton.text = "Stop preview";

        var tween = new Tween(0, 100, 2, Easing.EASE_IN_OUT_CUBIC);
        var timeline = new TimelineTrack(0, 100, 2, Easing.EASE_OUT_CUBIC);
        var gameLoop = new FixedStepGameLoop(1 / 60, 0.25, 8);
        var elapsed = 0.0;
        var previousTime = 0.0;
        var updateCount = 0;
        var timer:Timer = null;

        stopButton.onClick = function(_) {
            if (timer != null) {
                timer.stop();
                timer = null;
                animationStatus.text += " | Stopped";
            }
        };

        playButton.onClick = function(_) {
            if (timer != null) {
                timer.stop();
            }
            elapsed = 0;
            updateCount = 0;
            gameLoop = new FixedStepGameLoop(1 / 60, 0.25, 8);
            previousTime = Timer.stamp();
            animationStatus.text = "Starting animation and fixed-step simulation...";
            timer = new Timer(16);
            timer.run = function() {
                var now = Timer.stamp();
                var frameSeconds = now - previousTime;
                previousTime = now;
                elapsed = Math.min(2, elapsed + frameSeconds);
                gameLoop.advance(frameSeconds, function(_) updateCount++);
                animationStatus.text = "Tween: " + format(tween.valueAt(elapsed)) +
                    " | Timeline: " + format(timeline.valueAt(elapsed)) +
                    " | Game updates: " + updateCount;
                if (elapsed >= 2) {
                    timer.stop();
                    timer = null;
                    animationStatus.text += " | Complete";
                }
            };
        };

        root.addComponent(heading);
        root.addComponent(description);
        root.addComponent(source);
        root.addComponent(analyzeButton);
        root.addComponent(result);
        root.addComponent(convertButton);
        root.addComponent(converted);
        root.addComponent(animationHeading);
        root.addComponent(animationDescription);
        root.addComponent(playButton);
        root.addComponent(stopButton);
        root.addComponent(animationStatus);
        return root;
    }

    static function format(value:Float):String {
        return Std.string(Math.round(value * 10) / 10);
    }
}
