package org.example;

import config.ApplicationConfig;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import repository.RentalContractRepositoryImpl;
import service.RentalService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws IOException {
        String environment = System.getenv().getOrDefault("APP_ENV", "dev");
        ApplicationConfig config = new ApplicationConfig(environment);

        System.out.println("Environment: " + config.getEnvironment());
        System.out.println("Minimum rental days: " + config.getMinRentalDays());
        System.out.println("Maximum active applications: "
                + config.getMaxActiveApplications());

        if (Boolean.getBoolean("demo.fail")) {
            throw new IllegalStateException(
                    "Intentional failure for rollback test"
            );
        }

        PrometheusMeterRegistry registry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        RentalService service = new RentalService(
                new RentalContractRepositoryImpl(),
                config,
                registry
        );

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8081), 0
        );

        server.createContext("/metrics", exchange -> {
            byte[] response = registry.scrape().getBytes();
            exchange.getResponseHeaders().set(
                    "Content-Type", "text/plain; version=0.0.4"
            );
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });

        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();

        System.out.println(
                "Metrics available at http://localhost:8081/metrics"
        );
    }
}