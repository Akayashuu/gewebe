(outside) => {
  "use strict";
  const { ask, decode, encode } = outside;
  const MANY = 4096;
  const CIRCLE = Math.PI * 2;
  const PLAIN = [1, 0, 0, 1, 0, 0];
  const pending = new Map();
  const colours = new Map();
  const fonts = new Map();
  let clips = 0;

  function queue(canvas, step) {
    const steps = pending.get(canvas) ?? [];
    pending.set(canvas, steps);
    steps.push(step);
    if (steps.length >= MANY) {
      flush();
    }
  }

  function flush() {
    const all = [...pending];
    pending.clear();
    for (const [canvas, steps] of all) {
      ask("paint", canvas.key, steps);
    }
  }

  function known(cache, kind, text) {
    if (!cache.has(text)) {
      cache.set(text, ask(kind, text));
    }
    return cache.get(text);
  }

  function written(packed) {
    const [alpha, red, green, blue] = [24, 16, 8, 0].map((shift) => (packed >>> shift) & 255);
    const digits = [red, green, blue].map((part) => part.toString(16).padStart(2, "0")).join("");
    return alpha === 255
      ? `#${digits}`
      : `rgba(${red}, ${green}, ${blue}, ${Math.round((alpha / 255) * 1000) / 1000})`;
  }

  const times = (one, two) => [
    one[0] * two[0] + one[2] * two[1],
    one[1] * two[0] + one[3] * two[1],
    one[0] * two[2] + one[2] * two[3],
    one[1] * two[2] + one[3] * two[3],
    one[0] * two[4] + one[2] * two[5] + one[4],
    one[1] * two[4] + one[3] * two[5] + one[5],
  ];
  const spot = (matrix, x, y) => [
    matrix[0] * x + matrix[2] * y + matrix[4],
    matrix[1] * x + matrix[3] * y + matrix[5],
  ];
  const finite = (numbers) => numbers.every(Number.isFinite);

  function inverse([a, b, c, d, e, f]) {
    const surface = a * d - b * c;
    return surface === 0
      ? null
      : [
          d / surface,
          -b / surface,
          -c / surface,
          a / surface,
          (c * f - d * e) / surface,
          (b * e - a * f) / surface,
        ];
  }

  class DOMMatrix {
    constructor(numbers = PLAIN) {
      [this.a, this.b, this.c, this.d, this.e, this.f] = numbers;
    }

    get isIdentity() {
      return numbers(this).every((one, at) => one === PLAIN[at]);
    }

    multiply(other) {
      return new DOMMatrix(times(numbers(this), numbers(other)));
    }

    translate(x = 0, y = 0) {
      return new DOMMatrix(times(numbers(this), [1, 0, 0, 1, x, y]));
    }

    scale(x = 1, y = x) {
      return new DOMMatrix(times(numbers(this), [x, 0, 0, y, 0, 0]));
    }

    rotate(degrees = 0) {
      return new DOMMatrix(times(numbers(this), turned((degrees * Math.PI) / 180)));
    }

    inverse() {
      return new DOMMatrix(inverse(numbers(this)) ?? Array(6).fill(NaN));
    }

    transformPoint({ x = 0, y = 0 } = {}) {
      const [right, down] = spot(numbers(this), x, y);
      return { x: right, y: down, z: 0, w: 1 };
    }
  }

  const numbers = ({ a = 1, b = 0, c = 0, d = 1, e = 0, f = 0 }) => [a, b, c, d, e, f];
  const turned = (angle) => {
    const [across, down] = [Math.cos(angle), Math.sin(angle)];
    return [across, down, -down, across, 0, 0];
  };

  class Trail {
    steps = [];
    #start = null;
    #at = null;

    get matrix() {
      return PLAIN;
    }

    #to(kind, points) {
      const placed = points.flatMap(([x, y]) => spot(this.matrix, x, y));
      if (!finite(placed)) {
        return;
      }
      this.steps.push(kind, ...placed);
      this.#at = placed.slice(-2);
      if (kind === 0) {
        this.#start = this.#at;
      }
    }

    clean() {
      this.steps = [];
      this.#start = null;
      this.#at = null;
    }

    here() {
      const back = this.#at === null ? null : inverse(this.matrix);
      return back === null ? null : spot(back, ...this.#at);
    }

    moveTo(x, y) {
      this.#to(0, [[x, y]]);
    }

    lineTo(x, y) {
      this.#to(this.#at === null ? 0 : 1, [[x, y]]);
    }

    bezierCurveTo(ax, ay, bx, by, x, y) {
      if (this.#at === null) {
        this.moveTo(ax, ay);
      }
      this.#to(2, [
        [ax, ay],
        [bx, by],
        [x, y],
      ]);
    }

    quadraticCurveTo(ax, ay, x, y) {
      const [fromX, fromY] = this.here() ?? [ax, ay];
      this.bezierCurveTo(
        fromX + ((ax - fromX) * 2) / 3,
        fromY + ((ay - fromY) * 2) / 3,
        x + ((ax - x) * 2) / 3,
        y + ((ay - y) * 2) / 3,
        x,
        y,
      );
    }

    closePath() {
      if (this.#at !== null) {
        this.steps.push(3);
        this.#at = this.#start;
      }
    }

    rect(x, y, width, height) {
      this.moveTo(x, y);
      this.lineTo(x + width, y);
      this.lineTo(x + width, y + height);
      this.lineTo(x, y + height);
      this.closePath();
    }

    roundRect(x, y, width, height, radii = 0) {
      const list = (Array.isArray(radii) ? radii : [radii]).map((one) => Number(one?.x ?? one));
      const [a, b = a, c = a, d = b] = list;
      const most = Math.min(
        1,
        ...[
          [width, a + b],
          [height, b + c],
          [width, c + d],
          [height, d + a],
        ].map(([side, sum]) => (sum > 0 ? Math.abs(side) / sum : 1)),
      );
      const [one, two, three, four] = [a, b, c, d].map((radius) => radius * most);
      this.moveTo(x + one, y);
      this.arcTo(x + width, y, x + width, y + height, two);
      this.arcTo(x + width, y + height, x, y + height, three);
      this.arcTo(x, y + height, x, y, four);
      this.arcTo(x, y, x + width, y, one);
      this.closePath();
    }

    arc(x, y, radius, from, to, back = false) {
      this.ellipse(x, y, radius, radius, 0, from, to, back);
    }

    ellipse(x, y, across, down, tilt, from, to, back = false) {
      if (across < 0 || down < 0) {
        throw new RangeError("the radius of an arc cannot be negative");
      }
      let sweep = back ? from - to : to - from;
      sweep = sweep >= CIRCLE ? CIRCLE : ((sweep % CIRCLE) + CIRCLE) % CIRCLE;
      const parts = Math.max(1, Math.ceil(sweep / (Math.PI / 2)));
      const step = ((back ? -1 : 1) * sweep) / parts;
      const pull = (4 / 3) * Math.tan(step / 4);
      const oval = times([1, 0, 0, 1, x, y], times(turned(tilt), [across, 0, 0, down, 0, 0]));
      this.lineTo(...spot(oval, Math.cos(from), Math.sin(from)));
      for (let part = 0; part < parts && sweep > 0; part++) {
        const start = from + part * step;
        const end = start + step;
        this.bezierCurveTo(
          ...spot(oval, Math.cos(start) - pull * Math.sin(start), Math.sin(start) + pull * Math.cos(start)),
          ...spot(oval, Math.cos(end) + pull * Math.sin(end), Math.sin(end) - pull * Math.cos(end)),
          ...spot(oval, Math.cos(end), Math.sin(end)),
        );
      }
    }

    arcTo(ax, ay, bx, by, radius) {
      const [x, y] = this.here() ?? [ax, ay];
      const [backX, backY] = [x - ax, y - ay];
      const [onX, onY] = [bx - ax, by - ay];
      const cross = backX * onY - backY * onX;
      if (cross === 0 || !(radius > 0)) {
        this.lineTo(ax, ay);
        return;
      }
      const back = Math.hypot(backX, backY);
      const on = Math.hypot(onX, onY);
      const half = Math.acos((backX * onX + backY * onY) / (back * on)) / 2;
      const along = radius / Math.tan(half);
      const [startX, startY] = [ax + (backX / back) * along, ay + (backY / back) * along];
      const [endX, endY] = [ax + (onX / on) * along, ay + (onY / on) * along];
      const side = cross > 0 ? 1 : -1;
      const centreX = startX - (backY / back) * radius * side;
      const centreY = startY + (backX / back) * radius * side;
      this.arc(
        centreX,
        centreY,
        radius,
        Math.atan2(startY - centreY, startX - centreX),
        Math.atan2(endY - centreY, endX - centreX),
        cross > 0,
      );
    }
  }

  class Path2D extends Trail {
    constructor(from) {
      super();
      if (from instanceof Path2D) {
        this.steps.push(...from.steps);
      } else if (from !== undefined) {
        this.steps.push(...ask("trail", String(from)));
      }
    }

    addPath(other, matrix) {
      this.steps.push(...bent(other.steps, matrix ? numbers(matrix) : PLAIN));
    }
  }

  function bent(steps, matrix) {
    const all = [];
    for (let at = 0; at < steps.length; ) {
      const kind = steps[at++];
      all.push(kind);
      for (let left = [1, 1, 3, 0][kind]; left > 0; left--) {
        all.push(...spot(matrix, steps[at], steps[at + 1]));
        at += 2;
      }
    }
    return all;
  }

  class CanvasGradient {
    constructor(kind, places) {
      this.kind = kind;
      this.places = places;
      this.stops = [];
    }

    addColorStop(at, colour) {
      const packed = known(colours, "colour", String(colour));
      if (!(at >= 0 && at <= 1) || packed === null) {
        throw new RangeError(`"${colour}" at ${at} is not a colour stop`);
      }
      this.stops.push([at, packed]);
      this.stops.sort(([one], [two]) => one - two);
    }

    paint() {
      return this.stops.length === 0 ? 0 : [this.kind, this.places, this.stops];
    }
  }

  class CanvasPattern {
    #matrix = PLAIN;

    constructor(source, repeat) {
      this.source = source;
      this.repeat = repeat || "repeat";
    }

    setTransform(matrix) {
      this.#matrix = numbers(matrix ?? {});
    }

    paint() {
      return ["pattern", this.source, this.repeat, this.#matrix];
    }
  }

  class ImageData {
    constructor(first, second, third) {
      const bytes = typeof first === "number" ? null : first;
      this.width = bytes ? second : first;
      this.height = bytes ? (third ?? bytes.length / 4 / second) : second;
      this.data = bytes ?? new Uint8ClampedArray(this.width * this.height * 4);
      this.colorSpace = "srgb";
    }
  }

  const usual = () => ({
    matrix: PLAIN,
    clip: 0,
    fillStyle: "#000000",
    strokeStyle: "#000000",
    dash: [],
    lineWidth: 1,
    miterLimit: 10,
    lineDashOffset: 0,
    globalAlpha: 1,
    lineCap: "butt",
    lineJoin: "miter",
    globalCompositeOperation: "source-over",
    textAlign: "start",
    textBaseline: "alphabetic",
    direction: "ltr",
    font: "10px sans-serif",
    imageSmoothingEnabled: true,
    imageSmoothingQuality: "low",
    letterSpacing: "0px",
    filter: "none",
    shadowBlur: 0,
    shadowColor: "rgba(0, 0, 0, 0)",
    shadowOffsetX: 0,
    shadowOffsetY: 0,
  });
  const words = {
    lineCap: ["butt", "round", "square"],
    lineJoin: ["miter", "round", "bevel"],
    textAlign: ["start", "end", "left", "right", "center"],
    textBaseline: ["alphabetic", "top", "hanging", "middle", "ideographic", "bottom"],
  };
  const amounts = {
    lineWidth: (value) => value > 0,
    miterLimit: (value) => value > 0,
    lineDashOffset: () => true,
    globalAlpha: (value) => value >= 0 && value <= 1,
    shadowBlur: (value) => value >= 0,
    shadowOffsetX: () => true,
    shadowOffsetY: () => true,
  };

  class CanvasRenderingContext2D extends Trail {
    #state = usual();
    #saved = [];

    constructor(canvas) {
      super();
      this.canvas = canvas;
      for (const name of Object.keys(this.#state).filter((one) => one !== "matrix" && one !== "clip" && one !== "dash")) {
        Object.defineProperty(this, name, {
          enumerable: true,
          get: () => this.#state[name],
          set: (value) => this.#write(name, value),
        });
      }
    }

    get matrix() {
      return this.#state.matrix;
    }

    #write(name, value) {
      const state = this.#state;
      if (name === "fillStyle" || name === "strokeStyle") {
        if (value instanceof CanvasGradient || value instanceof CanvasPattern) {
          state[name] = value;
          return;
        }
        const packed = known(colours, "colour", String(value));
        state[name] = packed === null ? state[name] : written(packed);
      } else if (name === "font") {
        state.font = known(fonts, "font", String(value)) === null ? state.font : String(value);
      } else if (name in amounts) {
        const number = Number(value);
        state[name] = Number.isFinite(number) && amounts[name](number) ? number : state[name];
      } else if (!(name in words) || words[name].includes(value)) {
        state[name] = value;
      }
    }

    #paint(name) {
      const style = this.#state[name];
      return typeof style === "string" ? known(colours, "colour", style) : style.paint();
    }

    #look() {
      const state = this.#state;
      return [
        state.globalAlpha,
        state.globalCompositeOperation,
        state.clip,
        !!state.imageSmoothingEnabled,
      ];
    }

    #boxed(x, y, width, height) {
      const box = new Trail();
      box.rect(x, y, width, height);
      return finite(box.steps) ? bent(box.steps, this.matrix) : [];
    }

    #fill(steps, rule = "nonzero") {
      queue(this.canvas, [
        "fill",
        [...steps],
        this.matrix,
        rule === "evenodd",
        this.#paint("fillStyle"),
        this.#look(),
      ]);
    }

    #stroke(steps) {
      const state = this.#state;
      queue(this.canvas, [
        "stroke",
        [...steps],
        this.matrix,
        [
          state.lineWidth,
          state.lineCap,
          state.lineJoin,
          state.miterLimit,
          state.dash,
          state.lineDashOffset,
        ],
        this.#paint("strokeStyle"),
        this.#look(),
      ]);
    }

    #chosen(first, second) {
      return first instanceof Path2D
        ? [bent(first.steps, this.matrix), second]
        : [this.steps, first];
    }

    getContextAttributes() {
      return { alpha: true, colorSpace: "srgb", desynchronized: false, willReadFrequently: false };
    }

    isContextLost() {
      return false;
    }

    save() {
      this.#saved.push({ ...this.#state });
    }

    restore() {
      this.#state = this.#saved.pop() ?? this.#state;
    }

    reset() {
      this.#state = usual();
      this.#saved = [];
      this.clean();
      queue(this.canvas, ["reset"]);
    }

    beginPath() {
      this.clean();
    }

    fill(first, second) {
      this.#fill(...this.#chosen(first, second));
    }

    stroke(path) {
      this.#stroke(this.#chosen(path)[0]);
    }

    clip(first, second) {
      const [steps, rule] = this.#chosen(first, second);
      clips++;
      queue(this.canvas, ["clip", clips, this.#state.clip, [...steps], rule === "evenodd"]);
      this.#state.clip = clips;
    }

    fillRect(x, y, width, height) {
      this.#fill(this.#boxed(x, y, width, height));
    }

    strokeRect(x, y, width, height) {
      this.#stroke(this.#boxed(x, y, width, height));
    }

    clearRect(x, y, width, height) {
      queue(this.canvas, ["wipe", this.#boxed(x, y, width, height), this.#state.clip]);
    }

    isPointInPath(first, second, third, fourth) {
      const [steps, x, y, rule] =
        first instanceof Path2D
          ? [bent(first.steps, this.matrix), second, third, fourth]
          : [this.steps, first, second, third];
      return ask("within", steps, Number(x), Number(y), rule === "evenodd");
    }

    translate(x, y) {
      this.transform(1, 0, 0, 1, x, y);
    }

    scale(x, y) {
      this.transform(x, 0, 0, y, 0, 0);
    }

    rotate(angle) {
      this.transform(...turned(angle));
    }

    transform(...given) {
      if (finite(given)) {
        this.#state.matrix = times(this.matrix, given);
      }
    }

    setTransform(first, ...rest) {
      const given = typeof first === "number" ? [first, ...rest] : numbers(first ?? {});
      if (finite(given)) {
        this.#state.matrix = given;
      }
    }

    getTransform() {
      return new DOMMatrix(this.matrix);
    }

    resetTransform() {
      this.#state.matrix = PLAIN;
    }

    setLineDash(lengths) {
      const all = [...lengths].map(Number);
      if (all.every((one) => one >= 0 && Number.isFinite(one))) {
        this.#state.dash = all.length % 2 === 1 ? [...all, ...all] : all;
      }
    }

    getLineDash() {
      return [...this.#state.dash];
    }

    createLinearGradient(...places) {
      return new CanvasGradient("line", places.map(Number));
    }

    createRadialGradient(...places) {
      return new CanvasGradient("rings", places.map(Number));
    }

    createPattern(image, repeat) {
      return new CanvasPattern(this.#source(image), repeat);
    }

    #source(image) {
      if (typeof image?.getContext === "function") {
        flush();
        return image.key;
      }
      return String(image?.src ?? "");
    }

    drawImage(image, ...places) {
      const source = this.#source(image);
      const [wide, tall] = [image.naturalWidth ?? image.width, image.naturalHeight ?? image.height];
      const [x, y, width = wide, height = tall] = places;
      const nine = places.length > 4;
      const seen = nine ? places.slice(0, 4) : [0, 0, wide, tall];
      const box = nine ? places.slice(4) : [x, y, width, height];
      if (finite([...seen, ...box]) && seen[2] !== 0 && seen[3] !== 0) {
        queue(this.canvas, ["image", source, seen, box, this.matrix, this.#look()]);
      }
    }

    measureText(text) {
      const { font } = this.#state;
      const [size] = known(fonts, "font", font);
      return {
        width: ask("wide", font, String(text)),
        actualBoundingBoxLeft: 0,
        actualBoundingBoxAscent: size * 0.75,
        actualBoundingBoxDescent: size * 0.2,
        fontBoundingBoxAscent: size * 0.95,
        fontBoundingBoxDescent: size * 0.25,
      };
    }

    #text(text, x, y, most, name) {
      const state = this.#state;
      const all = String(text).replace(/[\t\n\f\r]/g, " ");
      const [size] = known(fonts, "font", state.font);
      const wide = state.textAlign === "start" && !(most > 0) ? 0 : ask("wide", state.font, all);
      const squeezed = most > 0 && wide > most ? most / wide : 1;
      const back = { center: 0.5, right: 1, end: 1 }[state.textAlign] ?? 0;
      const down = { top: 0.95, hanging: 0.75, middle: 0.35, ideographic: -0.2, bottom: -0.25 };
      const place = [squeezed, 0, 0, 1, x, y];
      if (all.trim() !== "" && finite(place)) {
        queue(this.canvas, [
          "text",
          all,
          -wide * back,
          (down[state.textBaseline] ?? 0) * size,
          state.font,
          this.#paint(name),
          state.globalAlpha,
          times(this.matrix, place),
        ]);
      }
    }

    fillText(text, x, y, most) {
      this.#text(text, x, y, most, "fillStyle");
    }

    strokeText(text, x, y, most) {
      this.#text(text, x, y, most, "strokeStyle");
    }

    createImageData(first, second) {
      return typeof first === "number"
        ? new ImageData(Math.abs(first), Math.abs(second))
        : new ImageData(first.width, first.height);
    }

    getImageData(x, y, width, height) {
      flush();
      const bytes = decode(ask("pixels", this.canvas.key, x, y, width, height));
      return new ImageData(new Uint8ClampedArray(bytes), width, height);
    }

    putImageData(image, x, y) {
      queue(this.canvas, ["put", x, y, image.width, image.height, encode(image.data)]);
    }
  }

  return {
    flush,
    globals: { CanvasRenderingContext2D, CanvasGradient, CanvasPattern, ImageData, Path2D, DOMMatrix },
  };
}
