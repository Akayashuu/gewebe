# Changelog

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org). Before 1.0, a minor version can change the API.

## [0.4.0] - 2026-12-26

### Added

- The mod and the showcase for Minecraft 26.4, in `gewebe-fabric-26` and `gewebe-showcase-26`. Pages need no change.

### Fixed

- The tips of round dots gave the renderer corners that are not numbers.

### Changed

- Java 25 is needed to build. The libraries and the mod for 1.21.1 still run on Java 21.

## [0.3.0] - 2026-12-26

### Added

- SVG: inline `<svg>`, `.svg` files and `data:image/svg+xml`, with gradients, clips, `use` and text.
- `<canvas>` with a `2d` context, `Path2D`, `ImageData` and `new Image()`.
- `MutationObserver`, `ResizeObserver` and `getSelection()`.
- Words can be selected outside fields, by dragging, with a double click or with Ctrl+A, and copied. `user-select` is followed.
- `dashed`, `dotted`, `double`, `groove`, `ridge`, `inset` and `outset` borders and outlines.
- `box-sizing`, `grid-template-areas`, `grid-area`, `grid-auto-flow: column`, `grid-auto-columns`.
- Several background images for each element, `background-position`, repeating gradients, and the shape, size and centre of radial ones.
- Tests that compare the boxes and the pixels with Chrome.
- `View.easel`, `View.measures`, `View.select`, `View.unselect` and `View.selected`.

### Changed

- **`width` and `height` no longer count the padding and the border**, as in a browser. Add `* { box-sizing: border-box; }` to keep the former sizes.
- **A border needs a style**: `border-width: 1px` alone draws nothing, `border: 1px solid` does.
- Dragging over words selects them. Add `user-select: none` where a page handles the drag itself.
- Margins of a parent and its first and last child merge.
- Table columns share the width as Chrome does, and `border-spacing` also goes around the table.
- `overflow: hidden` follows rounded corners, for images too.
- `opacity` fades an element and its content as one image.
- `Canvas` asks for `ribbon`, `pixels`, `density`, `clip(Outline)`, `fade` and `restore`. `Painter` takes the drawings of the page. `Measures` can give `drawing` and `sprite`.

## [0.2.1] - 2026-12-25

### Added

- `border-collapse`, with borders shared between cells, rows, groups and the table.
- `Cursor.mark`, `Element.rank`, `Style.elastic`, `Style.stretchy` and `Length.relative`.

### Changed

- Pages open and draw faster: about 2 times for a page of 12 cards, 6 times for 120 cards, 9 times for a table of 200 rows and 30 times for one of 1,000 rows.
- `raster` puts straight edges on whole image pixels, so lines are sharp and boxes that touch leave no seam. A border is never thinner than one image pixel.

### Fixed

- Reading a long style sheet or page took longer and longer with its length.
- A table could be narrower than its content.
- The next rows covered a cell with `rowspan`.
- An opaque shadow with a blur did not fade in `raster`.

## [0.2.0] - 2026-12-25

First public version.

### Added

- `core`: HTML, CSS, layout, transitions, animations, controls and input.
- `script`: JavaScript, TypeScript and JSX through Bun, with a DOM.
- `raster` and `preview`: pages drawn into images.
- `fabric`: pages of resource packs in Minecraft 1.21.1, as screens or on the HUD, with the `/gewebe` command.
- `showcase`: a market, a skill tree and a HUD.
