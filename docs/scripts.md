# Scripts

## How they run

A page with scripts starts one [Bun](https://bun.sh) process. Java and Bun talk through a pipe, one message at a time, so a script that reads the size of an element gets the real answer at once.

`<script>` runs in order. `<script type="module">`, files ending in `.ts`, `.tsx` or `.jsx`, and `<script lang="ts">` are bundled first: they can import each other, with or without the ending of the file. JSX calls a function named `h`, as Preact does.

```html
<script type="module" lang="tsx">
  import { h, render } from "./preact.js";
  render(<p>Hello</p>, document.body);
</script>
```

Nothing is fetched from npm. Put the libraries you use next to the page.

## What is there

- The tree: `querySelector`, `createElement`, `innerHTML`, `append`, `remove`, `classList`, `dataset`, `style`, `closest`, `matches`, `cloneNode`, `<template>`.
- Events: `addEventListener` with capture, bubbling, `once`, `preventDefault`, `stopPropagation`, `on...` attributes, `CustomEvent`.
- Time: `setTimeout`, `setInterval`, `requestAnimationFrame`, `performance.now`, promises and `async`.
- Places: `getBoundingClientRect`, `offsetWidth`, `scrollTop`, `scrollIntoView`, `getComputedStyle`, `matchMedia`.
- Fields: `value`, `checked`, `disabled`, `selectionStart`, `FormData`, `submit` events, `dialog.showModal`.
- Drawing: `<canvas>` with a `2d` context: paths and `Path2D`, transforms, gradients, patterns, clips, dashes, `drawImage`, text, composite modes, `getImageData` and `putImageData`. `new Image()` with its `load` event.
- Observers: `MutationObserver` and `ResizeObserver`.
- Selection: `getSelection()`, as text.
- The rest: `localStorage`, `sessionStorage`, `structuredClone`, `URL`, `TextEncoder`, `crypto`, `console`, and `fetch` for the files of the page.

## What is not

- Media, `WebSocket`, `Worker`, `IntersectionObserver`, WebGL.
- Shadows, `filter`, `toDataURL` and `toBlob` on a canvas. Its words are drawn by the font of the program: they are not cut by `clip()`, `strokeText` fills them, and `getImageData` does not see them.
- Ranges: `getSelection()` gives the words, not the nodes.
- `import()` while the page runs, and `<script>` elements added by a script.
- `form.reset()`.
- `childNodes` and `children` are arrays taken when you ask, they do not follow later changes.

## Limits

A script that keeps the program waiting for more than a second is stopped for good, and the page stays on screen without it. `Host.patience()` changes that delay.

## Safety

Scripts run in a separate process, without environment variables, in a context where `process`, `Bun` and `require` do not exist. This stops accidents. It is not a sandbox: the context of `node:vm` is not made to hold hostile code. Only show pages you would run as a program.

## Bun

`Bun.find()` looks in the `PATH` and in `~/.bun/bin`. `BunRelease.current().install(folder)` downloads the official build of version 1.5.0 and refuses it when its SHA-256 is not the expected one.
