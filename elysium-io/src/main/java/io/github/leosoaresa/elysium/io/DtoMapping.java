package io.github.leosoaresa.elysium.io;

import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.Net;
import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.layout.CircuitLayout;
import io.github.leosoaresa.elysium.model.layout.ComponentPlacement;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** From the model to the shape of the files. */
final class DtoMapping {

    /** By component and then port, which is not the order of the joined "component/port". */
    private static final Comparator<PinRef> PIN_ORDER =
            Comparator.comparing((PinRef pin) -> pin.component().value()).thenComparing(PinRef::port);

    private DtoMapping() {
    }

    static Dto.CircuitFile toFile(Circuit circuit, CircuitLayout layout) {
        return new Dto.CircuitFile(
                Dto.FORMAT_VERSION,
                circuit.id().value(),
                circuit.name(),
                circuit.components().values().stream().map(DtoMapping::component).toList(),
                circuit.nets().values().stream().map(DtoMapping::net).toList(),
                layout.isEmpty() ? null : layout(circuit, layout));
    }

    private static Dto.Component component(ComponentInstance instance) {
        String type = null;
        String circuit = null;
        switch (instance.ref()) {
            case ComponentRef.Builtin(String typeId) -> type = typeId;
            case ComponentRef.Subcircuit(var circuitId) -> circuit = circuitId.value();
        }
        var params = new LinkedHashMap<String, Object>();
        instance.params().forEach((name, value) -> params.put(name, plain(value)));
        return new Dto.Component(instance.id().value(), instance.label(), type, circuit, params);
    }

    private static Object plain(ParamValue value) {
        return switch (value) {
            case ParamValue.IntValue(long number) -> number;
            case ParamValue.BoolValue(boolean flag) -> flag;
            case ParamValue.ChoiceValue(String choice) -> choice;
        };
    }

    private static Dto.Net net(Net net) {
        var pins = net.pins().stream()
                .sorted(PIN_ORDER)
                .map(pin -> pin.component().value() + "/" + pin.port())
                .toList();
        return new Dto.Net(net.id().value(), net.name(), pins);
    }

    /** Placements follow the order of the components, not the order in which they were made. */
    private static Dto.Layout layout(Circuit circuit, CircuitLayout layout) {
        Map<?, ComponentPlacement> placements = layout.placements();
        var components = circuit.components().keySet().stream()
                .map(id -> {
                    ComponentPlacement placement = placements.get(id);
                    return placement == null ? null : new Dto.Placement(id.value(), placement.x(), placement.y(),
                            placement.rotation().degrees(), placement.mirrored());
                })
                .filter(Objects::nonNull)
                .toList();
        var notes = layout.annotations().stream()
                .map(note -> new Dto.Note(note.text(), note.x(), note.y()))
                .toList();
        return new Dto.Layout(components, notes);
    }
}
