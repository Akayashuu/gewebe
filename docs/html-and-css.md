# HTML and CSS

## Elements

Any tag is accepted. These behave as they do in a browser: headings, `p`, `ul`, `ol`, `table`, `a`, `b`, `i`, `u`, `s`, `mark`, `small`, `sub`, `sup`, `pre`, `code`, `br`, `hr`, `img`, `button`, `label`, `form`, `input`, `textarea`, `select`, `progress`, `meter`, `details`, `dialog`, `template`, `svg`, `canvas`.

`input` knows `text`, `password`, `number`, `checkbox`, `radio`, `range`, `button`, `submit`, `reset` and `hidden`.

A mistake in the markup stops the page and names the line and the column.

### SVG

Inline `<svg>` elements, `.svg` files and `data:image/svg+xml` addresses are drawn at the density of the screen, in `<img>`, in backgrounds and on a canvas.

`path` `rect` `circle` `ellipse` `line` `polyline` `polygon` `g` `use` `symbol` `text` `tspan` `linearGradient` `radialGradient` `clipPath`, with `viewBox`, `preserveAspectRatio`, `transform` and dashes. Style sheets reach the shapes of an inline drawing: `fill`, `stroke` and the other drawing properties work as attributes and in CSS.

`filter`, `mask`, `pattern`, `marker`, `textPath` and SMIL animations are not drawn. A click reaches the `svg` element, not the shape inside it.

## Selectors

Tags, classes, identifiers and attributes, combined with a space, `>`, `+` and `~`.

`:hover` `:active` `:focus` `:focus-visible` `:focus-within` `:checked` `:disabled` `:enabled` `:placeholder-shown` `:empty` `:root` `:first-child` `:last-child` `:only-child` `:first-of-type` `:last-of-type` `:nth-child()` `:nth-last-child()` `:nth-of-type()` `:nth-last-of-type()` `:not()` `:is()` `:where()` `:has()` `::before` `::after`

## At rules

`@media` with widths, heights, `orientation`, `hover` and the preferences for colours and motion, `@keyframes`, `@supports` and `@layer`.

## Values

- Lengths: `px`, `%`, `em`, `rem`, `ch`, `ex`, `pt`, `vw`, `vh`, `vmin`, `vmax`, and `calc()`, `min()`, `max()`, `clamp()`.
- Colours: names, `#rgb`, `#rrggbbaa`, `rgb()`, `hsl()`, `currentcolor`, `transparent`.
- Variables, with a fallback: `var(--ink, black)`.

One pixel is one pixel of the interface. In Minecraft, that follows the GUI scale of the player.

## Properties

`display` `position` `top` `right` `bottom` `left` `inset` `width` `height` and their `min-` and `max-`, `aspect-ratio` `box-sizing` `margin` `padding` `border` `border-style` `border-radius` `outline` `outline-offset`

`flex` `flex-direction` `flex-wrap` `order` `gap` `justify-content` `align-content` `align-items` `align-self` `justify-items` `justify-self` `place-items` `place-content` `grid-template-columns` `grid-template-rows` `grid-template-areas` `grid-auto-rows` `grid-auto-columns` `grid-auto-flow` `grid-area` `grid-column` `grid-row`

`overflow` `background` `background-color` `background-image` `background-size` `background-position` `background-repeat` `object-fit` `color` `opacity` `visibility` `box-shadow` `text-shadow` `z-index` `cursor` `pointer-events` `user-select` `accent-color` `caret-color`

`font` `font-family` `font-size` `font-weight` `font-style` `line-height` `letter-spacing` `text-align` `text-transform` `text-decoration` `text-overflow` `white-space` `overflow-wrap` `vertical-align` `list-style-type` `border-collapse` `border-spacing`

`transform` `transform-origin` `transition` `animation` `content`

## Accepted without effect

These are left out without a report, since they would change nothing or cannot be followed: `will-change` `appearance` `image-rendering` `touch-action` `scrollbar-width` `scrollbar-color` `scrollbar-gutter` `color-scheme` `font-smooth` `resize` `text-rendering` `scroll-behavior` `overscroll-behavior` `contain` `isolation` `tab-size` `hyphens` `text-wrap`, and every property that starts with a dash.

Any other unknown property is reported with its line.

## Differences to know

- There is no `float`, no elliptical corner and no `conic-gradient()`.
- With `border-collapse: collapse`, the widest of the borders that meet wins, and the colour of the cell wins over the row, the row over the group, the group over the table. Each border stays whole in one cell, so an edge can be half a border away from its place in Chrome.
- `position: sticky` works for a direct child of the box that scrolls.
- A shadow is also drawn under its box, so it shows through a translucent background.
- An image nobody can measure is 16 by 16.
