(outside) => {
  "use strict";
  const global = globalThis;
  const { ask, inspect, canvas } = outside;
  const SWEEP = 512;
  const held = new Map();
  const faded = new Map();
  const wanted = new Set();
  const listeners = new WeakMap();
  const compiled = new Map();
  const timers = new Map();
  const queries = [];
  const freed = [];
  let frames = [];
  let limit = SWEEP;
  let clock = 0;
  let last = 0;

  const camel = (name) => name.replace(/-([a-z])/g, (_, letter) => letter.toUpperCase());
  const kebab = (name) =>
    name.startsWith("--") ? name : name.replace(/[A-Z]/g, (letter) => `-${letter.toLowerCase()}`);

  const describe = (error) =>
    error instanceof Error ? (error.stack || `${error.name}: ${error.message}`) : inspect(error);

  function complain(error) {
    const event = new ErrorEvent("error", { error, message: String(error?.message ?? error) });
    send(windowTarget, event, [windowTarget]);
    if (!event.defaultPrevented) {
      ask("log", "ERROR", describe(error));
    }
  }

  function guarded(call, self, ...given) {
    try {
      return call.apply(self, given);
    } catch (error) {
      complain(error);
      return undefined;
    }
  }

  const registry = new FinalizationRegistry((id) => {
    if (faded.get(id)?.deref() === undefined) {
      faded.delete(id);
      freed.push(id);
    }
  });

  function wrap(pair) {
    if (pair === null || pair === undefined) {
      return null;
    }
    const [id, tag] = pair;
    const known = held.get(id);
    if (known) {
      return known;
    }
    const weak = faded.get(id)?.deref();
    if (weak) {
      revive(weak);
      return weak;
    }
    const node = tag === null ? new Text(KEY, id) : new (kinds[tag] ?? HTMLElement)(KEY, id, tag);
    held.set(id, node);
    return node;
  }

  function revive(node) {
    for (const one of node.group ?? [node]) {
      registry.unregister(one);
      faded.delete(one.key);
      held.set(one.key, one);
      one.group = undefined;
    }
  }

  function sweep() {
    if (freed.length > 0) {
      ask("free", freed.splice(0));
    }
    if (held.size < limit) {
      return;
    }
    for (const ids of ask("loose", [...held.keys()])) {
      const group = ids.map((id) => held.get(id));
      for (const node of group) {
        node.group = group;
        held.delete(node.key);
        faded.set(node.key, new WeakRef(node));
        registry.register(node, node.key, node);
      }
    }
    limit = Math.max(SWEEP, held.size * 2);
  }

  const KEY = Symbol("node");

  function own(key) {
    if (key !== KEY) {
      throw new TypeError("Illegal constructor");
    }
  }

  function want(type) {
    if (!wanted.has(type)) {
      wanted.add(type);
      ask("want", type);
    }
  }

  class EventTarget {
    addEventListener(type, listener, options) {
      if (!listener) {
        return;
      }
      const capture = typeof options === "object" ? !!options?.capture : !!options;
      const all = listeners.get(this) ?? new Map();
      listeners.set(this, all);
      const same = all.get(type) ?? [];
      if (same.some((one) => one.listener === listener && one.capture === capture)) {
        return;
      }
      const once = typeof options === "object" && !!options?.once;
      all.set(type, [...same, { listener, capture, once }]);
      options?.signal?.addEventListener("abort", () =>
        this.removeEventListener(type, listener, options),
      );
      want(type);
    }

    removeEventListener(type, listener, options) {
      const capture = typeof options === "object" ? !!options?.capture : !!options;
      const all = listeners.get(this);
      const same = all?.get(type);
      if (same) {
        all.set(
          type,
          same.filter((one) => one.listener !== listener || one.capture !== capture),
        );
      }
    }

    dispatchEvent(event) {
      return send(this, event, route(this));
    }
  }

  function route(target) {
    if (!(target instanceof Node)) {
      return target === document ? [document, windowTarget] : [target];
    }
    if (target === document) {
      return [document, windowTarget];
    }
    const nodes = ask("path", target.key).map(wrap);
    return nodes.at(-1) === document.documentElement ? [...nodes, document, windowTarget] : nodes;
  }

  function inline(target, type) {
    const name = `on${type}`;
    const set = target === windowTarget ? global[name] : target[name];
    if (typeof set === "function") {
      return set;
    }
    if (!(target instanceof Element)) {
      return null;
    }
    const code = target.getAttribute(name);
    if (code === null) {
      return null;
    }
    if (!compiled.has(code)) {
      try {
        compiled.set(code, new Function("event", code));
      } catch (error) {
        compiled.set(code, null);
        complain(error);
      }
    }
    return compiled.get(code);
  }

  function hear(target, event, capture) {
    event.currentTarget = target === windowTarget ? global : target;
    for (const one of listeners.get(target)?.get(event.type) ?? []) {
      if (one.capture === capture && !event.halted) {
        if (one.once) {
          target.removeEventListener(event.type, one.listener, one.capture);
        }
        const direct = typeof one.listener === "function";
        guarded(
          direct ? one.listener : one.listener.handleEvent,
          direct ? event.currentTarget : one.listener,
          event,
        );
      }
    }
    if (!capture && !event.halted) {
      const handler = inline(target, event.type);
      if (handler && guarded(handler, event.currentTarget, event) === false) {
        event.preventDefault();
      }
    }
  }

  function send(target, event, path) {
    event.target ??= target === windowTarget ? global : target;
    event.path = path;
    for (let at = path.length - 1; at > 0 && !event.stopped; at--) {
      event.eventPhase = 1;
      hear(path[at], event, true);
    }
    event.eventPhase = 2;
    if (!event.stopped) {
      hear(target, event, true);
      hear(target, event, false);
    }
    for (let at = 1; at < path.length && event.bubbles && !event.stopped; at++) {
      event.eventPhase = 3;
      hear(path[at], event, false);
    }
    event.eventPhase = 0;
    event.currentTarget = null;
    return !event.defaultPrevented;
  }

  class Event {
    constructor(type, options = {}) {
      this.type = String(type);
      this.bubbles = !!options.bubbles;
      this.cancelable = !!options.cancelable;
      this.composed = !!options.composed;
      this.defaultPrevented = false;
      this.isTrusted = false;
      this.timeStamp = clock;
      this.target = null;
      this.currentTarget = null;
      this.eventPhase = 0;
      this.stopped = false;
      this.halted = false;
      this.path = [];
      for (const [name, value] of Object.entries(this.constructor.extra ?? {})) {
        this[name] = options[name] ?? value;
      }
    }

    get srcElement() {
      return this.target;
    }

    get cancelBubble() {
      return this.stopped;
    }

    set cancelBubble(value) {
      this.stopped ||= !!value;
    }

    get returnValue() {
      return !this.defaultPrevented;
    }

    preventDefault() {
      this.defaultPrevented ||= this.cancelable;
    }

    stopPropagation() {
      this.stopped = true;
    }

    stopImmediatePropagation() {
      this.stopped = true;
      this.halted = true;
    }

    composedPath() {
      return this.path.map((one) => (one === windowTarget ? global : one));
    }
  }

  const held_keys = { ctrlKey: false, shiftKey: false, altKey: false, metaKey: false };

  class CustomEvent extends Event {
    static extra = { detail: null };
  }

  class ErrorEvent extends Event {
    static extra = { message: "", error: null };
  }

  class UIEvent extends Event {
    static extra = { detail: 0 };
  }

  class MouseEvent extends UIEvent {
    static extra = {
      ...held_keys,
      detail: 0,
      clientX: 0,
      clientY: 0,
      button: 0,
      buttons: 0,
      relatedTarget: null,
    };

    get x() {
      return this.clientX;
    }

    get y() {
      return this.clientY;
    }

    get pageX() {
      return this.clientX;
    }

    get pageY() {
      return this.clientY;
    }

    get screenX() {
      return this.clientX;
    }

    get screenY() {
      return this.clientY;
    }

    get offsetX() {
      return this.clientX - (this.target.getBoundingClientRect?.().left ?? 0);
    }

    get offsetY() {
      return this.clientY - (this.target.getBoundingClientRect?.().top ?? 0);
    }

    getModifierState(name) {
      return !!this[{ Control: "ctrlKey", Shift: "shiftKey", Alt: "altKey" }[name]];
    }
  }

  class PointerEvent extends MouseEvent {
    static extra = {
      ...MouseEvent.extra,
      pointerId: 1,
      pointerType: "mouse",
      isPrimary: true,
      pressure: 0,
    };
  }

  class WheelEvent extends MouseEvent {
    static extra = { ...MouseEvent.extra, deltaX: 0, deltaY: 0, deltaZ: 0, deltaMode: 0 };
  }

  class KeyboardEvent extends UIEvent {
    static extra = { ...held_keys, detail: 0, key: "", code: "", repeat: false };

    get keyCode() {
      const known = { Enter: 13, Escape: 27, Tab: 9, Backspace: 8, Delete: 46, " ": 32 };
      const arrows = { ArrowLeft: 37, ArrowUp: 38, ArrowRight: 39, ArrowDown: 40 };
      const letter = this.key.length === 1 ? this.key.toUpperCase().charCodeAt(0) : 0;
      return known[this.key] ?? arrows[this.key] ?? letter;
    }

    get which() {
      return this.keyCode;
    }
  }

  class InputEvent extends UIEvent {
    static extra = { detail: 0, data: null, inputType: "" };
  }

  class FocusEvent extends UIEvent {
    static extra = { detail: 0, relatedTarget: null };
  }

  class SubmitEvent extends Event {
    static extra = { submitter: null };
  }

  class TransitionEvent extends Event {
    static extra = { propertyName: "", elapsedTime: 0 };
  }

  class AnimationEvent extends Event {
    static extra = { animationName: "", elapsedTime: 0 };
  }

  const shapes = {
    mouse: MouseEvent,
    pointer: PointerEvent,
    wheel: WheelEvent,
    key: KeyboardEvent,
    input: InputEvent,
    focus: FocusEvent,
    submit: SubmitEvent,
    transition: TransitionEvent,
    animation: AnimationEvent,
    plain: Event,
  };

  function loose(nodes) {
    return nodes.flatMap((node) => {
      if (!(node instanceof Node)) {
        return [new Text(String(node))];
      }
      return node instanceof DocumentFragment ? node.childNodes : [node];
    });
  }

  const observers = new Set();

  function note(target, change) {
    if (observers.size === 0) {
      return;
    }
    const above = ask("path", target.key).map(wrap);
    if (above.at(-1) === document.documentElement) {
      above.push(document);
    }
    for (const observer of observers) {
      observer.see(target, above, change);
    }
  }

  class MutationObserver {
    #call;
    #watched = new Map();
    #records = [];
    #told = false;

    constructor(call) {
      this.#call = call;
    }

    observe(target, options = {}) {
      const attributes =
        options.attributes ?? !!(options.attributeOldValue || options.attributeFilter);
      const characterData = options.characterData ?? !!options.characterDataOldValue;
      if (!attributes && !characterData && !options.childList) {
        throw new TypeError("a MutationObserver needs something to observe");
      }
      this.#watched.set(target, { ...options, attributes, characterData });
      observers.add(this);
    }

    disconnect() {
      this.#watched.clear();
      this.#records = [];
      observers.delete(this);
    }

    takeRecords() {
      return this.#records.splice(0);
    }

    see(target, above, change) {
      let wanted = false;
      let old = false;
      for (const [node, options] of this.#watched) {
        const near = node === target || (options.subtree && above.includes(node));
        const { attributeFilter: names } = options;
        if (near && options[change.type] && (names?.includes(change.attributeName) ?? true)) {
          wanted = true;
          old ||= !!options[`${change.type.replace(/s$/, "")}OldValue`];
        }
      }
      if (!wanted) {
        return;
      }
      this.#records.push({
        target,
        addedNodes: [],
        removedNodes: [],
        previousSibling: null,
        nextSibling: null,
        attributeName: null,
        attributeNamespace: null,
        ...change,
        oldValue: old ? change.oldValue : null,
      });
      if (!this.#told) {
        this.#told = true;
        Promise.resolve().then(() => {
          this.#told = false;
          const records = this.takeRecords();
          if (records.length > 0) {
            guarded(this.#call, this, records, this);
          }
        });
      }
    }
  }

  const sizers = new Set();

  class ResizeObserver {
    #call;
    #watched = new Set();

    constructor(call) {
      this.#call = call;
    }

    observe(target) {
      this.#watched.add(target);
      sizers.add(this);
      ask("watch", target.key);
    }

    unobserve(target) {
      this.#watched.delete(target);
      if (![...sizers].some((one) => one.#watched.has(target))) {
        ask("unwatch", target.key);
      }
    }

    disconnect() {
      sizers.delete(this);
      [...this.#watched].forEach((target) => this.unobserve(target));
    }

    static see(changes) {
      const entries = changes.map(([pair, width, height, left, top, wide, tall]) => ({
        target: wrap(pair),
        contentRect: new DOMRect(left, top, width, height),
        contentBoxSize: [{ inlineSize: width, blockSize: height }],
        borderBoxSize: [{ inlineSize: wide, blockSize: tall }],
        devicePixelContentBoxSize: [{ inlineSize: width, blockSize: height }],
      }));
      for (const one of [...sizers]) {
        const own = entries.filter((entry) => one.#watched.has(entry.target));
        if (own.length > 0) {
          guarded(one.#call, one, own, one);
        }
      }
    }
  }

  class Node extends EventTarget {
    static ELEMENT_NODE = 1;
    static TEXT_NODE = 3;
    static COMMENT_NODE = 8;
    static DOCUMENT_NODE = 9;
    static DOCUMENT_FRAGMENT_NODE = 11;

    constructor(id) {
      super();
      this.key = id;
      Object.defineProperty(this, "key", { enumerable: false });
      Object.defineProperty(this, "group", { enumerable: false, writable: true, value: undefined });
    }

    get ownerDocument() {
      return document;
    }

    get parentNode() {
      const parent = wrap(ask("parent", this.key));
      return parent === null && this === document.documentElement ? document : parent;
    }

    get parentElement() {
      return wrap(ask("parent", this.key));
    }

    get childNodes() {
      return ask("children", this.key).map(wrap);
    }

    get firstChild() {
      return wrap(ask("child", this.key, 0));
    }

    get lastChild() {
      return wrap(ask("child", this.key, -1));
    }

    get nextSibling() {
      return wrap(ask("sibling", this.key, 1));
    }

    get previousSibling() {
      return wrap(ask("sibling", this.key, -1));
    }

    get isConnected() {
      return ask("connected", this.key);
    }

    get textContent() {
      return ask("read", this.key);
    }

    set textContent(text) {
      const words = text === null ? "" : String(text);
      if (observers.size === 0) {
        ask("write", this.key, words);
        return;
      }
      if (this instanceof Text) {
        const oldValue = this.textContent;
        ask("write", this.key, words);
        note(this, { type: "characterData", oldValue });
        return;
      }
      const removedNodes = this.childNodes;
      ask("write", this.key, words);
      const addedNodes = this.childNodes;
      if (removedNodes.length + addedNodes.length > 0) {
        note(this, { type: "childList", addedNodes, removedNodes });
      }
    }

    getRootNode() {
      return this.isConnected ? document : ask("path", this.key).map(wrap).at(-1);
    }

    hasChildNodes() {
      return this.firstChild !== null;
    }

    contains(node) {
      return node instanceof Node && ask("contains", this.key, node.key);
    }

    isSameNode(node) {
      return this === node;
    }

    insertBefore(node, before) {
      for (const one of loose([node])) {
        if (observers.size === 0) {
          ask("insert", this.key, one.key, before?.key ?? -1);
        } else {
          one.remove();
          ask("insert", this.key, one.key, before?.key ?? -1);
          note(this, {
            type: "childList",
            addedNodes: [one],
            previousSibling: one.previousSibling,
            nextSibling: before ?? null,
          });
        }
      }
      return node;
    }

    appendChild(node) {
      return this.insertBefore(node, null);
    }

    append(...nodes) {
      loose(nodes).forEach((node) => this.insertBefore(node, null));
    }

    prepend(...nodes) {
      const first = this.firstChild;
      loose(nodes).forEach((node) => this.insertBefore(node, first));
    }

    replaceChildren(...nodes) {
      this.textContent = "";
      this.append(...nodes);
    }

    removeChild(node) {
      if (node?.parentNode !== this) {
        throw new Error("the node to be removed is not a child of this node");
      }
      node.remove();
      return node;
    }

    replaceChild(node, old) {
      this.insertBefore(node, old);
      return this.removeChild(old);
    }

    remove() {
      const parent = observers.size === 0 ? null : this.parentElement;
      if (parent === null) {
        ask("detach", this.key);
        return;
      }
      const { previousSibling, nextSibling } = this;
      ask("detach", this.key);
      note(parent, { type: "childList", removedNodes: [this], previousSibling, nextSibling });
    }

    before(...nodes) {
      const parent = this.parentNode;
      loose(nodes).forEach((node) => parent.insertBefore(node, this));
    }

    after(...nodes) {
      const parent = this.parentNode;
      const next = this.nextSibling;
      loose(nodes).forEach((node) => parent.insertBefore(node, next));
    }

    replaceWith(...nodes) {
      this.before(...nodes);
      this.remove();
    }

    cloneNode(deep = false) {
      return wrap(ask("copy", this.key, !!deep));
    }

    normalize() {}
  }

  class Text extends Node {
    constructor(key, id) {
      super(key === KEY ? id : ask("words", String(key ?? ""))[0]);
      if (key !== KEY) {
        held.set(this.key, this);
      }
    }

    get nodeType() {
      return 3;
    }

    get nodeName() {
      return "#text";
    }

    get data() {
      return this.textContent;
    }

    set data(text) {
      this.textContent = text;
    }

    get nodeValue() {
      return this.textContent;
    }

    set nodeValue(text) {
      this.textContent = text;
    }

    get length() {
      return this.textContent.length;
    }
  }

  class DOMTokenList {
    #owner;

    constructor(owner) {
      this.#owner = owner;
    }

    get value() {
      return this.#owner.className;
    }

    set value(text) {
      this.#owner.className = text;
    }

    get length() {
      return [...this].length;
    }

    [Symbol.iterator]() {
      const all = this.value.split(/\s+/).filter(Boolean);
      return new Set(all)[Symbol.iterator]();
    }

    item(rank) {
      return [...this][rank] ?? null;
    }

    contains(name) {
      return [...this].includes(name);
    }

    add(...names) {
      this.#write([...new Set([...this, ...names])]);
    }

    remove(...names) {
      this.#write([...this].filter((name) => !names.includes(name)));
    }

    toggle(name, force) {
      const on = force ?? !this.contains(name);
      if (on) {
        this.add(name);
      } else {
        this.remove(name);
      }
      return on;
    }

    replace(old, name) {
      const found = this.contains(old);
      this.#write([...this].map((one) => (one === old ? name : one)));
      return found;
    }

    forEach(call, self) {
      [...this].forEach(call, self);
    }

    toString() {
      return this.value;
    }

    #write(names) {
      const text = names.join(" ");
      if (text !== this.value) {
        this.value = text;
      }
    }
  }

  function declarations(text) {
    const found = new Map();
    for (const [, name, value] of (text ?? "").matchAll(
      /([\w-]+)\s*:\s*((?:\([^()]*(?:\([^()]*\)[^()]*)*\)|"[^"]*"|'[^']*'|[^;])*)/g,
    )) {
      found.set(name, value.trim());
    }
    return found;
  }

  function styles(owner) {
    const read = () => declarations(owner.getAttribute("style"));
    const write = (all) =>
      owner.setAttribute("style", [...all].map(([name, value]) => `${name}: ${value}`).join("; "));
    const methods = {
      setProperty(name, value, priority = "") {
        const all = read();
        if (value === null || value === "") {
          all.delete(name);
        } else {
          all.set(name, priority ? `${value} !${priority}` : String(value));
        }
        write(all);
      },
      getPropertyValue: (name) => read().get(name) ?? "",
      removeProperty(name) {
        const before = methods.getPropertyValue(name);
        methods.setProperty(name, "");
        return before;
      },
    };
    return new Proxy(methods, {
      get(_, name) {
        if (typeof name !== "string" || name in methods) {
          return methods[name];
        }
        return name === "cssText"
          ? (owner.getAttribute("style") ?? "")
          : methods.getPropertyValue(name === "cssFloat" ? "float" : kebab(name));
      },
      set(_, name, value) {
        if (name === "cssText") {
          owner.setAttribute("style", value);
        } else {
          methods.setProperty(kebab(name), value);
        }
        return true;
      },
      has: () => true,
    });
  }

  function dataset(owner) {
    const attribute = (name) => `data-${kebab(name)}`;
    return new Proxy(Object.create(null), {
      get: (_, name) =>
        typeof name === "string" ? (owner.getAttribute(attribute(name)) ?? undefined) : undefined,
      set(_, name, value) {
        owner.setAttribute(attribute(name), value);
        return true;
      },
      has: (_, name) => owner.hasAttribute(attribute(name)),
      deleteProperty(_, name) {
        owner.removeAttribute(attribute(name));
        return true;
      },
      ownKeys: () =>
        owner
          .getAttributeNames()
          .filter((name) => name.startsWith("data-"))
          .map((name) => camel(name.slice(5))),
      getOwnPropertyDescriptor: (_, name) => ({
        configurable: true,
        enumerable: true,
        value: owner.getAttribute(attribute(name)),
      }),
    });
  }

  class DOMRect {
    constructor(x = 0, y = 0, width = 0, height = 0) {
      Object.assign(this, { x, y, width, height });
      Object.assign(this, { left: x, top: y, right: x + width, bottom: y + height });
    }
  }

  class Element extends Node {
    #classes;
    #style;
    #dataset;

    constructor(key, id, tag) {
      own(key);
      super(id);
      Object.defineProperty(this, "localName", { value: tag });
    }

    get nodeType() {
      return 1;
    }

    get nodeName() {
      return this.tagName;
    }

    get tagName() {
      return this.localName.toUpperCase();
    }

    get namespaceURI() {
      return "http://www.w3.org/1999/xhtml";
    }

    get classList() {
      return (this.#classes ??= new DOMTokenList(this));
    }

    get style() {
      return (this.#style ??= styles(this));
    }

    set style(text) {
      this.setAttribute("style", text);
    }

    get dataset() {
      return (this.#dataset ??= dataset(this));
    }

    get className() {
      return this.getAttribute("class") ?? "";
    }

    set className(text) {
      this.setAttribute("class", text);
    }

    get attributes() {
      return this.getAttributeNames().map((name) => ({ name, value: this.getAttribute(name) }));
    }

    getAttributeNames() {
      return ask("names", this.key);
    }

    getAttribute(name) {
      return ask("attribute", this.key, String(name).toLowerCase());
    }

    setAttribute(name, value) {
      const key = String(name).toLowerCase();
      if (key.startsWith("on")) {
        want(key.slice(2));
      }
      const oldValue = observers.size === 0 ? null : this.getAttribute(key);
      ask("set", this.key, key, String(value));
      note(this, { type: "attributes", attributeName: key, oldValue });
    }

    removeAttribute(name) {
      const key = String(name).toLowerCase();
      const oldValue = observers.size === 0 ? null : this.getAttribute(key);
      ask("unset", this.key, key);
      if (oldValue !== null) {
        note(this, { type: "attributes", attributeName: key, oldValue });
      }
    }

    hasAttribute(name) {
      return this.getAttribute(name) !== null;
    }

    toggleAttribute(name, force) {
      const on = force ?? !this.hasAttribute(name);
      if (on) {
        this.setAttribute(name, "");
      } else {
        this.removeAttribute(name);
      }
      return on;
    }

    get children() {
      return this.childNodes.filter((node) => node instanceof Element);
    }

    get childElementCount() {
      return this.children.length;
    }

    get firstElementChild() {
      return this.children[0] ?? null;
    }

    get lastElementChild() {
      return this.children.at(-1) ?? null;
    }

    get nextElementSibling() {
      let next = this.nextSibling;
      while (next && !(next instanceof Element)) {
        next = next.nextSibling;
      }
      return next;
    }

    get previousElementSibling() {
      let previous = this.previousSibling;
      while (previous && !(previous instanceof Element)) {
        previous = previous.previousSibling;
      }
      return previous;
    }

    get innerText() {
      return this.textContent;
    }

    set innerText(text) {
      this.textContent = text;
    }

    get innerHTML() {
      return ask("inside", this.key);
    }

    set innerHTML(markup) {
      this.textContent = "";
      this.append(...fragment(markup));
    }

    get outerHTML() {
      return ask("outside", this.key);
    }

    set outerHTML(markup) {
      this.replaceWith(...fragment(markup));
    }

    insertAdjacentHTML(place, markup) {
      this.#beside(place, fragment(markup));
    }

    insertAdjacentElement(place, element) {
      this.#beside(place, [element]);
      return element;
    }

    insertAdjacentText(place, text) {
      this.#beside(place, [String(text)]);
    }

    #beside(place, nodes) {
      const sides = {
        beforebegin: () => this.before(...nodes),
        afterbegin: () => this.prepend(...nodes),
        beforeend: () => this.append(...nodes),
        afterend: () => this.after(...nodes),
      };
      sides[place.toLowerCase()]();
    }

    querySelector(selector) {
      return wrap(ask("find", this.key, selector));
    }

    querySelectorAll(selector) {
      return ask("all", this.key, selector).map(wrap);
    }

    getElementsByClassName(names) {
      return this.querySelectorAll(
        names
          .trim()
          .split(/\s+/)
          .map((name) => `.${name}`)
          .join(""),
      );
    }

    getElementsByTagName(tag) {
      return this.querySelectorAll(tag.toLowerCase());
    }

    matches(selector) {
      return ask("matches", this.key, selector);
    }

    closest(selector) {
      return wrap(ask("closest", this.key, selector));
    }

    getBoundingClientRect() {
      return new DOMRect(...ask("box", this.key));
    }

    getClientRects() {
      return [this.getBoundingClientRect()];
    }

    #measure(name) {
      return ask("measure", this.key)[name];
    }

    get offsetWidth() {
      return Math.round(this.getBoundingClientRect().width);
    }

    get offsetHeight() {
      return Math.round(this.getBoundingClientRect().height);
    }

    get offsetParent() {
      return this.parentElement;
    }

    get offsetLeft() {
      const parent = this.offsetParent?.getBoundingClientRect().left ?? 0;
      return Math.round(this.getBoundingClientRect().left - parent);
    }

    get offsetTop() {
      const parent = this.offsetParent?.getBoundingClientRect().top ?? 0;
      return Math.round(this.getBoundingClientRect().top - parent);
    }

    get clientWidth() {
      return this.#measure("width");
    }

    get clientHeight() {
      return this.#measure("height");
    }

    get scrollWidth() {
      return this.#measure("wide");
    }

    get scrollHeight() {
      return this.#measure("tall");
    }

    get scrollLeft() {
      return this.#measure("left");
    }

    set scrollLeft(left) {
      this.scrollTo(left, this.scrollTop);
    }

    get scrollTop() {
      return this.#measure("top");
    }

    set scrollTop(top) {
      this.scrollTo(this.scrollLeft, top);
    }

    scrollTo(x, y) {
      const options = typeof x === "object";
      const left = options ? (x.left ?? this.scrollLeft) : x;
      const top = options ? (x.top ?? this.scrollTop) : y;
      ask("scroll", this.key, Number(left), Number(top));
    }

    scroll(x, y) {
      this.scrollTo(x, y);
    }

    scrollBy(x, y) {
      const options = typeof x === "object";
      const left = options ? (x.left ?? 0) : x;
      const top = options ? (x.top ?? 0) : y;
      this.scrollTo(this.scrollLeft + left, this.scrollTop + top);
    }

    scrollIntoView() {
      ask("reveal", this.key);
    }

    setPointerCapture() {}

    releasePointerCapture() {}

    focus() {
      ask("focus", this.key);
    }

    blur() {
      if (document.activeElement === this) {
        ask("blur");
      }
    }

    click() {
      ask("click", this.key);
    }

    toString() {
      return `[object ${this.constructor.name}]`;
    }
  }

  class HTMLElement extends Element {}

  const texts = {
    id: "id",
    title: "title",
    lang: "lang",
    href: "href",
    src: "src",
    alt: "alt",
    name: "name",
    placeholder: "placeholder",
    htmlFor: "for",
    target: "target",
    rel: "rel",
    min: "min",
    max: "max",
    step: "step",
    pattern: "pattern",
    action: "action",
    method: "method",
    label: "label",
    role: "role",
  };
  const flags = {
    disabled: "disabled",
    hidden: "hidden",
    readOnly: "readonly",
    required: "required",
    multiple: "multiple",
    open: "open",
    autofocus: "autofocus",
    defaultChecked: "checked",
  };
  for (const [name, attribute] of Object.entries(texts)) {
    Object.defineProperty(HTMLElement.prototype, name, {
      configurable: true,
      get() {
        return this.getAttribute(attribute) ?? "";
      },
      set(value) {
        this.setAttribute(attribute, value);
      },
    });
  }
  for (const [name, attribute] of Object.entries(flags)) {
    Object.defineProperty(HTMLElement.prototype, name, {
      configurable: true,
      get() {
        return this.hasAttribute(attribute);
      },
      set(value) {
        this.toggleAttribute(attribute, !!value);
      },
    });
  }
  for (const [name, attribute, usual] of [
    ["tabIndex", "tabindex", -1],
    ["maxLength", "maxlength", -1],
    ["width", "width", 0],
    ["height", "height", 0],
    ["colSpan", "colspan", 1],
    ["rowSpan", "rowspan", 1],
  ]) {
    Object.defineProperty(HTMLElement.prototype, name, {
      configurable: true,
      get() {
        return Number(this.getAttribute(attribute) ?? usual);
      },
      set(value) {
        this.setAttribute(attribute, value);
      },
    });
  }
  const types = [
    "click dblclick contextmenu mousedown mouseup mousemove mouseenter mouseleave mouseover",
    "mouseout pointerdown pointerup pointermove pointerenter pointerleave wheel keydown keyup",
    "load error input change focus blur submit scroll toggle transitionend animationend",
  ]
    .join(" ")
    .split(" ");
  const handlers = new WeakMap();
  for (const type of types) {
    Object.defineProperty(EventTarget.prototype, `on${type}`, {
      configurable: true,
      get() {
        return handlers.get(this)?.[type] ?? null;
      },
      set(handler) {
        const all = handlers.get(this) ?? {};
        all[type] = handler;
        handlers.set(this, all);
        want(type);
      },
    });
  }

  class Field extends HTMLElement {
    get type() {
      const usual = { INPUT: "text", SELECT: "select-one", TEXTAREA: "textarea" }[this.tagName];
      return this.getAttribute("type") ?? usual ?? "submit";
    }

    set type(value) {
      this.setAttribute("type", value);
    }

    get value() {
      return ask("value", this.key);
    }

    set value(value) {
      ask("setValue", this.key, value === null ? "" : String(value));
    }

    get defaultValue() {
      return this.getAttribute("value") ?? "";
    }

    set defaultValue(value) {
      this.setAttribute("value", value);
    }

    get valueAsNumber() {
      return this.value === "" ? NaN : Number(this.value);
    }

    set valueAsNumber(value) {
      this.value = String(value);
    }

    get checked() {
      return ask("checked", this.key);
    }

    set checked(value) {
      ask("check", this.key, !!value);
    }

    get form() {
      return this.closest("form");
    }

    get labels() {
      return this.id === "" ? [] : document.querySelectorAll(`label[for="${this.id}"]`);
    }

    get selectionStart() {
      return Math.min(...ask("selected", this.key));
    }

    set selectionStart(start) {
      this.setSelectionRange(start, Math.max(start, this.selectionEnd));
    }

    get selectionEnd() {
      return Math.max(...ask("selected", this.key));
    }

    set selectionEnd(end) {
      this.setSelectionRange(Math.min(end, this.selectionStart), end);
    }

    setSelectionRange(start, end) {
      ask("select", this.key, start, end);
    }

    select() {
      this.setSelectionRange(0, this.value.length);
    }

    stepUp(count = 1) {
      ask("step", this.key, count);
    }

    stepDown(count = 1) {
      ask("step", this.key, -count);
    }
  }

  class HTMLInputElement extends Field {}
  class HTMLTextAreaElement extends Field {}
  class HTMLButtonElement extends Field {
    get value() {
      return this.getAttribute("value") ?? "";
    }

    set value(value) {
      this.setAttribute("value", value);
    }
  }

  class HTMLSelectElement extends Field {
    get options() {
      return this.querySelectorAll("option");
    }

    get length() {
      return this.options.length;
    }

    get selectedIndex() {
      const chosen = wrap(ask("chosen", this.key));
      return chosen === null ? -1 : this.options.indexOf(chosen);
    }

    set selectedIndex(rank) {
      const option = this.options[rank];
      if (option) {
        ask("choose", this.key, option.key);
      }
    }

    get selectedOptions() {
      const chosen = wrap(ask("chosen", this.key));
      return chosen === null ? [] : [chosen];
    }

    add(option, before = null) {
      this.insertBefore(option, before);
    }
  }

  class HTMLOptionElement extends HTMLElement {
    get value() {
      return this.getAttribute("value") ?? this.text;
    }

    set value(value) {
      this.setAttribute("value", value);
    }

    get text() {
      return this.textContent.trim();
    }

    set text(text) {
      this.textContent = text;
    }

    get index() {
      return this.closest("select")?.options.indexOf(this) ?? 0;
    }

    get selected() {
      return this.closest("select")?.selectedOptions[0] === this;
    }

    set selected(value) {
      const select = this.closest("select");
      if (value && select) {
        ask("choose", select.key, this.key);
      }
    }
  }

  class HTMLFormElement extends HTMLElement {
    get elements() {
      const all = this.querySelectorAll("input, select, textarea, button");
      all.filter((one) => one.name !== "").forEach((one) => (all[one.name] ??= one));
      return all;
    }

    requestSubmit() {
      this.dispatchEvent(new SubmitEvent("submit", { bubbles: true, cancelable: true }));
    }

    submit() {}
  }

  class HTMLDialogElement extends HTMLElement {
    returnValue = "";

    show() {
      this.open = true;
    }

    showModal() {
      this.open = true;
    }

    close(value) {
      if (this.open) {
        this.open = false;
        this.returnValue = value ?? this.returnValue;
        this.dispatchEvent(new Event("close"));
      }
    }
  }

  class HTMLProgressElement extends HTMLElement {
    get value() {
      return Number(this.getAttribute("value") ?? 0);
    }

    set value(value) {
      this.setAttribute("value", value);
    }

    get max() {
      return Number(this.getAttribute("max") ?? 1);
    }

    set max(value) {
      this.setAttribute("max", value);
    }
  }

  class HTMLCanvasElement extends HTMLElement {
    #context = null;

    #size(name, usual) {
      const written = Number.parseInt(this.getAttribute(name) ?? "", 10);
      return written >= 0 ? written : usual;
    }

    #resize(name, value) {
      this.setAttribute(name, Math.max(0, Math.trunc(Number(value) || 0)));
      this.#context?.reset();
    }

    get width() {
      return this.#size("width", 300);
    }

    set width(value) {
      this.#resize("width", value);
    }

    get height() {
      return this.#size("height", 150);
    }

    set height(value) {
      this.#resize("height", value);
    }

    getContext(kind) {
      if (kind !== "2d") {
        return null;
      }
      return (this.#context ??= new canvas.globals.CanvasRenderingContext2D(this));
    }
  }

  class HTMLImageElement extends HTMLElement {
    get naturalWidth() {
      return this.src === "" ? 0 : ask("picture", this.src)[0];
    }

    get naturalHeight() {
      return this.src === "" ? 0 : ask("picture", this.src)[1];
    }

    get complete() {
      return true;
    }

    get width() {
      return this.isConnected ? this.offsetWidth : this.#asked("width", this.naturalWidth);
    }

    set width(value) {
      this.setAttribute("width", value);
    }

    get height() {
      return this.isConnected ? this.offsetHeight : this.#asked("height", this.naturalHeight);
    }

    set height(value) {
      this.setAttribute("height", value);
    }

    get src() {
      return this.getAttribute("src") ?? "";
    }

    set src(source) {
      this.setAttribute("src", source);
      later(() => this.dispatchEvent(new Event("load")), 0, false, []);
    }

    async decode() {}

    #asked(name, usual) {
      return Number(this.getAttribute(name) ?? usual);
    }
  }

  function Image(width, height) {
    const image = document.createElement("img");
    if (width !== undefined) {
      image.width = width;
    }
    if (height !== undefined) {
      image.height = height;
    }
    return image;
  }
  Image.prototype = HTMLImageElement.prototype;

  class HTMLTemplateElement extends HTMLElement {
    #content;

    get content() {
      return (this.#content ??= new DocumentFragment(KEY, this.key));
    }
  }

  class DocumentFragment extends Element {
    constructor(key, id) {
      super(KEY, key === KEY ? id : ask("make", "template")[0], "#document-fragment");
    }

    get nodeType() {
      return 11;
    }

    get nodeName() {
      return "#document-fragment";
    }

    getElementById(id) {
      return this.querySelector(`[id="${id}"]`);
    }

    cloneNode(deep = false) {
      return new DocumentFragment(KEY, ask("copy", this.key, !!deep)[0]);
    }
  }

  const kinds = {
    input: HTMLInputElement,
    textarea: HTMLTextAreaElement,
    button: HTMLButtonElement,
    select: HTMLSelectElement,
    option: HTMLOptionElement,
    form: HTMLFormElement,
    dialog: HTMLDialogElement,
    progress: HTMLProgressElement,
    template: HTMLTemplateElement,
    canvas: HTMLCanvasElement,
    img: HTMLImageElement,
  };

  const fragment = (markup) => ask("fragment", String(markup)).map(wrap);

  class Document extends EventTarget {
    readyState = "loading";
    visibilityState = "visible";
    hidden = false;
    nodeType = 9;
    nodeName = "#document";
    defaultView = global;

    get documentElement() {
      return wrap(ask("root"));
    }

    get head() {
      return this.documentElement.children.find((one) => one.localName === "head") ?? null;
    }

    get body() {
      return this.documentElement.children.find((one) => one.localName === "body") ?? null;
    }

    get children() {
      return [this.documentElement];
    }

    get childNodes() {
      return [this.documentElement];
    }

    get title() {
      return this.querySelector("title")?.textContent ?? "";
    }

    set title(text) {
      const title = this.querySelector("title") ?? this.createElement("title");
      title.textContent = text;
      this.head.append(title);
    }

    get activeElement() {
      return wrap(ask("focused")) ?? this.body;
    }

    get forms() {
      return this.querySelectorAll("form");
    }

    get images() {
      return this.querySelectorAll("img");
    }

    hasFocus() {
      return true;
    }

    getSelection() {
      return selection;
    }

    contains(node) {
      return node === this || this.documentElement.contains(node);
    }

    createElement(tag) {
      return wrap(ask("make", String(tag).toLowerCase()));
    }

    createElementNS(_, tag) {
      return this.createElement(tag);
    }

    createTextNode(text) {
      return new Text(String(text));
    }

    createComment() {
      return new Text("");
    }

    createDocumentFragment() {
      return new DocumentFragment();
    }

    importNode(node, deep) {
      return node.cloneNode(deep);
    }

    getElementById(id) {
      return wrap(ask("named", String(id)));
    }

    getElementsByName(name) {
      return this.querySelectorAll(`[name="${name}"]`);
    }

    getElementsByClassName(names) {
      return this.documentElement.getElementsByClassName(names);
    }

    getElementsByTagName(tag) {
      return this.documentElement.getElementsByTagName(tag);
    }

    querySelector(selector) {
      return this.querySelectorAll(selector)[0] ?? null;
    }

    querySelectorAll(selector) {
      const root = this.documentElement;
      const inside = root.querySelectorAll(selector);
      return root.matches(selector) && !inside.includes(root) ? [root, ...inside] : inside;
    }

    elementFromPoint(x, y) {
      return wrap(ask("at", x, y));
    }
  }

  const windowTarget = new EventTarget();
  const document = new Document();

  function later(call, delay, every, given) {
    const wait = Math.max(0, Number(delay) || 0);
    timers.set(++last, { call, given, due: clock + wait, every: every ? Math.max(1, wait) : 0 });
    return last;
  }

  function tick() {
    const due = [...timers].filter(([, one]) => one.due <= clock);
    due.sort(([, one], [, two]) => one.due - two.due);
    for (const [id, timer] of due) {
      if (timers.has(id)) {
        if (timer.every > 0) {
          timer.due = Math.max(clock, timer.due + timer.every);
        } else {
          timers.delete(id);
        }
        const text = typeof timer.call !== "function";
        guarded(text ? new Function(timer.call) : timer.call, global, ...timer.given);
      }
    }
    const now = frames;
    frames = [];
    now.forEach((frame) => frame.call && guarded(frame.call, global, clock));
  }

  class MediaQueryList extends EventTarget {
    constructor(media) {
      super();
      this.media = media;
      this.matches = ask("media", media);
    }

    addListener(listener) {
      this.addEventListener("change", listener);
    }

    removeListener(listener) {
      this.removeEventListener("change", listener);
    }
  }

  function resized() {
    for (const query of queries) {
      const matches = ask("media", query.media);
      if (matches !== query.matches) {
        query.matches = matches;
        const event = new Event("change");
        Object.assign(event, { matches, media: query.media });
        query.dispatchEvent(event);
      }
    }
  }

  function look(element) {
    const read = (name) => ask("style", element.key, name);
    return new Proxy(
      { getPropertyValue: read },
      { get: (own, name) => (name in own || typeof name !== "string" ? own[name] : read(kebab(name))) },
    );
  }

  const selection = {
    get isCollapsed() {
      return this.toString() === "";
    },
    get type() {
      return this.isCollapsed ? "None" : "Range";
    },
    get rangeCount() {
      return this.isCollapsed ? 0 : 1;
    },
    toString: () => ask("held"),
    selectAllChildren: (node) => ask("hold", node.key),
    removeAllRanges: () => ask("drop"),
    empty: () => ask("drop"),
  };

  class Response {
    #text;

    constructor(text, options = {}) {
      this.#text = text ?? "";
      this.status = options.status ?? 200;
      this.ok = this.status >= 200 && this.status < 300;
      this.statusText = this.ok ? "OK" : "Not Found";
      this.url = options.url ?? "";
    }

    async text() {
      return this.#text;
    }

    async json() {
      return JSON.parse(this.#text);
    }
  }

  async function fetch(source) {
    const url = String(source?.url ?? source);
    const text = ask("resource", url);
    return new Response(text, { status: text === null ? 404 : 200, url });
  }

  class FormData {
    #all = [];

    constructor(form) {
      for (const one of form?.elements ?? []) {
        const ticked = one.type === "checkbox" || one.type === "radio";
        const sent = one.localName !== "button" && (!ticked || one.checked) && !one.disabled;
        if (one.name !== "" && sent) {
          this.append(one.name, ticked && one.value === "" ? "on" : one.value);
        }
      }
    }

    append(name, value) {
      this.#all.push([name, String(value)]);
    }

    set(name, value) {
      this.delete(name);
      this.append(name, value);
    }

    delete(name) {
      this.#all = this.#all.filter(([one]) => one !== name);
    }

    get(name) {
      return this.#all.find(([one]) => one === name)?.[1] ?? null;
    }

    getAll(name) {
      return this.#all.filter(([one]) => one === name).map(([, value]) => value);
    }

    has(name) {
      return this.#all.some(([one]) => one === name);
    }

    entries() {
      return this.#all[Symbol.iterator]();
    }

    [Symbol.iterator]() {
      return this.entries();
    }
  }

  class Storage {
    #all;
    #keep;

    constructor(text, keep) {
      this.#all = new Map(Object.entries(text === "" ? {} : JSON.parse(text)));
      this.#keep = () => keep(JSON.stringify(Object.fromEntries(this.#all)));
    }

    get length() {
      return this.#all.size;
    }

    key(rank) {
      return [...this.#all.keys()][rank] ?? null;
    }

    getItem(name) {
      return this.#all.get(String(name)) ?? null;
    }

    setItem(name, value) {
      this.#all.set(String(name), String(value));
      this.#keep();
    }

    removeItem(name) {
      if (this.#all.delete(String(name))) {
        this.#keep();
      }
    }

    clear() {
      this.#all.clear();
      this.#keep();
    }
  }

  const log =
    (level) =>
    (...given) =>
      ask("log", level, given.map((one) => (typeof one === "string" ? one : inspect(one))).join(" "));
  const console = {
    log: log("LOG"),
    info: log("LOG"),
    debug: log("LOG"),
    table: log("LOG"),
    dir: log("LOG"),
    group: log("LOG"),
    groupEnd() {},
    warn: log("WARNING"),
    error: log("ERROR"),
    trace: log("LOG"),
    assert: (right, ...given) => right || console.error("Assertion failed:", ...given),
  };

  const host = new Proxy(Object.create(null), {
    get: (_, name) =>
      typeof name === "string"
        ? (...given) => ask("host", name, JSON.parse(JSON.stringify(given)))
        : undefined,
    has: () => true,
  });

  let local;
  const session = new Storage("", () => {});
  const wide = () => ask("size");
  const events = {
    Event, CustomEvent, ErrorEvent, UIEvent, MouseEvent, PointerEvent, WheelEvent, KeyboardEvent,
    InputEvent, FocusEvent, SubmitEvent, TransitionEvent, AnimationEvent,
  };
  const nodes = {
    EventTarget, Node, Text, Element, HTMLElement, HTMLInputElement, HTMLTextAreaElement,
    HTMLButtonElement, HTMLSelectElement, HTMLOptionElement, HTMLFormElement, HTMLDialogElement,
    HTMLProgressElement, HTMLTemplateElement, DocumentFragment, Document, DOMRect, DOMTokenList,
    MediaQueryList, Response, FormData, Storage, HTMLCanvasElement, HTMLImageElement, Image,
    MutationObserver, ResizeObserver, ...canvas.globals,
  };
  const { inspect: _, ask: __, canvas: ___, ...borrowed } = outside;
  Object.assign(global, events, nodes, borrowed, {
    window: global,
    self: global,
    document,
    console,
    host,
    fetch,
    sessionStorage: session,
    navigator: { userAgent: "Gewebe", language: "en", languages: ["en"], onLine: false },
    location: { href: "page:///", pathname: "/", search: "", hash: "", origin: "page://" },
    performance: { now: () => clock, timeOrigin: 0, mark() {}, measure() {} },
    devicePixelRatio: 1,
    addEventListener: (...given) => windowTarget.addEventListener(...given),
    removeEventListener: (...given) => windowTarget.removeEventListener(...given),
    dispatchEvent: (event) => send(windowTarget, event, [windowTarget]),
    setTimeout: (call, delay, ...given) => later(call, delay, false, given),
    setInterval: (call, delay, ...given) => later(call, delay, true, given),
    clearTimeout: (id) => void timers.delete(id),
    clearInterval: (id) => void timers.delete(id),
    requestAnimationFrame: (call) => {
      frames.push({ id: ++last, call });
      return last;
    },
    cancelAnimationFrame: (id) => {
      frames.filter((frame) => frame.id === id).forEach((frame) => (frame.call = null));
    },
    queueMicrotask: (call) => void Promise.resolve().then(call).catch(complain),
    getComputedStyle: look,
    getSelection: () => selection,
    matchMedia: (media) => {
      const query = new MediaQueryList(media);
      queries.push(query);
      return query;
    },
    scrollTo: (x, y) => document.documentElement.scrollTo(x, y),
    scrollBy: (x, y) => document.documentElement.scrollBy(x, y),
  });
  Object.defineProperties(global, {
    localStorage: { get: () => (local ??= new Storage(ask("kept"), (text) => ask("keep", text))) },
    innerWidth: { get: () => wide()[0] },
    innerHeight: { get: () => wide()[1] },
    scrollX: { get: () => document.documentElement.scrollLeft },
    scrollY: { get: () => document.documentElement.scrollTop },
  });
  function heard(name, shape, path, detail) {
    const { climbs, trusted = true, ...rest } = detail;
    const event = new shapes[shape](name, { bubbles: climbs, cancelable: true, ...rest });
    event.isTrusted = trusted;
    const nodes = path.map(wrap);
    if (nodes.length === 0) {
      if (name === "resize") {
        resized();
      }
      return [0, !send(windowTarget, event, [windowTarget])];
    }
    const whole = nodes.at(-1) === document.documentElement;
    return [0, !send(nodes[0], event, whole ? [...nodes, document, windowTarget] : nodes)];
  }

  const messages = {
    event: ([, , name, shape, path, detail]) => heard(name, shape, path, detail),
    tick: () => {
      tick();
      sweep();
      return [0, false];
    },
    ready: () => {
      document.readyState = "interactive";
      const loaded = new Event("DOMContentLoaded", { bubbles: true });
      send(document, loaded, [document, windowTarget]);
      document.readyState = "complete";
      send(windowTarget, new Event("load"), [windowTarget]);
      return [0, false];
    },
    resized: ([, , ...changes]) => {
      ResizeObserver.see(changes);
      return [0, false];
    },
    custom: ([, , name, detail]) => {
      send(windowTarget, new CustomEvent(name, { detail }), [windowTarget]);
      return [0, false];
    },
  };

  return {
    take(message) {
      clock = message[1];
      const result = messages[message[0]](message);
      canvas.flush();
      return result;
    },
    rest: () => [0, false],
    next() {
      canvas.flush();
      if (frames.length > 0) {
        return 0;
      }
      const due = Math.min(...[...timers.values()].map((one) => one.due));
      return Number.isFinite(due) ? Math.max(0, due - clock) : -1;
    },
    reject(error) {
      const event = new Event("unhandledrejection", { cancelable: true });
      event.reason = error;
      send(windowTarget, event, [windowTarget]);
      if (!event.defaultPrevented) {
        ask("log", "ERROR", `Unhandled rejection: ${describe(error)}`);
      }
    },
  };
}
