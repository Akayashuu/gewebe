package io.github.akayashuu.gewebe.fabric;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jspecify.annotations.Nullable;

record SheetState(
        Sheets sheets,
        Sheet sheet,
        Vertices vertices,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds)
        implements PictureInPictureRenderState {
    @Override
    public int x0() {
        return vertices.around().left();
    }

    @Override
    public int y0() {
        return vertices.around().top();
    }

    @Override
    public int x1() {
        return vertices.around().right();
    }

    @Override
    public int y1() {
        return vertices.around().bottom();
    }

    @Override
    public float scale() {
        return 1;
    }
}
