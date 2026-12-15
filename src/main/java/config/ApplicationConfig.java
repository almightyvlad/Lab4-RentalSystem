package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class ApplicationConfig {
    private final Properties properties = new Properties();

    public ApplicationConfig(String environment) {
        if (!environment.equals("dev") && !environment.equals("test")) {
            throw new IllegalArgumentException(
                    "Unknown environment: " + environment
            );
        }

        Path configPath = Path.of("config", environment + ".properties");

        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Cannot load configuration: " + configPath, e
            );
        }

        requireProperty("app.environment");
        requireProperty("min.rental.days");
        requireProperty("max.active.applications");
    }

    public String getEnvironment() {
        return properties.getProperty("app.environment");
    }

    public int getMinRentalDays() {
        return Integer.parseInt(properties.getProperty("min.rental.days"));
    }

    public int getMaxActiveApplications() {
        return Integer.parseInt(properties.getProperty("max.active.applications"));
    }

    private void requireProperty(String name) {
        if (properties.getProperty(name) == null
                || properties.getProperty(name).isBlank()) {
            throw new IllegalStateException(
                    "Missing configuration property: " + name
            );
        }
    }
}
