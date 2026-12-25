package io.github.akayashuu.marquetry.preview;

import io.github.akayashuu.marquetry.script.Host;
import io.github.akayashuu.marquetry.script.Report;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;

final class Folder implements Host {
    private static final int TILE = 16;

    private final Path folder;
    private final Map<String, BufferedImage> pictures = new HashMap<>();

    Folder(Path folder) {
        this.folder = folder;
    }

    @Override
    public Optional<String> read(String name) {
        Optional<Path> file = file(name);
        try {
            return file.isPresent()
                    ? Optional.of(Files.readString(file.orElseThrow()))
                    : Optional.empty();
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
    }

    @Override
    public void report(Report report) {
        System.err.println(report.level() + " " + report.text());
    }

    BufferedImage picture(String name) {
        return pictures.computeIfAbsent(name, this::draw);
    }

    private BufferedImage draw(String name) {
        Optional<Path> file = file(name);
        try {
            BufferedImage read =
                    file.isPresent() ? ImageIO.read(file.orElseThrow().toFile()) : null;
            return read == null ? stand(name) : read;
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
    }

    private Optional<Path> file(String name) {
        if (name.contains(":")) {
            return Optional.empty();
        }
        Path file = folder.resolve(name).normalize();
        return Optional.of(file).filter(one -> one.startsWith(folder) && Files.isRegularFile(one));
    }

    private static BufferedImage stand(String name) {
        BufferedImage tile = new BufferedImage(TILE, TILE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pen = tile.createGraphics();
        pen.setColor(Color.getHSBColor(Math.floorMod(name.hashCode(), TILE) / (float) TILE, 1, 1));
        pen.fillOval(1, 1, TILE - 2, TILE - 2);
        pen.dispose();
        return tile;
    }
}
