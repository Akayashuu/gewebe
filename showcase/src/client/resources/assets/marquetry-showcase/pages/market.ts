import { goods, kinds, type Good } from "./goods";

type Column = "name" | "stock" | "price";

const say = (key: string, ...parts: unknown[]) => host.translate(`marquetry-showcase.${key}`, ...parts);
const one = (selector: string) => document.querySelector(selector);
const nameOf = (good: Good) => host.translate(good.name);
const slip = new Map<Good, number>();

let kind = "all";
let column: Column = "name";
let rising = true;

const total = () => [...slip].reduce((sum, [good, count]) => sum + good.price * count, 0);
const left = (good: Good) => good.stock - (slip.get(good) ?? 0);

function element(tag: string, className: string, ...inside: (Node | string)[]) {
  const made = document.createElement(tag);
  made.className = className;
  made.append(...inside);
  return made;
}

function item(good: Good) {
  const image = document.createElement("img");
  image.src = `item:${good.item}`;
  return image;
}

function shown() {
  const wanted = one("#search").value.trim().toLowerCase();
  const found = goods.filter(
    (good) => (kind === "all" || good.kind === kind) && nameOf(good).toLowerCase().includes(wanted),
  );
  const by = (good: Good) => (column === "name" ? nameOf(good) : good[column]);
  return found.sort((a, b) => (by(a) > by(b) ? 1 : -1) * (rising ? 1 : -1));
}

function drawGoods() {
  const lines = shown().map((good) => {
    const name = element("div", "name", item(good), element("span", "", nameOf(good)));
    const line = element("div", "line", name, element("div", "stock", `${left(good)}`), element("div", "price", `${good.price}`));
    line.classList.toggle("out", left(good) === 0);
    line.addEventListener("click", () => add(good, 1));
    return line;
  });
  one("#goods").replaceChildren(...(lines.length > 0 ? lines : [element("p", "", say("none"))]));
}

function drawSlip() {
  const step = (sign: string, good: Good, by: number) => {
    const button = element("button", "", sign);
    button.addEventListener("click", () => add(good, by));
    return button;
  };
  const known = one("#slip").querySelectorAll(".row").length;
  const rows = [...slip].map(([good, count], rank) => {
    const row = element("div", "row", step("-", good, -1), `${count}`, step("+", good, 1), element("span", "", nameOf(good)), element("b", "", `${good.price * count}`));
    row.style.animation = rank < known ? "none" : "";
    return row;
  });
  one("#slip").replaceChildren(...(rows.length > 0 ? rows : [element("p", "", say("slip.empty"))]));
  const missing = total() - host.coins();
  const pay = one("#pay");
  pay.disabled = slip.size === 0 || missing > 0;
  pay.classList.toggle("short", missing > 0);
  pay.textContent = missing > 0 ? say("slip.short", missing) : say("slip.pay", total() || "").trim();
  one("#total b").textContent = total();
  one("#balance b").textContent = host.coins();
}

function add(good: Good, by: number) {
  const count = (slip.get(good) ?? 0) + by;
  if (count > good.stock) {
    return;
  }
  if (count <= 0) {
    slip.delete(good);
  } else {
    slip.set(good, count);
  }
  drawGoods();
  drawSlip();
}

function pay() {
  if (!host.pay(total())) {
    return;
  }
  host.play("minecraft:entity.villager.work_cartographer");
  slip.forEach((count, good) => (good.stock -= count));
  slip.clear();
  one("#stamp").classList.remove("down");
  requestAnimationFrame(() => one("#stamp").classList.add("down"));
  drawGoods();
  drawSlip();
}

function drawHead() {
  for (const button of document.querySelectorAll("[data-sort]")) {
    button.textContent = say(`column.${button.dataset.sort}`);
    button.classList.toggle("on", button.dataset.sort === column);
    button.classList.toggle("up", button.dataset.sort === column && !rising);
  }
}

for (const name of ["all", ...kinds]) {
  const count = goods.filter((good) => name === "all" || good.kind === name).length;
  const button = element("button", name === kind ? "on" : "", element("span", "", say(`kind.${name}`)), `${count}`);
  button.addEventListener("click", () => {
    one("#kinds .on").classList.remove("on");
    button.classList.add("on");
    kind = name;
    drawGoods();
  });
  one("#kinds").append(button);
}

one(".head").addEventListener("click", ({ target }) => {
  const wanted = target.dataset.sort;
  if (wanted) {
    rising = wanted === column ? !rising : true;
    column = wanted;
    drawHead();
    drawGoods();
  }
});
one("#search").placeholder = say("search");
one("#search").addEventListener("input", drawGoods);
one("#pay").addEventListener("click", pay);
drawHead();
drawGoods();
drawSlip();
