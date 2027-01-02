package io.github.leosoaresa.elysium.sim.engine;

import io.github.leosoaresa.elysium.model.catalog.ComponentCatalog;
import io.github.leosoaresa.elysium.model.circuit.NetId;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.value.LogicValue;
import io.github.leosoaresa.elysium.model.value.Signal;
import io.github.leosoaresa.elysium.sim.netlist.InstancePath;
import io.github.leosoaresa.elysium.sim.netlist.Netlist;
import io.github.leosoaresa.elysium.sim.netlist.SimNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeSet;

/**
 * Event-driven simulation of a netlist, with transport delay (ADR 0004). Each instant applies all
 * its changes first and then evaluates each affected component once, so the result does not depend
 * on the order of the components.
 */
public final class Simulator {

    public static final int DEFAULT_EVENT_LIMIT = 100_000;

    private final Netlist netlist;
    private final int eventLimit;
    private final EventQueue queue = new EventQueue();
    private final List<SimulationListener> listeners = new ArrayList<>();

    private final Signal[] netValues;
    private final List<List<Integer>> netDrivers = new ArrayList<>();
    private final List<List<RuntimeNode<?>>> netReaders = new ArrayList<>();

    // One driver per output of a node.
    private final List<Integer> driverNets = new ArrayList<>();
    private final List<Signal> driverValues = new ArrayList<>();
    private final List<Signal> scheduledValues = new ArrayList<>();

    private final Map<InstancePath, Integer> inputDrivers = new HashMap<>();

    private long time;
    private int delta;

    public Simulator(Netlist netlist, Map<String, ComponentBehavior<?>> behaviors) {
        this(netlist, behaviors, DEFAULT_EVENT_LIMIT);
    }

    public Simulator(Netlist netlist, Map<String, ComponentBehavior<?>> behaviors, int eventLimit) {
        if (eventLimit <= 0) {
            throw new IllegalArgumentException("Event limit must be positive: " + eventLimit);
        }
        this.netlist = netlist;
        this.eventLimit = eventLimit;
        this.netValues = new Signal[netlist.netCount()];
        for (int net = 0; net < netlist.netCount(); net++) {
            netDrivers.add(new ArrayList<>());
            netReaders.add(new ArrayList<>());
        }
        var nodes = new ArrayList<RuntimeNode<?>>();
        for (SimNode node : netlist.nodes()) {
            switch (node.typeId()) {
                case ComponentCatalog.INPUT_PIN -> {
                    int net = node.outputs().getFirst();
                    inputDrivers.put(node.path(), addDriver(net, Signal.of(netlist.width(net), 0)));
                }
                case ComponentCatalog.OUTPUT_PIN -> {
                    // Only observes its net.
                }
                default -> nodes.add(addNode(node, behaviors.get(node.typeId())));
            }
        }
        for (int net = 0; net < netlist.netCount(); net++) {
            netValues[net] = resolve(net);
        }
        nodes.forEach(this::evaluate);
    }

    public long time() {
        return time;
    }

    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    /** Changes an input pin of the top circuit. It takes effect on the next run. */
    public void setInput(InstancePath pin, Signal value) {
        Integer driver = inputDrivers.get(pin);
        if (driver == null) {
            throw new IllegalArgumentException("Not an input of the top circuit: " + pin);
        }
        requireWidth(value, driverNets.get(driver));
        schedule(driver, value, 0);
    }

    /** Runs every instant of the next time that has events. */
    public RunStatus step() {
        return queue.isEmpty() ? RunStatus.STABLE : runUntil(queue.nextInstant().time());
    }

    /** Runs until nothing changes. */
    public RunStatus settle() {
        return runUntil(Long.MAX_VALUE);
    }

    /** Runs what happens in the next {@code duration} time units and moves the clock there. */
    public RunStatus runFor(long duration) {
        if (duration < 0) {
            throw new IllegalArgumentException("Negative duration: " + duration);
        }
        long target = Math.addExact(time, duration);
        RunStatus status = runUntil(target);
        if (status != RunStatus.OSCILLATING && target > time) {
            time = target;
            delta = 0;
        }
        return status;
    }

    public Signal value(int net) {
        return netValues[net];
    }

    public Signal value(InstancePath scope, PinRef pin) {
        return value(require(netlist.netOf(scope, pin), scope, pin));
    }

    public Signal value(InstancePath scope, NetId net) {
        return value(require(netlist.netOf(scope, net), scope, net));
    }

    private RunStatus runUntil(long limit) {
        int processed = 0;
        while (!queue.isEmpty() && queue.nextInstant().time() <= limit) {
            if (processed >= eventLimit) {
                return RunStatus.OSCILLATING;
            }
            processed += runNextInstant();
        }
        return queue.isEmpty() ? RunStatus.STABLE : RunStatus.PENDING;
    }

    private int runNextInstant() {
        time = queue.nextInstant().time();
        delta = queue.nextInstant().delta();
        Map<Integer, Signal> updates = queue.poll();

        var touched = new TreeSet<Integer>();
        updates.forEach((driver, value) -> {
            driverValues.set(driver, value);
            touched.add(driverNets.get(driver));
        });

        var affected = new LinkedHashSet<RuntimeNode<?>>();
        for (int net : touched) {
            Signal value = resolve(net);
            if (!value.equals(netValues[net])) {
                netValues[net] = value;
                listeners.forEach(listener -> listener.netChanged(time, delta, net, value));
                affected.addAll(netReaders.get(net));
            }
        }
        affected.forEach(this::evaluate);
        return updates.size();
    }

    private <S> void evaluate(RuntimeNode<S> node) {
        List<Signal> inputs = node.node.inputs().stream().map(net -> netValues[net]).toList();
        var result = node.behavior.evaluate(node.node.parameters(), inputs, node.state);
        node.state = result.state();
        if (result.outputs().size() != node.drivers.size()) {
            throw new IllegalStateException("Wrong number of outputs: " + node.node.path());
        }
        for (int i = 0; i < node.drivers.size(); i++) {
            int driver = node.drivers.get(i);
            Signal value = result.outputs().get(i);
            requireWidth(value, driverNets.get(driver));
            schedule(driver, value, node.delay);
        }
    }

    /**
     * Schedules a change, unless the driver is already heading to that value.
     *
     * <p>Comparing with the last scheduled value is only correct because each driver has one fixed
     * delay, so its events are created in time order. Variable delays (rise and fall, for instance)
     * would require cancelling pending events.
     */
    private void schedule(int driver, Signal value, int delay) {
        if (value.equals(scheduledValues.get(driver))) {
            return;
        }
        // Computed first: an overflow must not leave a scheduled value without its event.
        var at = delay == 0
                ? new EventQueue.Instant(time, Math.incrementExact(delta))
                : new EventQueue.Instant(Math.addExact(time, delay), 0);
        scheduledValues.set(driver, value);
        queue.schedule(at, driver, value);
    }

    private <S> RuntimeNode<S> addNode(SimNode node, ComponentBehavior<S> behavior) {
        if (behavior == null) {
            throw new IllegalArgumentException("No behavior for " + node.typeId());
        }
        var drivers = new ArrayList<Integer>();
        for (int net : node.outputs()) {
            drivers.add(addDriver(net, Signal.filled(netlist.width(net), LogicValue.X)));
        }
        int delay = node.parameters().values().containsKey("delay") ? node.parameters().intValue("delay") : 1;
        var runtime = new RuntimeNode<>(node, behavior, delay, drivers);
        node.inputs().stream().distinct().forEach(net -> netReaders.get(net).add(runtime));
        return runtime;
    }

    private int addDriver(int net, Signal initial) {
        int driver = driverNets.size();
        driverNets.add(net);
        driverValues.add(initial);
        scheduledValues.add(initial);
        netDrivers.get(net).add(driver);
        return driver;
    }

    private Signal resolve(int net) {
        Signal value = Signal.filled(netlist.width(net), LogicValue.Z);
        for (int driver : netDrivers.get(net)) {
            value = value.resolve(driverValues.get(driver));
        }
        return value;
    }

    private void requireWidth(Signal value, int net) {
        if (value.width() != netlist.width(net)) {
            throw new IllegalArgumentException(
                    "Expected " + netlist.width(net) + " bits, got " + value.width());
        }
    }

    private static int require(OptionalInt net, InstancePath scope, Object name) {
        return net.orElseThrow(() -> new IllegalArgumentException("Nothing at " + scope + ": " + name));
    }

    private static final class RuntimeNode<S> {
        private final SimNode node;
        private final ComponentBehavior<S> behavior;
        private final int delay;
        private final List<Integer> drivers;
        private S state;

        RuntimeNode(SimNode node, ComponentBehavior<S> behavior, int delay, List<Integer> drivers) {
            this.node = node;
            this.behavior = behavior;
            this.delay = delay;
            this.drivers = drivers;
            this.state = behavior.initialState(node.parameters());
        }
    }
}
