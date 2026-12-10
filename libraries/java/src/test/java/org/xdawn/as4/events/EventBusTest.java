package org.xdawn.as4.events;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventBusTest {
    @Test
    void publishesToSnapshotAndSupportsIdempotentUnsubscribe() {
        EventBus<String> bus = new EventBus<>();
        List<String> received = new ArrayList<>();
        EventBus<String>.Subscription subscription = bus.subscribe(received::add);

        bus.publish("first");
        subscription.close();
        subscription.close();
        bus.publish("second");

        assertEquals(List.of("first"), received);
        assertEquals(0, bus.listenerCount());
    }
}
