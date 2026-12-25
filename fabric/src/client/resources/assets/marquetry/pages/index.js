const pages = host.pages();
const list = document.querySelector("#pages");
const search = document.querySelector("#search");

function show(wanted) {
  list.replaceChildren(
    ...pages
      .filter((page) => page.includes(wanted.trim().toLowerCase()))
      .map((page) => {
        const button = document.createElement("button");
        button.textContent = page;
        button.addEventListener("click", () => host.open(page));
        const row = document.createElement("li");
        row.append(button);
        return row;
      }),
  );
}

search.placeholder = host.translate("marquetry.index.search");
search.addEventListener("input", () => show(search.value));
document.querySelector("#none").hidden = pages.length > 0;
show("");
