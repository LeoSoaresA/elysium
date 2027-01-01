package io.github.leosoaresa.elysium.sim.engine;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.leosoaresa.elysium.model.value.Signal;
import org.junit.jupiter.api.Test;

class EventQueueTest {

    private final EventQueue queue = new EventQueue();

    @Test
    void ordersByTimeThenDelta() {
        queue.schedule(new EventQueue.Instant(2, 0), 0, Signal.of(1, 1));
        queue.schedule(new EventQueue.Instant(1, 1), 1, Signal.of(1, 1));
        queue.schedule(new EventQueue.Instant(1, 0), 2, Signal.of(1, 1));

        assertThat(queue.poll()).containsOnlyKeys(2);
        assertThat(queue.poll()).containsOnlyKeys(1);
        assertThat(queue.poll()).containsOnlyKeys(0);
        assertThat(queue.isEmpty()).isTrue();
    }

    @Test
    void lastUpdateOfADriverWins() {
        var instant = new EventQueue.Instant(1, 0);
        queue.schedule(instant, 0, Signal.of(1, 1));
        queue.schedule(instant, 0, Signal.of(1, 0));

        assertThat(queue.poll()).containsEntry(0, Signal.of(1, 0));
    }
}
