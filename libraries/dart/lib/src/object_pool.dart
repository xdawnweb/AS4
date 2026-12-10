final class ObjectPool<T> {
  ObjectPool(this._factory, {this.maxRetained = 128}) {
    if (maxRetained < 0) {
      throw ArgumentError.value(maxRetained, 'maxRetained');
    }
  }

  final T Function() _factory;
  final int maxRetained;
  final List<T> _free = [];
  int totalCreated = 0;

  T acquire() {
    if (_free.isNotEmpty) {
      return _free.removeLast();
    }
    totalCreated++;
    return _factory();
  }

  void release(T item) {
    if (_free.length < maxRetained) {
      _free.add(item);
    }
  }

  int get retainedCount => _free.length;
}
