package dev.vsk.vitrail.view;

import dev.vsk.vitrail.dom.Element;

/** Something that happened, with the place in the element as shares from 0 to 1. */
public record Event(Signal signal, Element element, double across, double down) {}
