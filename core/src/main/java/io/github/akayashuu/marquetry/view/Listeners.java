package io.github.akayashuu.marquetry.view;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.sheet.Selector;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class Listeners {
    private record Listener(Signal signal, Selector selector, Consumer<Event> action) {}

    private final List<Listener> listeners = new ArrayList<>();
    private final List<Consumer<Event>> ears = new ArrayList<>();

    void add(Signal signal, Selector selector, Consumer<Event> action) {
        listeners.add(new Listener(signal, selector, action));
    }

    void add(Consumer<Event> ear) {
        ears.add(ear);
    }

    void tell(Event event) {
        List.copyOf(ears).forEach(ear -> ear.accept(event));
        List<Element> heard = new ArrayList<>(List.of(event.element()));
        if (event.signal().climbs()) {
            heard.addAll(event.element().ancestors());
        }
        for (Element element : heard) {
            for (Listener listener : List.copyOf(listeners)) {
                if (listener.signal == event.signal() && listener.selector.matches(element)) {
                    listener.action.accept(event);
                }
            }
        }
    }
}
