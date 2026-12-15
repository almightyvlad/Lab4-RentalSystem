
package org.example;

import config.ApplicationConfig;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import model.Owner;
import model.Property;
import model.RentalContract;
import model.Tenant;
import repository.RentalContractRepository;
import repository.RentalContractRepositoryImpl;
import service.RentalService;

import java.time.LocalDate;

public class DemoApplication {

    public static void main(String[] args) {
        String environment = System.getProperty("app.environment", "dev");

        ApplicationConfig config = new ApplicationConfig(environment);

        if (Boolean.getBoolean("demo.fail")) {
            throw new IllegalStateException("Intentional failure for rollback test");
        }

        System.out.println("Environment: " + config.getEnvironment());
        System.out.println("Minimum rental days: " + config.getMinRentalDays());
        System.out.println("Maximum active applications: "
                + config.getMaxActiveApplications());

        RentalContractRepository repository =
                new RentalContractRepositoryImpl();

        RentalService service = new RentalService(
                repository,
                config,
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
        );

        Tenant tenant = new Tenant(1, "Test tenant");
        Owner owner = new Owner(1, "Test owner");
        LocalDate startDate = LocalDate.now();

        System.out.println("\n1. Checking minimum rental period:");

        try {
            RentalContract shortContract = new RentalContract(
                    100,
                    new Property(100, "Short rental property"),
                    owner,
                    tenant,
                    startDate,
                    startDate.plusDays(config.getMinRentalDays() - 1)
            );

            service.createContract(shortContract);

            throw new IllegalStateException(
                    "Short rental was unexpectedly accepted"
            );
        } catch (IllegalArgumentException exception) {
            System.out.println("Expected rejection: " + exception.getMessage());
        }

        System.out.println("\n2. Creating allowed rental applications:");

        for (int i = 1; i <= config.getMaxActiveApplications(); i++) {
            RentalContract contract = new RentalContract(
                    i,
                    new Property(i, "Property " + i),
                    owner,
                    tenant,
                    startDate,
                    startDate.plusDays(config.getMinRentalDays())
            );

            service.createContract(contract);

            System.out.println("Application created: " + contract.getId());
        }

        System.out.println("\n3. Checking maximum active applications:");

        try {
            RentalContract extraContract = new RentalContract(
                    999,
                    new Property(999, "Extra property"),
                    owner,
                    tenant,
                    startDate,
                    startDate.plusDays(config.getMinRentalDays())
            );

            service.createContract(extraContract);

            throw new IllegalStateException(
                    "Application limit was unexpectedly ignored"
            );
        } catch (IllegalArgumentException exception) {
            System.out.println("Expected rejection: " + exception.getMessage());
        }

        long activeApplications = repository.findByTenantId(tenant.getId())
                .stream()
                .filter(contract ->
                        contract.getStatus() == RentalContract.Status.ACTIVE)
                .count();

        if (activeApplications != config.getMaxActiveApplications()) {
            throw new IllegalStateException(
                    "Unexpected number of active applications"
            );
        }

        System.out.println("\nDemo completed successfully.");
        System.out.println("Active applications: " + activeApplications);
    }
}
