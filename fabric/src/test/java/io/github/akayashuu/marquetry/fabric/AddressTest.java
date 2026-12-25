package io.github.akayashuu.marquetry.fabric;

import static org.assertj.core.api.Assertions.assertThat;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

final class AddressTest {
    private final Address address = new Address(Identifier.of("shop", "town/main"));

    @Test
    void pagesAreFilesOfTheirPack() {
        assertThat(address.file()).isEqualTo(Identifier.of("shop", "pages/town/main.html"));
        assertThat(Address.of(address.file())).isEqualTo(address);
    }

    @Test
    void namesAreFoundNextToThePage() {
        assertThat(address.file("main.css")).contains(Identifier.of("shop", "pages/town/main.css"));
        assertThat(address.file("../theme.css")).contains(Identifier.of("shop", "pages/theme.css"));
    }

    @Test
    void wholeIdentifiersReachOtherPacks() {
        assertThat(address.file("minecraft:textures/item/apple.png"))
                .contains(Identifier.ofVanilla("textures/item/apple.png"));
    }

    @Test
    void namesOutsideThePackAreNotFound() {
        assertThat(address.file("../../../secret")).isEmpty();
        assertThat(address.file("/secret")).isEmpty();
        assertThat(address.file("Not A Name")).isEmpty();
    }
}
