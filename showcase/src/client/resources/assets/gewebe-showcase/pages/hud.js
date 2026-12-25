const WIDTH = 2;
const one = (selector) => document.querySelector(selector);
const points = ["N", "NE", "E", "SE", "S", "SW", "W", "NW"];
const bars = [];
let slow = 0;

for (let turn = -180; turn <= 540; turn += 15) {
  const main = turn % 45 === 0;
  const mark = document.createElement(main ? "b" : "i");
  mark.style.left = `${turn * WIDTH}px`;
  if (main) {
    mark.textContent = points[(((turn / 45) % 8) + 8) % 8];
    mark.classList.toggle("north", mark.textContent === "N");
  }
  one("#tape").append(mark);
}
for (let count = 0; count < 48; count++) {
  bars.push(one("#bars").appendChild(document.createElement("i")));
}

const lengths = bars.map(() => 0);

function write(selector, words) {
  const element = one(selector);
  if (element.textContent !== words) {
    element.textContent = words;
  }
}

function frame(now) {
  const seen = host.look();
  if (seen) {
    const turn = (((seen.yaw + 180) % 360) + 360) % 360;
    one("#tape").style.transform = `translateX(${-turn * WIDTH}px)`;
    write("#heading", `${Math.round(turn) % 360}°`);
    write("#where", `${seen.x} ${seen.y} ${seen.z}`);
    write("#biome", host.translate(seen.biome));
    if (now - slow > 250) {
      slow = now;
      lengths.push(seen.frames);
      lengths.shift();
      const most = Math.max(...lengths, 1);
      bars.forEach((bar, rank) => (bar.style.transform = `scaleY(${Math.max(0.02, lengths[rank] / most)})`));
      write("#frames", `${seen.frames} fps`);
    }
  }
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);
