package io.github.akayashuu.gewebe.fabric;

import static org.assertj.core.api.Assertions.assertThat;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

final class AddressTest {
    private final Address address =
            new Address(Identifier.fromNamespaceAndPath("shop", "town/main"));

    @Test
    void pagesAreFilesOfTheirPack() {
        assertThat(address.file())
                .isEqualTo(Identifier.fromNamespaceAndPath("shop", "pages/town/main.html"));
        assertThat(Address.of(address.file())).isEqualTo(address);
    }

    @Test
    void namesAreFoundNextToThePage() {
        assertThat(address.file("main.css"))
                .contains(Identifier.fromNamespaceAndPath("shop", "pages/town/main.css"));
        assertThat(address.file("../theme.css"))
                .contains(Identifier.fromNamespaceAndPath("shop", "pages/theme.css"));
    }

    @Test
    void wholeIdentifiersReachOtherPacks() {
        assertThat(address.file("minecraft:textures/item/apple.png"))
                .contains(Identifier.withDefaultNamespace("textures/item/apple.png"));
    }

    @Test
    void namesOutsideThePackAreNotFound() {
        assertThat(address.file("../../../secret")).isEmpty();
        assertThat(address.file("/secret")).isEmpty();
        assertThat(address.file("Not A Name")).isEmpty();
    }
}
