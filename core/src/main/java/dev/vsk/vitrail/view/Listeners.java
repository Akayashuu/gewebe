package dev.vsk.vitrail.view;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.style.Selector;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

final class Listeners {
    private record Listener(Signal signal, Selector selector, Consumer<Event> action) {}

    private final List<Listener> listeners = new ArrayList<>();

    void add(Signal signal, Selector selector, Consumer<Event> action) {
        listeners.add(new Listener(signal, selector, action));
    }

    void tell(Event event) {
        Optional<Element> heard = Optional.of(event.element());
        while (heard.isPresent()) {
            Element element = heard.get();
            for (Listener listener : List.copyOf(listeners)) {
                if (listener.signal == event.signal() && listener.selector.matches(element)) {
                    listener.action.accept(event);
                }
            }
            heard = climbs(event.signal()) ? element.parent() : Optional.empty();
        }
    }

    private static boolean climbs(Signal signal) {
        return signal != Signal.ENTER && signal != Signal.LEAVE;
    }
}
