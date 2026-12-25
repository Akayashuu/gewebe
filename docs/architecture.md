# Architecture

```
 markup ──▶ dom ─┐
                 ├─▶ sheet ──▶ style ──▶ layout ──▶ paint ──▶ Canvas
 CSS ────────────┘                          ▲
                                            │
 pointer, keyboard, time ──▶ view ──────────┘
                              ▲
 Bun ◀── pipe ──▶ script ─────┘
```

`core` holds everything on the first line, each step in its own package. Packages never depend on each other in circles, and a test checks it.

- **dom** reads markup and keeps the tree. Each change gives the tree a new revision.
- **sheet** reads style sheets and gives every element its style.
- **layout** turns the styled tree into fragments: boxes and words with a place.
- **vector** fills and strokes paths on an array of pixels, in plain Java. **svg** draws with it, and so do the scripts of a `<canvas>`. The result reaches the `Canvas` as pixels, words and images.
- **paint** walks the fragments and calls a `Canvas`.
- **view** ties them together. It only styles and lays out again when the revision changed, and only paints again when an animation touches colours or transforms alone.

A `Canvas` has fourteen methods: fill, border, ribbon, shadow, words, picture, pixels, density, and pairs to clip, fade and transform. `raster` implements it with Java2D, `fabric` with the renderer of the game.

## Scripts

`script` starts `bun host.mjs` and exchanges messages of a length and a line of JSON on its standard input and output. The exchange is synchronous both ways: while Java waits for the end of an event, the script can ask Java questions, and Java answers before it goes on. That is what lets `element.offsetWidth` return the real value.

`dom.js` is the DOM the page sees. It keeps no copy of the tree. Every node is a number that Java knows, and asks it for the rest.

`host.mjs` runs the page in a context of `node:vm`, bundles modules with `Bun.build`, and tells Java when the next timer is due, so that a page at rest costs nothing.

## In the game

There is one mod for each version of the game, `fabric` for 1.21.1 and `fabric-26` for 26.4. What cuts shapes into triangles touches no class of the game, so both compile it from `fabric/src/shared`.

`GameCanvas` draws shapes as triangles in the GUI layer, with a soft edge of one pixel around curves. Gradients are cut along their stops, so they are exact for any number of colours. Straight clips use the scissor of the window, computed from the transforms of the page. On 1.21.1, rounded clips and group opacity copy the framebuffer first, then mix it back. On 26.4 the game collects the whole interface before it draws anything, so they are drawn on a texture of their own, a `Sheet`, that is laid back as one picture. Groups that do not overlap share a sheet.
