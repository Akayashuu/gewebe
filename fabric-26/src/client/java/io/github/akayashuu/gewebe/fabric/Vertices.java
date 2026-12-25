package io.github.akayashuu.gewebe.fabric;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

final class Vertices {
    private static final Matrix3x2fc STILL = new Matrix3x2f();

    private static final int CORNERS = 4;

    private record Vertex(Vector2f place, Vector2f source, int colour) {}

    private final List<Vertex> all = new ArrayList<>();

    boolean empty() {
        return all.isEmpty();
    }

    void add(Vector2f place, int colour) {
        all.add(new Vertex(place, place, colour));
    }

    void add(Vector2f place, Vector2f source, int colour) {
        all.add(new Vertex(place, source, colour));
    }

    void colours(VertexConsumer out) {
        for (Vertex vertex : facing()) {
            out.addVertexWith2DPose(STILL, vertex.place.x, vertex.place.y).setColor(vertex.colour);
        }
    }

    void pictures(VertexConsumer out) {
        for (Vertex vertex : facing()) {
            out.addVertexWith2DPose(STILL, vertex.place.x, vertex.place.y)
                    .setUv(vertex.source.x, vertex.source.y)
                    .setColor(vertex.colour);
        }
    }

    private List<Vertex> facing() {
        List<Vertex> facing = new ArrayList<>(all.size());
        for (int at = 0; at + CORNERS <= all.size(); at += CORNERS) {
            List<Vertex> face = all.subList(at, at + CORNERS);
            facing.addAll(turnedAway(face) ? face.reversed() : face);
        }
        return facing;
    }

    private static boolean turnedAway(List<Vertex> face) {
        double turn = 0;
        for (int at = 0; at < CORNERS; at++) {
            Vector2f from = face.get(at).place;
            Vector2f to = face.get((at + 1) % CORNERS).place;
            turn += (double) from.x * to.y - (double) to.x * from.y;
        }
        return turn > 0;
    }

    ScreenRectangle around() {
        float left = Float.POSITIVE_INFINITY;
        float top = Float.POSITIVE_INFINITY;
        float right = Float.NEGATIVE_INFINITY;
        float bottom = Float.NEGATIVE_INFINITY;
        for (Vertex vertex : all) {
            left = Math.min(left, vertex.place.x);
            top = Math.min(top, vertex.place.y);
            right = Math.max(right, vertex.place.x);
            bottom = Math.max(bottom, vertex.place.y);
        }
        int x = (int) Math.floor(left);
        int y = (int) Math.floor(top);
        return new ScreenRectangle(x, y, (int) Math.ceil(right) - x, (int) Math.ceil(bottom) - y);
    }
}
