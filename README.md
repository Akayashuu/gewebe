![Gewebe](docs/assets/banner.png)

[![CI](https://github.com/Akayashuu/gewebe/actions/workflows/ci.yml/badge.svg)](https://github.com/Akayashuu/gewebe/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Akayashuu/gewebe)](https://github.com/Akayashuu/gewebe/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

Gewebe is a Java library that lays out HTML and CSS, runs the JavaScript or TypeScript of the page, and draws the result on any canvas you give it. There is no Chromium, no WebView and no hidden browser window.

Use it for the interface of a game or a tool, or to turn pages into images. Images work out of the box, and so does Minecraft through a mod. Anything else needs a `Canvas` of fourteen methods.

*Gewebe* is German for a woven cloth, and there is a web inside.

![A departures board drawn from a page](docs/assets/board.png)

This board is [one HTML file](docs/assets/board.html) of thirty lines, script included. The banner and the logo above are pages too.

## Draw a page

```java
Host host = new Host() {
    @Override
    public Optional<String> read(String name) {
        return Optional.empty();
    }

    @Override
    public void report(Report report) {
        System.err.println(report.text());
    }
};
Letters letters = new Letters(new Font("SansSerif", Font.PLAIN, 1), name -> new BufferedImage(1, 1, TYPE_INT_ARGB));
Size size = new Size(720, 420);

try (Page page = Page.open(html, host, Surroundings.alone(letters), size)) {
    ImageCanvas canvas = new ImageCanvas(size, 2, letters);
    page.view().draw(canvas);
    ImageIO.write(canvas.image(), "png", new File("page.png"));
}
```

`Host` answers what a page asks for: the files next to it, and the functions you offer to its scripts. Scripts run on [Bun](https://bun.sh), which must be installed. A page without scripts does not need it.

`core` has no dependency at all and works alone when the behaviour is written in Java:

```java
View view = new View(Markup.parse(html), List.of(Stylesheet.parse(css)), Surroundings.alone(letters), size);
view.on(Signal.CLICK, "#buy", event -> buy());
view.draw(canvas);
```

From a terminal, without writing any Java:

```sh
./gradlew :preview:installDist
preview/build/install/preview/bin/preview page.html page.png 720 420 2
```

The jars of `core`, `script` and `raster` are in the [releases](https://github.com/Akayashuu/gewebe/releases).

## In Minecraft

The `fabric` module draws pages with the renderer of the game, as screens or on the HUD.

![A market where goods go on an order slip, then get paid](docs/assets/market.webp)

| A skill tree that remembers what you learned | A HUD that follows where you look |
|---|---|
| ![Skill tree](docs/assets/atlas.webp) | ![Compass, place and frame rate over the game](docs/assets/hud.png) |

These three run in Minecraft and are [plain pages](showcase/src/client/resources/assets/gewebe-showcase/pages): the market is one HTML file, one style sheet and two TypeScript files. The [Java side](showcase/src/client/java/io/github/akayashuu/gewebe/showcase) only keeps the emeralds and says where the player looks.

### Try it in Minecraft

You need [Fabric](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api), and the two files of the [releases](https://github.com/Akayashuu/gewebe/releases) that match your game:

| Minecraft | The mod | The pages above |
|---|---|---|
| 26.4 | `gewebe-fabric-26-<version>.jar` | `gewebe-showcase-26-<version>.jar` |
| 1.21.1 | `gewebe-fabric-<version>.jar` | `gewebe-showcase-<version>.jar` |

1. Put the mod in the `mods` folder. With the pages above, the market opens from the title screen, the HUD with H, and the skill tree with `/gewebe gewebe-showcase:atlas`.
2. Create `assets/hello/pages/main.html` in a resource pack:

   ```html
   <style>
     body { display: grid; place-items: center; height: 100vh; margin: 0; }
     button { padding: 8px 16px; color: #1f2a30; background: #efe6d2; transition: transform 150ms; }
     button:hover { transform: scale(1.1); }
   </style>
   <button onclick="this.textContent = `Clicked ${++count} times`">
     <img src="item:minecraft:emerald"> Click me
   </button>
   <script>let count = 0;</script>
   ```

3. In the game, run `/gewebe hello:main`. Edit the file, press F5, and the page is read again.

`/gewebe` alone lists every page the resource packs bring.

If Bun is not installed, the mod asks before it downloads the official build (about 70 MB) into the game folder, and checks its SHA-256. Pages without scripts never need it.

### Use it in a mod

```java
Identifier shop = Identifier.of("my-mod", "shop");

Pages.offer(shop, Map.of(
        "coins", given -> Json.of(purse.coins()),
        "pay", given -> Json.of(purse.pay((int) given.getFirst().number()))));

PageScreen screen = PageScreen.show(shop);
screen.send("restocked", Json.of("emerald"));

PageOverlay hud = PageOverlay.show(Identifier.of("my-mod", "hud"));
```

```js
if (host.pay(40)) {
  document.querySelector("#coins").textContent = host.coins();
}
addEventListener("restocked", ({ detail }) => console.log(detail));
```

The [Minecraft guide](docs/minecraft.md) covers images, items, translations, sounds and the HUD.

## What works

| | |
|---|---|
| Layout | Block, inline, `flex`, `grid` with named areas, tables, lists, `absolute`, `fixed`, `sticky`, scrolling both ways |
| Style | Cascade and specificity, variables, `calc()`, `@media`, `:hover`, `:has()`, `:nth-child()`, `::before`, layered backgrounds, gradients, shadows, `transform`, transitions, `@keyframes` |
| Drawing | SVG, inline or from a file, and `<canvas>` in two dimensions |
| Controls | Text fields, text areas, check boxes, radio buttons, ranges, selects, forms, `details`, `dialog`, selection, copy and paste, the Tab key |
| Scripts | JavaScript, TypeScript and JSX, modules, the DOM, events with bubbling, `MutationObserver`, `ResizeObserver`, timers, promises, `requestAnimationFrame`, `localStorage`, `fetch` on the files of the page. Preact runs unmodified |

The exact lists are in [HTML and CSS](docs/html-and-css.md) and [Scripts](docs/scripts.md).

## How close to Chrome

The tests compare Gewebe with what Chrome makes of the same pages, on each change and on Linux, Windows and macOS.

| Compared | Result |
|---|---|
| Place and size of every box: sizes, margins, words, flex, grid, tables, positions, a whole page | Within 1 px on all 8 pages |
| Borders of every style | 0.36% of the pixels differ |
| Outlines and mixed borders | 0.57% |
| Rounded clips and group opacity | 0.05% |
| Gradients | 0.05% |
| Layered backgrounds | 0% |
| SVG drawings | 0.12% |
| SVG in images and backgrounds | 0.06% |
| `<canvas>` | 0.10% |

A pixel differs when one of its colours is more than 40 out of 255 away. Words are left out, since every machine has its own fonts. The pages are in [core](core/src/test/resources/fidelity) and [preview](preview/src/test/resources/fidelity), and `bun tools/fidelity/measure.mjs` asks Chrome again. These pages test what Gewebe supports, so they say nothing of the list below.

## What is different from a browser

- There is no `float`, no elliptical corner and no conic gradient.
- SVG filters, masks and patterns are not drawn.
- There is no video, WebGL, `WebSocket` or `Worker`. `fetch` does not reach the network.
- A property Gewebe does not know is left out and reported with its line. A few that would change nothing here, such as `will-change`, are [accepted without a word](docs/html-and-css.md#accepted-without-effect).

**Scripts are not a sandbox.** They cannot see the file system or the network by themselves, but Bun is not a security boundary. Trust a page as you would trust a mod.

## Cost

Measured on one Linux desktop with Bun 1.5.0, with a warm JVM, on a page with a few dozen elements:

| | |
|---|---|
| Open a page with scripts | 8 to 10 ms (about 200 ms the first time) |
| Key press heard by a script | 35 to 75 µs |
| Change of the page by a script | 7 to 12 µs |
| Frame where nothing moves, without drawing | under 1 µs |
| Read, style, lay out and draw a page of 120 cards into an image | about 4 ms |
| The same for a table of 1,000 rows | about 12 ms |
| Memory of the script process | about 30 MB for each open page |

## Build

Java 25 is needed to run Gradle, which downloads Java 21 for the modules that use it. Bun is needed for the tests of scripts. The libraries themselves run on Java 21.

```sh
./gradlew check assemble
```

| Module | Role |
|---|---|
| `core` | HTML, CSS, layout, input. No dependency |
| `script` | JavaScript and TypeScript, through Bun |
| `raster` | A canvas that draws into an image |
| `preview` | A page into a PNG, from a terminal |
| `fabric`, `fabric-26` | The Minecraft mod, for 1.21.1 and for 26.4 |
| `showcase`, `showcase-26` | The example mod, for the same two |

[Architecture](docs/architecture.md) explains how they fit together, and [CONTRIBUTING](CONTRIBUTING.md) how to send a change.

## License

[MIT](LICENSE). Gewebe is not affiliated with Mojang, Microsoft or Bun.
