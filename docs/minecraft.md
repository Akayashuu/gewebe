# Minecraft guide

Gewebe runs on the client, on Minecraft 1.21.1 and 26.4 with Fabric. Servers do not need it.

Pages are the same on both. The Java classes have the same names and methods too, but take the types of their game: `Identifier.of` in the examples below is `Identifier.fromNamespaceAndPath` on 26.4.

## Where pages live

| Page | File in a resource pack or a mod |
|---|---|
| `shop:main` | `assets/shop/pages/main.html` |
| `shop:town/market` | `assets/shop/pages/town/market.html` |

A name in `href`, `src`, `import` or `fetch` is looked for next to the page. A whole identifier reaches another pack: `minecraft:textures/item/apple.png`.

## Images

| `src` or `url()` | Draws |
|---|---|
| `item:minecraft:diamond` | The item, as in an inventory |
| `shop:textures/gui/sign.png` | A texture |
| `sign.png` | A PNG next to the page |

Items are 16 by 16 unless the style says otherwise.

## Fonts

`font-family` takes the identifier of a font of the game, like `minecraft:alt`. `monospace` is `minecraft:uniform`. Everything else is the usual font.

## Words in several languages

```html
<h1 data-translate="shop.title"></h1>
```

The words come from the language files of the game. In scripts, `host.translate("shop.price", 40)` does the same with parameters.

## What scripts can call

| Function | Does |
|---|---|
| `host.close()` | Closes the screen |
| `host.open("shop:town/market")` | Shows another page |
| `host.play("minecraft:ui.button.click")` | Plays a sound |
| `host.translate(key, ...parts)` | Gives translated words |
| `host.pages()` | Names every page of the resource packs |

A mod adds its own with `Pages.offer(page, functions)`. They answer at once: a script calls them like any function. They run on the render thread, so keep them short.

To tell a page that something changed, for example when a packet arrives, use `screen.send("balance", Json.of(40))`. Scripts hear it with `addEventListener("balance", ({ detail }) => ...)`.

Whatever a page asks for is only a wish. A server must check a purchase exactly as if the player had typed a command.

## While writing a page

- F5 or Ctrl+R reads the page again. A resource pack that is a folder is enough, there is nothing to rebuild.
- Mistakes show in a corner of the screen, and in the log with the file and the line.
- `console.log` writes to the log of the game.
- `localStorage` is kept in `gewebe/storage` in the game folder, one file for each page.

## Without scripts

Extend `StageScreen` and return a `View`. The behaviour is then written in Java and Bun is never needed:

```java
final class Greeting extends StageScreen {
    private final GameLetters letters;

    Greeting(GameLetters letters) {
        super(Text.literal("Greeting"), letters);
        this.letters = letters;
    }

    @Override
    protected Stage open(Size size) {
        Element root = Element.of("html");
        root.append(Element.of("button").write("Close"));
        View view = new View(root, List.of(), Surroundings.alone(letters), size);
        view.listen(event -> {
            if (event.signal() == Signal.CLICK && event.element().tag().equals("button")) {
                close();
            }
        });
        return view;
    }
}
```

`Element.write` takes words as they are, so the name of a player can never become markup.

## On the HUD

`PageOverlay` draws a page over the world. It takes neither the pointer nor the keyboard, and hides with F1 like the rest of the HUD.

```java
PageOverlay hud = PageOverlay.show(Identifier.of("my-mod", "hud"));
hud.send("wave", Json.of(4));
hud.close();
```

The page stays until `close()`, also from one world to the next. An overlay does not offer to download Bun: without it, the page is drawn but its scripts do not run. The [HUD of the example mod](../showcase/src/client/resources/assets/gewebe-showcase/pages/hud.js) reads where the player looks at each frame.

For a view without scripts, `GameCanvas.draw(context, letters, view)` draws anywhere the game gives a `DrawContext`. Call `view.advance(milliseconds)` before each frame.
