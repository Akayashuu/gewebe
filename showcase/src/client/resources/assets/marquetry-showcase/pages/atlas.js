const POINTS = 9;
const STARS = [
  ["home", 0, 0, null, "campfire"],
  ["dig", 52, -46, "home", "iron_pickaxe"],
  ["ore", 104, -74, "dig", "raw_gold"],
  ["deep", 158, -58, "ore", "deepslate_diamond_ore"],
  ["smelt", 96, -128, "ore", "blaze_powder"],
  ["sow", -20, 66, "home", "wheat_seeds"],
  ["bees", -72, 104, "sow", "honeycomb"],
  ["feast", 26, 118, "sow", "cake"],
  ["walk", 66, 32, "home", "leather_boots"],
  ["map", 122, 22, "walk", "filled_map"],
  ["sail", 128, 82, "walk", "oak_boat"],
  ["wings", 184, 48, "map", "elytra"],
];

const say = (key, ...parts) => host.translate(`marquetry-showcase.atlas.${key}`, ...parts);
const one = (selector) => document.querySelector(selector);
const known = new Set(JSON.parse(localStorage.getItem("known") ?? '["home"]'));
const places = new Map(STARS.map(([name, x, y]) => [name, { x, y }]));
const drawn = new Map();

const pointsLeft = () => POINTS - known.size + 1;
const reachable = (parent) => parent === null || known.has(parent);

function sky() {
  let seed = 7;
  const random = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
  for (let count = 0; count < 90; count++) {
    const star = document.createElement("i");
    star.className = count % 6 === 0 ? "near" : "";
    star.style.cssText = `left:${random() * innerWidth}px;top:${random() * innerHeight}px;opacity:${0.2 + random() * 0.6};animation-delay:-${random() * 3600}ms`;
    one("#sky").append(star);
  }
}

function link(from, to) {
  const wide = to.x - from.x;
  const tall = to.y - from.y;
  const line = document.createElement("div");
  line.className = "link";
  line.style.cssText = `left:${from.x}px;top:${from.y}px;width:${Math.hypot(wide, tall)}px;transform:rotate(${Math.atan2(tall, wide)}rad)`;
  line.append(document.createElement("i"));
  one("#map").append(line);
  return line;
}

function tell([name, , , parent]) {
  one("h2").textContent = say(`${name}.name`);
  one("#words").textContent = say(`${name}.words`);
  one("#state").textContent = known.has(name)
    ? say("known")
    : reachable(parent)
      ? say("learn")
      : say("after", say(`${parent}.name`));
}

function draw() {
  one("#points").textContent = pointsLeft();
  for (const [name, , , parent] of STARS) {
    const { star, line } = drawn.get(name);
    star.classList.toggle("known", known.has(name));
    star.classList.toggle("open", reachable(parent) && pointsLeft() > 0);
    line?.classList.toggle("lit", known.has(name));
  }
  localStorage.setItem("known", JSON.stringify([...known]));
}

function learn(data, star) {
  const [name, , , parent] = data;
  if (known.has(name)) {
    return;
  }
  if (!reachable(parent) || pointsLeft() === 0) {
    star.classList.add("refused");
    return;
  }
  known.add(name);
  host.play("minecraft:block.amethyst_block.chime");
  draw();
  tell(data);
}

sky();
for (const data of STARS) {
  const [name, x, y, parent] = data;
  drawn.set(name, { line: parent && link(places.get(parent), { x, y }) });
}
for (const data of STARS) {
  const [name, x, y, , item] = data;
  const star = document.createElement("button");
  star.className = "star";
  star.style.cssText = `left:${x}px;top:${y}px`;
  star.innerHTML = `<i></i><img src="item:minecraft:${item}">`;
  star.addEventListener("click", () => learn(data, star));
  star.addEventListener("mouseenter", () => tell(data));
  star.addEventListener("focus", () => tell(data));
  star.addEventListener("animationend", () => star.classList.remove("refused"));
  one("#map").append(star);
  drawn.get(name).star = star;
}
one("#forget").addEventListener("click", () => {
  known.clear();
  known.add("home");
  draw();
});
draw();
tell(STARS[0]);
