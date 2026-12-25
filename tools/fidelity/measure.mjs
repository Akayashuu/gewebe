import { readdirSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const here = import.meta.dir;
const root = join(here, "../..");
const boxes = join(root, "core/src/test/resources/fidelity");
const looks = join(root, "preview/src/test/resources/fidelity");
const chrome = process.env.CHROME ?? "google-chrome-stable";
const port = 9378;
const profile = join(tmpdir(), "gewebe-fidelity");
const font = readFileSync(join(here, "block.ttf")).toString("base64");
const face = `<style>@font-face { font-family: block; src: url(data:font/ttf;base64,${font}); }</style>`;

const browser = Bun.spawn(
  [chrome, "--headless", "--remote-debugging-port=" + port, "--hide-scrollbars", "--user-data-dir=" + profile, "about:blank"],
  { stdout: "ignore", stderr: "ignore" },
);

async function target() {
  for (let left = 100; left > 0; left--) {
    try {
      const tabs = await (await fetch(`http://127.0.0.1:${port}/json`)).json();
      const tab = tabs.find((one) => one.type === "page");
      if (tab) return tab.webSocketDebuggerUrl;
    } catch {}
    await Bun.sleep(100);
  }
  throw new Error("Chrome did not start");
}

const socket = new WebSocket(await target());
await new Promise((open) => (socket.onopen = open));
const waiting = new Map();
let last = 0;
socket.onmessage = ({ data }) => {
  const { id, result, error } = JSON.parse(data);
  waiting.get(id)?.(error ? Promise.reject(new Error(error.message)) : result);
  waiting.delete(id);
};
const send = (method, params = {}) =>
  new Promise((done) => {
    waiting.set(++last, done);
    socket.send(JSON.stringify({ id: last, method, params }));
  });

function measured() {
  const round = (value) => Math.round(value * 100) / 100;
  return [...document.body.querySelectorAll("*")].map((element) => {
    const { x, y, width, height } = element.getBoundingClientRect();
    return [element.tagName.toLowerCase(), ...[x, y, width, height].map(round)].join(" ");
  });
}

async function show(html, width, height) {
  await send("Emulation.setDeviceMetricsOverride", { width, height, deviceScaleFactor: 1, mobile: false });
  const { frameTree } = await send("Page.getFrameTree");
  await send("Page.setDocumentContent", { frameId: frameTree.frame.id, html });
  await send("Runtime.evaluate", { expression: "document.fonts.ready", awaitPromise: true });
}

const pages = (folder) => {
  try {
    return readdirSync(folder).filter((name) => name.endsWith(".html"));
  } catch {
    return [];
  }
};

await send("Page.enable");
for (const name of pages(boxes)) {
  await show(readFileSync(join(boxes, name), "utf8").replace("<head>", "<head>" + face), 400, 800);
  await send("Runtime.evaluate", { expression: "document.fonts.load('10px block')", awaitPromise: true });
  const { result } = await send("Runtime.evaluate", { expression: `(${measured})()`, returnByValue: true });
  writeFileSync(join(boxes, name.replace(".html", ".txt")), result.value.join("\n") + "\n");
}
for (const name of pages(looks)) {
  await show(readFileSync(join(looks, name), "utf8"), 200, 200);
  const { data } = await send("Page.captureScreenshot", { format: "png" });
  writeFileSync(join(looks, name.replace(".html", ".png")), Buffer.from(data, "base64"));
}
browser.kill();
process.exit(0);
