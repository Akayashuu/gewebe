![Marquetry](docs/assets/banner.png)

[![CI](https://github.com/Akayashuu/marquetry/actions/workflows/ci.yml/badge.svg)](https://github.com/Akayashuu/marquetry/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Akayashuu/marquetry)](https://github.com/Akayashuu/marquetry/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

Marquetry is a Java library that lays out HTML and CSS, runs the JavaScript or TypeScript of the page, and draws the result with whatever canvas you give it. There is no Chromium, no WebView and no hidden browser window. It comes with a Minecraft mod, so a screen of the game can be a page in a resource pack.

![A market where goods go on an order slip, then get paid](docs/assets/market.webp)

| A skill tree that remembers what you learned | A HUD that follows where you look |
|---|---|
| ![Skill tree](docs/assets/atlas.webp) | ![Compass, place and frame rate over the game](docs/assets/hud.png) |

These three run in Minecraft and are [plain pages](showcase/src/client/resources/assets/marquetry-showcase/pages): the market is one HTML file, one style sheet and two TypeScript files. The [Java side](showcase/src/client/java/io/github/akayashuu/marquetry/showcase) only keeps the emeralds and says where the player looks.

## Try it in Minecraft

You need Minecraft 1.21.1 with [Fabric](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).

1. Put `marquetry-fabric-<version>.jar` from the [releases](https://github.com/Akayashuu/marquetry/releases) in the `mods` folder. Add `marquetry-showcase-<version>.jar` for the pages above: the market opens from the title screen, the HUD with H, and the skill tree with `/marquetry marquetry-showcase:atlas`.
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

3. In the game, run `/marquetry hello:main`. Edit the file, press F5, and the page is read again.

`/marquetry` alone lists every page the resource packs bring.

Scripts run on [Bun](https://bun.sh). If it is not installed, the mod asks before it downloads the official build (about 70 MB) into the game folder, and checks its SHA-256. Pages without scripts never need it.

## Use it in a mod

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

## Use it without Minecraft

`core` has no dependency at all. Give it a tree, style sheets and something that measures words, and it draws on any `Canvas`:

```java
View view = new View(Markup.parse(html), List.of(Stylesheet.parse(css)), Surroundings.alone(letters), size);
view.on(Signal.CLICK, "#buy", event -> buy());
view.draw(canvas);
```

`raster` is a canvas that draws into an image, and `preview` turns a page into a PNG from a terminal. The logo and the banner of this repository are [pages](docs/assets) drawn that way.

```sh
./gradlew :preview:installDist
preview/build/install/preview/bin/preview page.html page.png 480 270 2
```

## What works

| | |
|---|---|
| Layout | Block, inline, `flex`, `grid`, tables, lists, `absolute`, `fixed`, `sticky`, scrolling both ways |
| Style | Cascade and specificity, variables, `calc()`, `@media`, `:hover`, `:has()`, `:nth-child()`, `::before`, gradients, shadows, `transform`, transitions, `@keyframes` |
| Controls | Text fields, text areas, check boxes, radio buttons, ranges, selects, forms, `details`, `dialog`, copy and paste, the Tab key |
| Scripts | JavaScript, TypeScript and JSX, modules, the DOM, events with bubbling, timers, promises, `requestAnimationFrame`, `localStorage`, `fetch` on the files of the page. Preact runs unmodified |

The exact lists are in [HTML and CSS](docs/html-and-css.md) and [Scripts](docs/scripts.md).

## What is different from a browser

- A box always counts its padding and its border in its width, as with `box-sizing: border-box`.
- Rounded corners do not cut what is inside them. Margins of a parent and its child do not merge.
- There is no `<canvas>`, SVG, video, `WebSocket`, `MutationObserver` or `ResizeObserver`. `fetch` does not reach the network.
- Words can only be selected in fields.
- A property Marquetry does not know is left out and reported with its line, never silently.

**Scripts are not a sandbox.** They cannot see the file system or the network by themselves, but Bun is not a security boundary. Trust a page as you would trust a mod.

## Cost

Measured on one Linux desktop with Bun 1.5.0, with a warm JVM, on a page with a few dozen elements:

| | |
|---|---|
| Open a page with scripts | 8 to 10 ms (about 200 ms the first time) |
| Key press heard by a script | 35 to 75 µs |
| Change of the page by a script | 7 to 12 µs |
| Frame where nothing moves, without drawing | under 1 µs |
| Memory of the script process | about 30 MB for each open page |

## Build

Java 21 is needed. Bun is needed for the tests of scripts.

```sh
./gradlew check assemble
```

| Module | Role |
|---|---|
| `core` | HTML, CSS, layout, input. No dependency |
| `script` | JavaScript and TypeScript, through Bun |
| `raster` | A canvas that draws into an image |
| `preview` | A page into a PNG, from a terminal |
| `fabric` | The Minecraft mod |
| `showcase` | The example mod |

[Architecture](docs/architecture.md) explains how they fit together, and [CONTRIBUTING](CONTRIBUTING.md) how to send a change.

## License

[MIT](LICENSE). Marquetry is not affiliated with Mojang, Microsoft or Bun.
