const pages = host.pages();
const one = (selector) => document.querySelector(selector);
const say = (key) => host.translate(`marquetry.index.${key}`);

function element(tag, words) {
  const made = document.createElement(tag);
  made.textContent = words;
  return made;
}

function row(page) {
  const button = element("button", page.slice(page.indexOf(":") + 1));
  button.addEventListener("click", () => host.open(page));
  return button;
}

function found() {
  const wanted = one("#search").value.trim().toLowerCase();
  return pages.filter((page) => page.includes(wanted));
}

function show() {
  const packs = Map.groupBy(found(), (page) => page.split(":")[0]);
  one("#pages").replaceChildren(...[...packs].flatMap(([pack, inside]) => [element("h2", pack), ...inside.map(row)]));
  one("#pages").hidden = packs.size === 0;
  one("#none").hidden = packs.size > 0;
  one("#none").textContent = say(pages.length > 0 ? "unknown" : "none");
}

one("#search").placeholder = say("search");
one("#search").addEventListener("input", show);
one("#search").addEventListener("keydown", ({ key }) => {
  const [first] = found();
  if (key === "Enter" && first) {
    host.open(first);
  }
});
show();
