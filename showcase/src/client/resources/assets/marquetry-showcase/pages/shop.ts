import { goods, kinds, type Good } from "./goods";

const say = (key: string, ...parts: unknown[]) => host.translate(`marquetry-showcase.${key}`, ...parts);
const one = (selector: string) => document.querySelector(selector);

let picked: Good = goods[0];
let kind = "all";
let hiding = 0;

const price = () => picked.price * Number(one("#amount").value);

function refresh() {
  one("#coins b").textContent = host.coins();
  one("#count").textContent = one("#amount").value;
  one("#buy").textContent = say("buy", price());
  one("#buy").disabled = price() > host.coins();
}

function pick(good: Good, card: Element) {
  picked = good;
  document.querySelector(".card.picked")?.classList.remove("picked");
  card.classList.add("picked");
  one("#portrait").src = `item:${good.item}`;
  one("#name").textContent = host.translate(good.name);
  one("#words").textContent = say(`kind.${good.kind}`);
  refresh();
}

function card(good: Good) {
  const card = document.createElement("div");
  card.className = "card";
  card.innerHTML = `<img src="item:${good.item}"><div><b></b><i>${good.price}</i></div>`;
  card.querySelector("b").textContent = host.translate(good.name);
  card.addEventListener("click", () => pick(good, card));
  return card;
}

function list() {
  const wanted = one("#search").value.toLowerCase();
  const shown = goods.filter(
    (good) =>
      (kind === "all" || good.kind === kind) &&
      host.translate(good.name).toLowerCase().includes(wanted),
  );
  const cards = shown.map(card);
  one("#list").replaceChildren(...cards);
  if (shown.length > 0) {
    pick(shown[0], cards[0]);
  }
}

function note(words: string) {
  one("#note").textContent = words;
  one("#note").classList.add("shown");
  clearTimeout(hiding);
  hiding = setTimeout(() => one("#note").classList.remove("shown"), 1600);
}

function buy() {
  if (!host.pay(price())) {
    return;
  }
  host.play("minecraft:entity.experience_orb.pickup");
  one("#coins").classList.remove("spent");
  requestAnimationFrame(() => one("#coins").classList.add("spent"));
  note(say("bought", one("#amount").value, host.translate(picked.name)));
  refresh();
}

for (const name of ["all", ...kinds]) {
  const tab = document.createElement("button");
  tab.textContent = say(`tab.${name}`);
  tab.classList.toggle("on", name === kind);
  tab.addEventListener("click", () => {
    one("#tabs .on").classList.remove("on");
    tab.classList.add("on");
    kind = name;
    list();
  });
  one("#tabs").append(tab);
}

one("#fast").checked = localStorage.getItem("fast") === "yes";
one("#fast").addEventListener("change", (event) =>
  localStorage.setItem("fast", event.target.checked ? "yes" : "no"),
);
one("#list").addEventListener("dblclick", () => one("#fast").checked && buy());
one("#search").placeholder = say("search");
one("#search").addEventListener("input", list);
one("#amount").addEventListener("input", refresh);
one("#buy").addEventListener("click", buy);
one("#close").addEventListener("click", () => host.close());
list();
