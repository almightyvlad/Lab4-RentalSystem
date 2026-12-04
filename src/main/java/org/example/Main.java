
package org.example;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import model.*;
import repository.RentalContractRepositoryImpl;
import service.RentalService;

import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws Exception {
        PrometheusMeterRegistry registry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        RentalService service = new RentalService(
                new RentalContractRepositoryImpl(),
                registry
        );

        Property property = new Property(1, "Main Street 10");
        Owner owner = new Owner(1, "Owner");
        Tenant tenant = new Tenant(1, "Tenant");

        service.createContract(new RentalContract(
                1, property, owner, tenant,
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 15)
        ));

        try {
            service.createContract(new RentalContract(
                    2, property, owner, tenant,
                    LocalDate.of(2026, 12, 10),
                    LocalDate.of(2026, 12, 20)
            ));
        } catch (IllegalArgumentException ignored) {
            System.out.println("Expected error: property is already rented");
        }

        AtomicInteger contractIds = new AtomicInteger(3);
        AtomicInteger propertyIds = new AtomicInteger(2);

        var scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {
            int contractId = contractIds.getAndIncrement();

            // Успешное бронирование нового объекта
            Property newProperty = new Property(
                    propertyIds.getAndIncrement(),
                    "New Street " + contractId
            );

            service.createContract(new RentalContract(
                    contractId, newProperty, owner, tenant,
                    LocalDate.of(2026, 12, 5),
                    LocalDate.of(2026, 12, 15)
            ));

            // Неудачная попытка забронировать занятый объект
            try {
                service.createContract(new RentalContract(
                        contractIds.getAndIncrement(),
                        property, owner, tenant,
                        LocalDate.of(2026, 12, 10),
                        LocalDate.of(2026, 12, 20)
                ));
            } catch (IllegalArgumentException ignored) {
                System.out.println("Expected error: property is already rented");
            }

        }, 5, 5, TimeUnit.SECONDS);

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8081), 0
        );

        server.createContext("/metrics", exchange -> {
            String response = registry.scrape();
            byte[] bytes = response.getBytes();

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "text/plain; version=0.0.4; charset=utf-8"
            );

            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });

        server.start();

        System.out.println(
                "Metrics available at http://localhost:8081/metrics"
        );
        System.out.println("Rental operations run every 5 seconds");
    }
}
