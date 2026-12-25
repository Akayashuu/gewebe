package io.github.akayashuu.marquetry.preview;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.akayashuu.marquetry.source.SyntaxException;
import java.awt.Color;
import java.awt.FontFormatException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class MainTest {
    @TempDir private Path folder;

    @Test
    void aPageAndItsStyleSheetBecomeAnImage()
            throws IOException, FontFormatException, SyntaxException {
        Files.writeString(folder.resolve("page.css"), "body { margin: 0; background: #00ff00; }");
        Path page = folder.resolve("page.html");
        Files.writeString(page, "<link rel=\"stylesheet\" href=\"page.css\"><body>hello</body>");

        BufferedImage image = draw(page, "100", "50", "3");

        assertThat(image.getWidth()).isEqualTo(300);
        assertThat(image.getHeight()).isEqualTo(150);
        assertThat(new Color(image.getRGB(299, 149))).isEqualTo(Color.GREEN);
    }

    @Test
    void timePassesBeforeTheImageIsDrawn()
            throws IOException, FontFormatException, SyntaxException {
        Path page = folder.resolve("page.html");
        Files.writeString(
                page,
                """
                <style>
                  @keyframes fill { from { background: #f00; } to { background: #00f; } }
                  body { animation: fill 100ms forwards; }
                </style>
                <body></body>
                """);

        BufferedImage image = draw(page, "20", "20", "1", "200");

        assertThat(new Color(image.getRGB(10, 10))).isEqualTo(Color.BLUE);
    }

    private BufferedImage draw(Path page, String... wishes)
            throws IOException, FontFormatException, SyntaxException {
        Path image = folder.resolve("image.png");
        String[] arguments = new String[wishes.length + 2];
        arguments[0] = page.toString();
        arguments[1] = image.toString();
        System.arraycopy(wishes, 0, arguments, 2, wishes.length);
        Main.main(arguments);
        return ImageIO.read(image.toFile());
    }
}
