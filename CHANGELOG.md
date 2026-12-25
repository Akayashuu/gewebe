# Changelog

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org). Before 1.0, a minor version can change the API.

## [0.2.1] - 2026-12-25

### Added

- `border-collapse`, with borders shared between cells, rows, groups and the table.
- `Cursor.mark`, `Element.rank`, `Style.elastic`, `Style.stretchy` and `Length.relative`.

### Changed

- Pages open and draw faster: about 2 times for a small page of cards, 3 times for 120 cards, 4 times for a table of 200 rows and 6 times for one of 1,000 rows.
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
