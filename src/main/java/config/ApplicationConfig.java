
package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class ApplicationConfig {
    private final Properties properties = new Properties();
    private final String environment;
    private final int minRentalDays;
    private final int maxActiveApplications;

    public ApplicationConfig(String environment) {
        this(
                environment,
                resolveConfigPath(environment)
        );
    }

    private static Path resolveConfigPath(String environment) {
        String configuredPath = System.getProperty("app.config");

        if (configuredPath != null && !configuredPath.isBlank()) {
            return Path.of(configuredPath);
        }

        return Path.of("config").resolve(environment + ".properties");
    }

    ApplicationConfig(String environment, Path configPath) {
        if (!"dev".equals(environment) && !"test".equals(environment)) {
            throw new IllegalArgumentException(
                    "Unknown environment: " + environment
            );
        }

        this.environment = environment;

        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Cannot load configuration: " + configPath, e
            );
        }

        requireProperty("app.environment");

        if (!environment.equals(properties.getProperty("app.environment"))) {
            throw new IllegalStateException(
                    "Configuration environment does not match: " + environment
            );
        }

        this.minRentalDays = parsePositiveInteger("min.rental.days");
        this.maxActiveApplications =
                parsePositiveInteger("max.active.applications");
    }

    public String getEnvironment() {
        return properties.getProperty("app.environment");
    }

    public int getMinRentalDays() {
        return minRentalDays;
    }

    public int getMaxActiveApplications() {
        return maxActiveApplications;
    }

    private void requireProperty(String name) {
        String value = properties.getProperty(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing configuration property: " + name
            );
        }
    }

    private int parsePositiveInteger(String name) {
        requireProperty(name);

        try {
            int value = Integer.parseInt(properties.getProperty(name));

            if (value <= 0) {
                throw new IllegalStateException(
                        "Configuration property must be positive: " + name
                );
            }

            return value;
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Configuration property must be an integer: " + name, e
            );
        }
    }
}
