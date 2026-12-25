package dev.vsk.vitrail.showcase;

import dev.vsk.vitrail.dom.Element;
import dev.vsk.vitrail.dom.Node;
import dev.vsk.vitrail.dom.Text;
import dev.vsk.vitrail.source.SyntaxException;
import dev.vsk.vitrail.view.Event;
import dev.vsk.vitrail.view.Signal;
import dev.vsk.vitrail.view.View;
import java.util.List;
import java.util.Locale;

final class Shop {
    private static final int START = 240;
    private static final int PRICE = 70;
    private static final String PICKED = "picked";

    private int energy = START;

    static void open(View view, Runnable close) throws SyntaxException {
        Shop shop = new Shop();
        Element list = view.find("#list").orElseThrow();
        Element name = view.find("#name").orElseThrow();
        Element portrait = view.find("#portrait").orElseThrow();
        Element balance = view.find("#energy").orElseThrow();
        view.on(Signal.CLICK, "#close", event -> close.run());
        view.on(Signal.CLICK, "#buy", event -> shop.buy(balance));
        view.on(Signal.INPUT, "#search", event -> filter(list, event));
        view.on(Signal.CLICK, ".tab", event -> choose(event.element(), "on"));
        view.on(
                Signal.CLICK,
                ".card",
                event -> {
                    Element card = card(event.element());
                    choose(card, PICKED);
                    name.write(title(card));
                    card.elements()
                            .getFirst()
                            .attribute("src")
                            .ifPresent(source -> portrait.set("src", source));
                });
    }

    private void buy(Element balance) {
        energy = Math.max(0, energy - PRICE);
        balance.write(energy + " énergie");
    }

    private static void filter(Element list, Event event) {
        String wanted = lower(event.element().attribute("value").orElse(""));
        for (Element card : list.elements()) {
            card.set("style", lower(title(card)).contains(wanted) ? "" : "display: none");
        }
    }

    private static Element card(Element inside) {
        Element card = inside;
        while (!card.classes().contains("card")) {
            card = card.parent().orElseThrow();
        }
        return card;
    }

    private static void choose(Element chosen, String mark) {
        List<Element> siblings = chosen.parent().map(Element::elements).orElse(List.of());
        siblings.forEach(sibling -> sibling.unmark(mark));
        chosen.mark(mark);
    }

    private static String title(Element card) {
        for (Element child : card.elements()) {
            Node first = child.children().isEmpty() ? child : child.children().getFirst();
            if (first instanceof Text text) {
                return text.words();
            }
        }
        return "";
    }

    private static String lower(String words) {
        return words.toLowerCase(Locale.ROOT);
    }
}
