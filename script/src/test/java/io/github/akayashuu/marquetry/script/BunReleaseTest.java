package io.github.akayashuu.marquetry.script;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class BunReleaseTest {
    @Test
    void anotherArchiveThanTheExpectedOneIsRefused(@TempDir Path folder) throws IOException {
        Path archive = Files.writeString(folder.resolve("bun.zip"), "not bun");
        Path program = folder.resolve("bun");

        assertThatExceptionOfType(EngineException.class)
                .isThrownBy(() -> BunRelease.LINUX_X64.unpack(archive, program))
                .withMessageContaining("not the expected one");
        assertThat(program).doesNotExist();
    }

    @Test
    void theBuildOfThisMachineHasAnAddress() throws EngineException {
        assertThat(BunRelease.current().address())
                .hasScheme("https")
                .hasHost("github.com")
                .satisfies(address -> assertThat(address.getPath()).contains(BunRelease.VERSION));
    }
}
