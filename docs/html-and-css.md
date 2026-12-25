# HTML and CSS

## Elements

Any tag is accepted. These behave as they do in a browser: headings, `p`, `ul`, `ol`, `table`, `a`, `b`, `i`, `u`, `s`, `mark`, `small`, `sub`, `sup`, `pre`, `code`, `br`, `hr`, `img`, `button`, `label`, `form`, `input`, `textarea`, `select`, `progress`, `meter`, `details`, `dialog`, `template`.

`input` knows `text`, `password`, `number`, `checkbox`, `radio`, `range`, `button`, `submit`, `reset` and `hidden`.

A mistake in the markup stops the page and names the line and the column.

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

`display` `position` `top` `right` `bottom` `left` `inset` `width` `height` and their `min-` and `max-`, `aspect-ratio` `margin` `padding` `border` `border-radius` `outline` `outline-offset`

`flex` `flex-direction` `flex-wrap` `order` `gap` `justify-content` `align-content` `align-items` `align-self` `justify-items` `justify-self` `place-items` `place-content` `grid-template-columns` `grid-template-rows` `grid-auto-rows` `grid-column` `grid-row`

`overflow` `background` `background-color` `background-image` `background-size` `background-repeat` `object-fit` `color` `opacity` `visibility` `box-shadow` `text-shadow` `z-index` `cursor` `pointer-events` `accent-color` `caret-color`

`font` `font-family` `font-size` `font-weight` `font-style` `line-height` `letter-spacing` `text-align` `text-transform` `text-decoration` `text-overflow` `white-space` `overflow-wrap` `vertical-align` `list-style-type` `border-collapse`

`transform` `transform-origin` `transition` `animation` `content`

## Accepted without effect

These are left out without a report, since they would change nothing or cannot be followed: `border-style` `outline-style` `user-select` `will-change` `appearance` `image-rendering` `touch-action` `scrollbar-width` `scrollbar-color` `scrollbar-gutter` `color-scheme` `font-smooth` `resize` `text-rendering` `scroll-behavior` `overscroll-behavior` `contain` `isolation` `tab-size` `hyphens` `text-wrap`, `box-sizing: border-box`, and every property that starts with a dash.

Any other unknown property is reported with its line.

## Differences to know

- `width` and `height` always count the padding and the border.
- Borders are drawn solid, `dashed` and `dotted` ones too.
- With `border-collapse: collapse`, the widest of the borders that meet wins, and the colour of the cell wins over the row, the row over the group, the group over the table.
- Margins of neighbours merge, margins of a parent and its child do not.
- `overflow: hidden` cuts along a rectangle, even with rounded corners.
- `position: sticky` works for a direct child of the box that scrolls.
- One background image for each element. No `grid-template-areas`, no `grid-auto-flow: column`.
- A shadow is also drawn under its box, so it shows through a translucent background.
- An image nobody can measure is 16 by 16.
