package as4.events;

class EventBus<T> {
    var listeners:Array<T->Void> = [];

    public function new() {}

    public function subscribe(handler:T->Void):Void->Void {
        if (handler == null) {
            throw new haxe.Exception("Event handler must not be null.");
        }
        listeners.push(handler);
        var active = true;
        return function():Void {
            if (active) {
                listeners.remove(handler);
                active = false;
            }
        };
    }

    public function publish(event:T):Void {
        for (handler in listeners.copy()) {
            handler(event);
        }
    }

    public function listenerCount():Int {
        return listeners.length;
    }
}
