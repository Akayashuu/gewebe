package io.github.akayashuu.gewebe.script;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.source.SyntaxException;
import org.junit.jupiter.api.Test;

final class ObserverTest {
    private final Desk desk = new Desk();

    @Test
    void changesOfTheTreeAreToldTogetherOnceTheScriptIsDone() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <ul id="list" class="old"><li>a</li></ul>
                        <script>
                          const list = document.querySelector("#list");
                          const watch = new MutationObserver((records) => {
                            for (const one of records) {
                              const added = one.addedNodes.map((node) => node.textContent);
                              const gone = one.removedNodes.map((node) => node.textContent);
                              console.log(one.type, one.attributeName, one.oldValue, added, gone);
                            }
                          });
                          watch.observe(list, {
                            subtree: true, childList: true, characterData: true,
                            attributeOldValue: true,
                          });
                          list.className = "new";
                          const item = document.createElement("li");
                          item.textContent = "b";
                          list.append(item);
                          item.firstChild.data = "c";
                          list.firstElementChild.remove();
                          console.log("done");
                        </script>
                        """)) {
            assertThat(page.scripted()).isTrue();
            assertThat(desk.wrong()).isEmpty();
            assertThat(desk.said())
                    .containsExactly(
                            "done",
                            "attributes class old [] []",
                            "childList null null [ \"c\" ] []",
                            "characterData null null [] []",
                            "childList null null [] [ \"a\" ]");
        }
    }

    @Test
    void aDisconnectedObserverHearsNothing() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <p id="one"></p>
                        <script>
                          const watch = new MutationObserver(() => console.log("told"));
                          watch.observe(one = document.querySelector("#one"), { attributes: true });
                          one.title = "a";
                          console.log(watch.takeRecords().length);
                          watch.disconnect();
                          one.title = "b";
                        </script>
                        """)) {
            assertThat(page.scripted()).isTrue();
            assertThat(desk.wrong()).isEmpty();
            assertThat(desk.said()).containsExactly("1");
        }
    }

    @Test
    void aSizeIsToldAtFirstAndEachTimeItChanges() throws SyntaxException {
        try (Page page =
                desk.open(
                        """
                        <style>
                          body { margin: 0; }
                          div { padding: 5px; height: 20px; border: 1px solid red; }
                        </style>
                        <div></div>
                        <script>
                          const watch = new ResizeObserver(([entry]) => {
                            const { width, height, left } = entry.contentRect;
                            console.log(width, height, left, entry.borderBoxSize[0].inlineSize);
                          });
                          watch.observe(document.querySelector("div"));
                        </script>
                        """)) {
            page.advance(10);
            page.advance(10);
            page.view().resize(new Size(100, 100));
            page.advance(10);

            assertThat(desk.wrong()).isEmpty();
            assertThat(desk.said()).containsExactly("188 20 5 200", "88 20 5 100");
        }
    }
}
