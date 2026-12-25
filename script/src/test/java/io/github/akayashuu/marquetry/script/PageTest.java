package io.github.akayashuu.marquetry.script;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.view.Key;
import io.github.akayashuu.marquetry.view.Press;
import io.github.akayashuu.marquetry.view.Surroundings;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class PageTest {
    private final Desk desk = new Desk();

    @Test
    void aClickRunsTheListenersInTheUsualOrder() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <div id="out"><button id="in">go</button></div>
                        <script>
                          const say = (name) => () => console.log(name);
                          window.addEventListener("click", say("window"), true);
                          document.addEventListener("click", say("document"));
                          document.querySelector("#out").addEventListener("click", say("out"));
                          document.getElementById("in").onclick = say("in");
                        </script>
                        """)) {
            Desk.click(page, "#in");

            assertThat(desk.said()).containsExactly("window", "in", "out", "document");
            assertThat(desk.wrong()).isEmpty();
        }
    }

    @Test
    void inlineHandlersKnowTheElementAndCanRefuse() throws SyntaxException {
        try (Page page =
                desk.open(
                        "<input type='checkbox' onclick='this.title = event.type; return"
                                + " false'>")) {
            Desk.click(page, "input");

            assertThat(Desk.find(page, "input").attribute("title")).contains("click");
            assertThat(Desk.find(page, "input").has("checked")).isFalse();
        }
    }

    @Test
    void theDocumentCanBeRebuiltFromScripts() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <ul id="list"></ul>
                        <script>
                          const list = document.querySelector("#list");
                          for (const name of ["a", "b", "c"]) {
                            const item = document.createElement("li");
                            item.textContent = name;
                            item.dataset.rowName = name;
                            item.classList.add("row", name);
                            list.append(item);
                          }
                          list.insertBefore(list.lastChild, list.firstChild);
                          list.querySelector(".b").remove();
                          list.insertAdjacentHTML("beforeend", "<li><b>d</b></li>");
                          list.children[0].style.backgroundColor = "red";
                          console.log(list.innerHTML);
                        </script>
                        """)) {
            assertThat(desk.wrong()).isEmpty();
            assertThat(Desk.words(page, "#list")).isEqualTo("cad");
            assertThat(desk.said())
                    .containsExactly(
                            "<li data-row-name=\"c\" class=\"row c\" style=\"background-color:"
                                    + " red\">c</li><li data-row-name=\"a\" class=\"row a\">a</li>"
                                    + "<li><b>d</b></li>");
        }
    }

    @Test
    void timersAndFramesFollowTheClockOfThePage() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <script>
                          setTimeout(() => console.log("late"), 50);
                          const every = setInterval(() => console.log("tick"), 20);
                          setTimeout(() => clearInterval(every), 45);
                          requestAnimationFrame((now) => console.log("frame " + now));
                        </script>
                        """)) {
            for (int frame = 0; frame < 10; frame++) {
                page.advance(10);
            }

            assertThat(desk.said()).containsExactly("frame 10", "tick", "tick", "late");
        }
    }

    @Test
    void promisesAndFetchEndBeforeTheNextFrame() throws SyntaxException {
        desk.with("shop.json", "{\"price\": 70}");
        try (Page page =
                desk.open(
                        """
                        <p></p>
                        <script>
                          (async () => {
                            const shop = await (await fetch("shop.json")).json();
                            document.querySelector("p").textContent = shop.price;
                          })();
                        </script>
                        """)) {
            assertThat(Desk.words(page, "p")).isEqualTo("70");
        }
    }

    @Test
    void modulesAndTypescriptAreBundledFromTheHost() throws SyntaxException {
        desk.with("lib/sum.ts", "export const sum = (a: number, b: number): number => a + b;");
        try (Page page =
                desk.open(
                        """
                        <script type="module" lang="ts">
                          import { sum } from "./lib/sum";
                          const total: number = sum(1, 2);
                          console.log(total);
                        </script>
                        """)) {
            assertThat(desk.wrong()).isEmpty();
            assertThat(desk.said()).containsExactly("3");
            assertThat(page.scripted()).isTrue();
        }
    }

    @Test
    void scriptsCallTheHostAndHearFromIt() throws SyntaxException {
        desk.with("add", given -> Json.of(given.get(0).number() + given.get(1).number()));
        try (Page page =
                desk.open(
                        """
                        <p></p>
                        <script>
                          addEventListener("energy", ({ detail }) => {
                            document.querySelector("p").textContent = host.add(detail.left, 1);
                          });
                        </script>
                        """)) {
            page.send("energy", Json.of(Map.of("left", Json.of(41))));

            assertThat(Desk.words(page, "p")).isEqualTo("42");
        }
    }

    @Test
    void errorsSayWhereTheyHappenAndTheRestGoesOn() throws SyntaxException {
        try (Page page =
                desk.open(
                        "<script>\nmissing();\n</script><script>let = ;</script>"
                                + "<script>console.log('still here');"
                                + " Promise.reject(new Error('lost'))</script>")) {
            assertThat(desk.wrong()).hasSize(3);
            assertThat(desk.wrong().get(0)).contains("missing").contains("page.html:2");
            assertThat(desk.wrong().get(1)).contains("SyntaxError").contains("page.html:3");
            assertThat(desk.wrong().get(2)).contains("lost");
            assertThat(desk.said()).containsExactly("still here");
            assertThat(page.scripted()).isTrue();
        }
    }

    @Test
    void anEndlessScriptIsStoppedAndThePageStays() throws SyntaxException {
        try (Page page =
                Page.open(
                        "<p>here</p><button onclick='for (;;);'>go</button>",
                        new Hasty(desk),
                        Surroundings.alone((words, font) -> words.length()),
                        new Size(200, 100))) {
            Desk.click(page, "button");
            Desk.click(page, "button");

            assertThat(page.scripted()).isFalse();
            assertThat(Desk.words(page, "p")).isEqualTo("here");
            assertThat(desk.wrong()).singleElement().asString().contains("more than 200 ms");
        }
    }

    private record Hasty(Desk desk) implements Host {
        @Override
        public Optional<String> read(String name) {
            return desk.read(name);
        }

        @Override
        public void report(Report report) {
            desk.report(report);
        }

        @Override
        public Duration patience() {
            return Duration.ofMillis(200);
        }
    }

    @Test
    void nothingOutsideThePageIsWithinReach() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <script>
                          console.log([typeof process, typeof Bun, typeof require].join());
                          import("node:fs").then(
                            () => console.log("imported"),
                            () => console.log("refused"),
                          );
                        </script>
                        """)) {
            assertThat(desk.said()).containsExactly("undefined,undefined,undefined", "refused");
            assertThat(page.scripted()).isTrue();
        }
    }

    @Test
    void stylesAddedByScriptsApplyAndComputedOnesAreRead() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <div id="a"></div>
                        <script>
                          const sheet = document.createElement("style");
                          sheet.textContent = "#a { width: 50%; height: 7px; color: #010203 }";
                          document.head.append(sheet);
                        </script>
                        <button onclick="
                          const a = document.getElementById('a');
                          console.log(getComputedStyle(a).color, a.getBoundingClientRect().width,
                            a.offsetHeight, matchMedia('(min-width: 150px)').matches)">b</button>
                        """)) {
            Desk.click(page, "button");

            assertThat(desk.said()).containsExactly("rgb(1, 2, 3) 100 7 true");
        }
    }

    @Test
    void whatIsKeptComesBack() throws SyntaxException {
        String markup =
                "<script>const n = Number(localStorage.getItem('n') ?? 0) + 1;"
                        + " localStorage.setItem('n', n); console.log(n)</script>";

        desk.open(markup).close();
        desk.open(markup).close();

        assertThat(desk.said()).containsExactly("1", "2");
    }

    @Test
    void keysReachScriptsWithTheirUsualNames() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <input>
                        <script>
                          document.querySelector("input").focus();
                          document.addEventListener("keydown", (event) => {
                            console.log(event.key);
                            if (event.key === "x") event.preventDefault();
                          });
                        </script>
                        """)) {
            for (String letter : List.of("a", "x", "b")) {
                page.view().press(Press.of(letter));
                page.view().type(letter);
            }
            page.view().press(Press.of(Key.LEFT));

            assertThat(Desk.value(page, "input")).isEqualTo("ab");
            assertThat(desk.said()).containsExactly("a", "x", "b", "ArrowLeft");
        }
    }

    @Test
    void aPageWithoutScriptsStartsNoEngine() throws SyntaxException {
        try (Page page = desk.open("<p>quiet</p>")) {
            assertThat(page.scripted()).isFalse();
            assertThat(desk.wrong()).isEmpty();
        }
    }
}
