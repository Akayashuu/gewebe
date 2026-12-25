package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.style.Style;
import java.util.List;
import java.util.Map;

record Inherited(
        Style style, Map<String, String> variables, double rootLetters, List<Film> films) {}
