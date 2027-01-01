package io.github.leosoaresa.elysium.sim.engine;

import io.github.leosoaresa.elysium.model.value.Signal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Driver updates ordered by (time, delta). Two updates of a driver at one instant: the last wins. */
final class EventQueue {

    record Instant(long time, int delta) implements Comparable<Instant> {
        @Override
        public int compareTo(Instant other) {
            int byTime = Long.compare(time, other.time);
            return byTime != 0 ? byTime : Integer.compare(delta, other.delta);
        }
    }

    private final TreeMap<Instant, Map<Integer, Signal>> events = new TreeMap<>();

    void schedule(Instant at, int driver, Signal value) {
        events.computeIfAbsent(at, instant -> new LinkedHashMap<>()).put(driver, value);
    }

    boolean isEmpty() {
        return events.isEmpty();
    }

    Instant nextInstant() {
        return events.firstKey();
    }

    /** Removes and returns the updates of the earliest instant. */
    Map<Integer, Signal> poll() {
        return events.pollFirstEntry().getValue();
    }
}
