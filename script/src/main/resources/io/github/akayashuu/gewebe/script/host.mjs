import { drainMicrotasks } from "bun:jsc";
import { readSync, writeSync } from "node:fs";
import vm from "node:vm";

const head = Buffer.alloc(4);
const page = vm.createContext(Object.create(null));

function fill(buffer) {
  let filled = 0;
  while (filled < buffer.length) {
    const count = readSync(0, buffer, filled, buffer.length - filled, null);
    if (count === 0) {
      process.exit(0);
    }
    filled += count;
  }
  return buffer;
}

function receive() {
  const size = fill(head).readUInt32LE(0);
  return JSON.parse(fill(Buffer.allocUnsafe(size)).toString("utf8"));
}

function send(message) {
  const body = Buffer.from(JSON.stringify(message));
  const all = Buffer.allocUnsafe(4 + body.length);
  all.writeUInt32LE(body.length, 0);
  body.copy(all, 4);
  let sent = 0;
  while (sent < all.length) {
    sent += writeSync(1, all, sent, all.length - sent);
  }
}

function ask(name, ...given) {
  send(["ask", name, ...given]);
  for (;;) {
    const message = receive();
    if (message[0] === "ok") {
      return message[1];
    }
    if (message[0] === "no") {
      throw page.Error(message[1]);
    }
    send(["done", ...dom.take(message)]);
  }
}

const outside = {
  ask,
  inspect: (value) => Bun.inspect(value, { depth: 4 }),
  structuredClone,
  URL,
  URLSearchParams,
  TextEncoder,
  TextDecoder,
  AbortController,
  AbortSignal,
  atob,
  btoa,
  crypto,
};

page.Error = vm.runInContext("Error", page);
page.Uint8Array = vm.runInContext("Uint8Array", page);
const script = async (name) =>
  new vm.Script(await Bun.file(new URL(name, import.meta.url)).text(), {
    filename: `gewebe:${name}`,
  }).runInContext(page);
outside.canvas = (await script("canvas.js"))({
  ask,
  decode: (text) => page.Uint8Array.from(Buffer.from(text, "base64")),
  encode: (bytes) => Buffer.from(bytes).toString("base64"),
});
const dom = (await script("dom.js"))(outside);

function fault(error) {
  const text = `${error?.name ?? "Error"}: ${error?.message ?? error}`;
  const places = [...(error?.stack ?? "").matchAll(/^(?:\s+at .*?\(?)?([^\s()]+:\d+)(?::\d+)?\)?$/gm)];
  const where = places.map(([, place]) => place).find((place) => !/host\.mjs:|^gewebe:/.test(place));
  return where ? `${text} (${where})` : text;
}

function run([, , name, line, code]) {
  try {
    new vm.Script(code, { filename: name, lineOffset: line - 1 }).runInContext(page);
  } catch (error) {
    ask("log", "ERROR", fault(error));
  }
}

const ENDINGS = ["", ".ts", ".tsx", ".js", ".jsx", "/index.ts", "/index.js"];
const LOADERS = { ts: "ts", tsx: "tsx", jsx: "jsx", json: "json", css: "text", txt: "text" };

function imported(path) {
  for (const ending of ENDINGS) {
    const contents = ask("resource", path + ending);
    if (contents !== null) {
      return [path + ending, contents];
    }
  }
  throw new Error(`"${path}" was not found`);
}

function resources(name, code) {
  return {
    name: "resources",
    setup(build) {
      build.onResolve({ filter: /.*/ }, ({ path, importer, kind }) => {
        const entry = kind === "entry-point-build" || importer === "";
        const relative = path.startsWith("./") || path.startsWith("../");
        const base = new URL(importer || "", "page:///");
        const found = relative ? new URL(path, base).pathname.slice(1) : path;
        return { path: entry ? name : found, namespace: "page" };
      });
      build.onLoad({ filter: /.*/, namespace: "page" }, ({ path }) => {
        const [found, contents] = path === name ? [name, code] : imported(path);
        return { contents, loader: LOADERS[found.split(".").pop()] ?? "js" };
      });
    },
  };
}

async function bundle([, now, name, line, code]) {
  const built = await Bun.build({
    entrypoints: [name],
    target: "browser",
    format: "iife",
    throw: false,
    jsx: { runtime: "classic", factory: "h", fragment: "Fragment" },
    plugins: [resources(name, code)],
  });
  if (!built.success) {
    for (const log of built.logs) {
      const at = log.position ? ` (${log.position.file}:${log.position.line + line - 1})` : "";
      ask("log", "ERROR", `${log.message}${at}`);
    }
    return;
  }
  run(["run", now, name, 1, await built.outputs[0].text()]);
}

process.on("unhandledRejection", (error) => dom.reject(error));
process.on("uncaughtException", (error) => ask("log", "ERROR", fault(error, "page")));

send(["done", -1, false]);
for (;;) {
  const message = receive();
  let result;
  if (message[0] === "run") {
    run(message);
    result = dom.rest();
  } else if (message[0] === "bundle") {
    await bundle(message);
    result = dom.rest();
  } else {
    result = dom.take(message);
  }
  drainMicrotasks();
  await new Promise((done) => setImmediate(done));
  send(["done", dom.next(), result[1]]);
}
