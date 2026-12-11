package as4.collections;

class ObjectPool<T> {
    final factory:Void->T;
    final maxRetained:Int;
    final freeItems:Array<T> = [];
    var createdCount:Int = 0;

    public function new(factory:Void->T, maxRetained:Int = 128) {
        if (factory == null || maxRetained < 0) {
            throw new haxe.Exception("Pool factory must exist and retained capacity must be non-negative.");
        }
        this.factory = factory;
        this.maxRetained = maxRetained;
    }

    public function acquire():T {
        if (freeItems.length > 0) {
            return freeItems.pop();
        }
        createdCount++;
        return factory();
    }

    public function release(item:T):Void {
        if (item == null) {
            throw new haxe.Exception("Cannot return a null object to the pool.");
        }
        if (freeItems.length < maxRetained) {
            freeItems.push(item);
        }
    }

    public function retainedCount():Int {
        return freeItems.length;
    }

    public function totalCreated():Int {
        return createdCount;
    }
}
