package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import java.util.List;

record Sign(String tag, String id, List<String> classes) {
    static Sign of(Element element) {
        return new Sign(element.tag(), element.attribute("id").orElse(""), element.classes());
    }
}
