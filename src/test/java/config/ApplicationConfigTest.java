
package config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void testUnknownEnvironment() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ApplicationConfig("production", tempDir)
        );
    }

    @Test
    void testMissingConfigFile() {
        assertThrows(
                IllegalStateException.class,
                () -> new ApplicationConfig("dev", tempDir)
        );
    }

    @Test
    void testMissingProperty() throws IOException {
        writeConfig("""
                app.environment=dev
                max.active.applications=2
                """);

        assertThrows(
                IllegalStateException.class,
                () -> new ApplicationConfig("dev", tempDir)
        );
    }

    @Test
    void testNonNumericProperty() throws IOException {
        writeConfig("""
                app.environment=dev
                min.rental.days=abc
                max.active.applications=2
                """);

        assertThrows(
                IllegalStateException.class,
                () -> new ApplicationConfig("dev", tempDir)
        );
    }

    @Test
    void testZeroPropertyValue() throws IOException {
        writeConfig("""
                app.environment=dev
                min.rental.days=0
                max.active.applications=2
                """);

        assertThrows(
                IllegalStateException.class,
                () -> new ApplicationConfig("dev", tempDir)
        );
    }

    @Test
    void testNegativePropertyValue() throws IOException {
        writeConfig("""
                app.environment=dev
                min.rental.days=2
                max.active.applications=-1
                """);

        assertThrows(
                IllegalStateException.class,
                () -> new ApplicationConfig("dev", tempDir)
        );
    }

    private void writeConfig(String content) throws IOException {
        Files.writeString(
                tempDir.resolve("dev.properties"),
                content
        );
    }
}
