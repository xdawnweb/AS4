package org.xdawn.as4.events;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class EventBus<T> {
    private final List<Listener<T>> listeners = new ArrayList<>();
    private long nextId;

    public Subscription subscribe(Consumer<? super T> handler) {
        Listener<T> listener = new Listener<>(nextId++, Objects.requireNonNull(handler, "handler"));
        listeners.add(listener);
        return new Subscription(listener.id());
    }

    public void publish(T event) {
        for (Listener<T> listener : List.copyOf(listeners)) {
            listener.handler().accept(event);
        }
    }

    public int listenerCount() {
        return listeners.size();
    }

    public final class Subscription implements AutoCloseable {
        private final long id;
        private boolean closed;

        private Subscription(long id) {
            this.id = id;
        }

        @Override
        public void close() {
            if (!closed) {
                listeners.removeIf(listener -> listener.id() == id);
                closed = true;
            }
        }
    }

    private record Listener<T>(long id, Consumer<? super T> handler) {
    }
}
