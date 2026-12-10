final class EventBus<T> {
  final List<void Function(T)> _handlers = [];

  EventSubscription subscribe(void Function(T) handler) {
    _handlers.add(handler);
    return EventSubscription(() => _handlers.remove(handler));
  }

  void publish(T event) {
    for (final handler in List<void Function(T)>.of(_handlers)) {
      handler(event);
    }
  }

  int get listenerCount => _handlers.length;
}

final class EventSubscription {
  EventSubscription(this._cancel);

  final void Function() _cancel;
  bool _active = true;

  void cancel() {
    if (_active) {
      _cancel();
      _active = false;
    }
  }
}
