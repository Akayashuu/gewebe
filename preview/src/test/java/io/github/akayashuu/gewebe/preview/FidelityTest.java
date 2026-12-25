package io.github.akayashuu.gewebe.preview;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.gewebe.geometry.Size;
import io.github.akayashuu.gewebe.raster.ImageCanvas;
import io.github.akayashuu.gewebe.raster.Letters;
import io.github.akayashuu.gewebe.script.Page;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.svg.Album;
import io.github.akayashuu.gewebe.view.Surroundings;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import javax.imageio.ImageIO;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class FidelityTest {
    private static final int SIDE = 200;
    private static final int CLOSE = 40;
    private static final double MOST = 0.01;

    @ParameterizedTest
    @ValueSource(
            strings = {
                "borders",
                "rims",
                "cuts",
                "blends",
                "layers",
                "drawings",
                "icons",
                "canvas"
            })
    void aPageLooksLikeInChrome(String name) throws IOException, SyntaxException {
        BufferedImage ours = drawn(text(name));
        Path folder = Files.createDirectories(Path.of("build", "fidelity"));
        ImageIO.write(ours, "png", folder.resolve(name + ".png").toFile());

        assertThat(different(ours, ImageIO.read(file(name + ".png")))).isLessThan(MOST);
    }

    private static BufferedImage drawn(String markup) throws SyntaxException {
        Folder folder = new Folder(Path.of("").toAbsolutePath());
        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 1);
        Letters letters = new Letters(font, folder::picture, new Album(folder::read));
        Size size = new Size(SIDE, SIDE);
        ImageCanvas canvas = new ImageCanvas(size, 1, letters);
        try (Page page = Page.open(markup, folder, Surroundings.alone(letters), size)) {
            page.advance(1);
            page.view().draw(canvas);
        }
        BufferedImage whole = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB);
        Graphics2D pen = whole.createGraphics();
        pen.setPaint(Color.WHITE);
        pen.fillRect(0, 0, SIDE, SIDE);
        pen.drawImage(canvas.image(), 0, 0, null);
        pen.dispose();
        return whole;
    }

    private static double different(BufferedImage ours, BufferedImage theirs) {
        int different = 0;
        for (int at = 0; at < SIDE * SIDE; at++) {
            int x = at % SIDE;
            int y = Math.floorDiv(at, SIDE);
            if (away(new Color(ours.getRGB(x, y)), new Color(theirs.getRGB(x, y))) > CLOSE) {
                different++;
            }
        }
        return (double) different / (SIDE * SIDE);
    }

    private static int away(Color one, Color other) {
        return Math.max(
                Math.abs(one.getRed() - other.getRed()),
                Math.max(
                        Math.abs(one.getGreen() - other.getGreen()),
                        Math.abs(one.getBlue() - other.getBlue())));
    }

    private static String text(String name) throws IOException {
        try (InputStream page = file(name + ".html")) {
            return new String(page.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static InputStream file(String name) {
        return Objects.requireNonNull(FidelityTest.class.getResourceAsStream("/fidelity/" + name));
    }
}
