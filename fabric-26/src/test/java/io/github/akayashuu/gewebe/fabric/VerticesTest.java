package io.github.akayashuu.gewebe.fabric;

import static org.assertj.core.api.Assertions.assertThat;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Vector2f;
import org.junit.jupiter.api.Test;

final class VerticesTest {
    private static final int RED = 0xFFFF0000;

    @Test
    void theRoomTakenHoldsEveryCorner() {
        Vertices vertices = new Vertices();
        vertices.add(new Vector2f(1.5F, 2), RED);
        vertices.add(new Vector2f(4, 7.25F), RED);
        assertThat(vertices.around()).isEqualTo(new ScreenRectangle(1, 2, 3, 6));
    }
}
