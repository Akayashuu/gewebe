package io.github.akayashuu.gewebe.fabric;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

record IconState(
        TrackingItemStackRenderState item,
        int size,
        Matrix3x2fc pose,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds)
        implements PictureInPictureRenderState {
    static IconState of(
            TrackingItemStackRenderState item,
            int size,
            Matrix3x2fc pose,
            @Nullable ScreenRectangle scissor) {
        ScreenRectangle around = new ScreenRectangle(0, 0, size, size).transformMaxBounds(pose);
        return new IconState(
                item, size, pose, scissor, scissor == null ? around : scissor.intersection(around));
    }

    @Override
    public int x0() {
        return 0;
    }

    @Override
    public int y0() {
        return 0;
    }

    @Override
    public int x1() {
        return size;
    }

    @Override
    public int y1() {
        return size;
    }

    @Override
    public float scale() {
        return size;
    }
}
