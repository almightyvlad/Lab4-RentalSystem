
package service;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import config.ApplicationConfig;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import model.Owner;
import model.Property;
import model.RentalContract;
import model.Tenant;
import org.junit.jupiter.api.Test;
import repository.RentalContractRepository;
import repository.RentalContractRepositoryImpl;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class RentalServiceTest {

    @Test
    void testCreateContract() {
        RentalContractRepository repository = new RentalContractRepositoryImpl();
        RentalService service = new RentalService(repository);

        Property property = new Property(1, "Minsk, Lenina 10");
        Owner owner = new Owner(1, "Ivan");
        Tenant tenant = new Tenant(1, "Petr");

        RentalContract contract = new RentalContract(
                1,
                property,
                owner,
                tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 10)
        );

        assertDoesNotThrow(() -> service.createContract(contract));
    }

    @Test
    void testOverlappingPeriod() {
        RentalContractRepository repository = new RentalContractRepositoryImpl();
        RentalService service = new RentalService(repository);

        Property property = new Property(1, "Minsk, Lenina 10");
        Owner owner = new Owner(1, "Ivan");
        Tenant firstTenant = new Tenant(1, "Petr");
        Tenant secondTenant = new Tenant(2, "Alex");

        RentalContract firstContract = new RentalContract(
                1, property, owner, firstTenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 10)
        );

        RentalContract secondContract = new RentalContract(
                2, property, owner, secondTenant,
                LocalDate.of(2026, 9, 5),
                LocalDate.of(2026, 9, 15)
        );

        service.createContract(firstContract);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createContract(secondContract)
        );
    }

    @Test
    void testAnotherProperty() {
        RentalContractRepository repository = new RentalContractRepositoryImpl();
        RentalService service = new RentalService(repository);

        Property firstProperty = new Property(1, "Minsk, Lenina 10");
        Property secondProperty = new Property(2, "Minsk, Pobediteley 20");
        Owner owner = new Owner(1, "Ivan");
        Tenant firstTenant = new Tenant(1, "Petr");
        Tenant secondTenant = new Tenant(2, "Alex");

        RentalContract firstContract = new RentalContract(
                1, firstProperty, owner, firstTenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 10)
        );

        RentalContract secondContract = new RentalContract(
                2, secondProperty, owner, secondTenant,
                LocalDate.of(2026, 9, 5),
                LocalDate.of(2026, 9, 15)
        );

        service.createContract(firstContract);

        assertDoesNotThrow(() -> service.createContract(secondContract));
    }

    @Test
    void testEndDateBeforeStartDate() {
        Property property = new Property(1, "Minsk, Lenina 10");
        Owner owner = new Owner(1, "Ivan");
        Tenant tenant = new Tenant(1, "Petr");

        assertThrows(
                IllegalArgumentException.class,
                () -> new RentalContract(
                        1,
                        property,
                        owner,
                        tenant,
                        LocalDate.of(2026, 10, 10),
                        LocalDate.of(2026, 9, 1)
                )
        );
    }

    @Test
    void testSaveContractError() {
        RentalContractRepository repository = new RentalContractRepository() {
            @Override
            public void save(RentalContract contract) {
                throw new RuntimeException("Database error");
            }

            @Override
            public List<RentalContract> findByPropertyId(int propertyId) {
                return List.of();
            }

            @Override
            public List<RentalContract> findByTenantId(int tenantId) {
                return List.of();
            }

            @Override
            public java.util.Optional<RentalContract> findById(int id) {
                return java.util.Optional.empty();
            }

        };

        RentalService service = new RentalService(repository);

        Property property = new Property(1, "Minsk, Lenina 10");
        Owner owner = new Owner(1, "Ivan");
        Tenant tenant = new Tenant(1, "Petr");

        RentalContract contract = new RentalContract(
                1,
                property,
                owner,
                tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 10)
        );

        assertThrows(
                RuntimeException.class,
                () -> service.createContract(contract)
        );
    }

    @Test
    void testMinimumRentalDaysDev() {
        RentalService service = createService(
                new RentalContractRepositoryImpl(), "dev"
        );

        RentalContract contract = createContract(
                1, 1, new Tenant(1, "Petr"),
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 2)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createContract(contract)
        );
    }

    @Test
    void testMinimumRentalDaysTest() {
        RentalService service = createService(
                new RentalContractRepositoryImpl(), "test"
        );

        RentalContract contract = createContract(
                1, 1, new Tenant(1, "Petr"),
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createContract(contract)
        );
    }

    @Test
    void testZeroRentalDays() {
        RentalService service = new RentalService(
                new RentalContractRepositoryImpl()
        );

        RentalContract contract = createContract(
                1, 1, new Tenant(1, "Petr"),
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 1)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createContract(contract)
        );
    }

    @Test
    void testMaximumActiveApplicationsDev() {
        RentalContractRepository repository =
                new RentalContractRepositoryImpl();
        RentalService service = createService(repository, "dev");
        Tenant tenant = new Tenant(1, "Petr");

        service.createContract(createContract(
                1, 1, tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        ));

        service.createContract(createContract(
                2, 2, tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        ));

        RentalContract thirdContract = createContract(
                3, 3, tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createContract(thirdContract)
        );
    }

    @Test
    void testMaximumActiveApplicationsTest() {
        RentalContractRepository repository =
                new RentalContractRepositoryImpl();
        RentalService service = createService(repository, "test");
        Tenant tenant = new Tenant(1, "Petr");

        for (int i = 1; i <= 3; i++) {
            service.createContract(createContract(
                    i, i, tenant,
                    LocalDate.of(2026, 9, 1),
                    LocalDate.of(2026, 9, 10)
            ));
        }

        RentalContract fourthContract = createContract(
                4, 4, tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 10)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createContract(fourthContract)
        );
    }

    @Test
    void testInactiveApplicationDoesNotCount() {
        RentalContractRepository repository =
                new RentalContractRepositoryImpl();
        RentalService service = createService(repository, "dev");
        Tenant tenant = new Tenant(1, "Petr");

        RentalContract first = createContract(
                1, 1, tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        );

        service.createContract(first);

        service.createContract(createContract(
                2, 2, tenant,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        ));

        first.setStatus(RentalContract.Status.INACTIVE);

        assertDoesNotThrow(() -> service.createContract(
                createContract(
                        3, 3, tenant,
                        LocalDate.of(2026, 9, 1),
                        LocalDate.of(2026, 9, 5)
                )
        ));
    }


    @Test
    void testChangeStatusWithCorrectSecret() {
        RentalContractRepository repository = new RentalContractRepositoryImpl();
        RentalContract contract = createContract(
                100, 100, new Tenant(100, "Admin test"),
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        );
        repository.save(contract);

        RentalService service = new RentalService(
                repository,
                new ApplicationConfig("dev"),
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT),
                "test-admin-secret"
        );

        service.changeStatus(
                100, RentalContract.Status.INACTIVE, "test-admin-secret"
        );

        assertEquals(RentalContract.Status.INACTIVE, contract.getStatus());
    }

    @Test
    void testChangeStatusWithWrongSecret() {
        RentalContractRepository repository = new RentalContractRepositoryImpl();
        RentalContract contract = createContract(
                101, 101, new Tenant(101, "Admin test"),
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        );
        repository.save(contract);

        RentalService service = new RentalService(
                repository,
                new ApplicationConfig("dev"),
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT),
                "test-admin-secret"
        );

        assertThrows(SecurityException.class, () ->
                service.changeStatus(
                        101, RentalContract.Status.INACTIVE, "wrong-secret"
                )
        );

        assertEquals(RentalContract.Status.ACTIVE, contract.getStatus());
    }

    @Test
    void testChangeStatusUsingEnvironmentSecret() {
        String secret = System.getenv("ADMIN_SECRET");

        assumeTrue(
                secret != null && !secret.isBlank(),
                "ADMIN_SECRET is not configured"
        );

        RentalContractRepository repository = new RentalContractRepositoryImpl();

        RentalContract contract = createContract(
                102, 102, new Tenant(102, "Admin test"),
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 5)
        );

        repository.save(contract);

        RentalService service = new RentalService(
                repository,
                new ApplicationConfig("dev"),
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
        );

        service.changeStatus(
                102,
                RentalContract.Status.INACTIVE,
                secret
        );

        assertEquals(RentalContract.Status.INACTIVE, contract.getStatus());
    }

    @Test
    void testChangeStatusForMissingContract() {
        RentalContractRepository repository = new RentalContractRepositoryImpl();

        RentalService service = new RentalService(
                repository,
                new ApplicationConfig("dev"),
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT),
                "test-admin-secret"
        );

        assertThrows(IllegalArgumentException.class, () ->
                service.changeStatus(
                        999, RentalContract.Status.INACTIVE, "test-admin-secret"
                )
        );
    }

    private RentalService createService(
            RentalContractRepository repository,
            String environment
    ) {
        return new RentalService(
                repository,
                new ApplicationConfig(environment),
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
        );
    }

    private RentalContract createContract(
            int id,
            int propertyId,
            Tenant tenant,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return new RentalContract(
                id,
                new Property(propertyId, "Minsk, Test street " + propertyId),
                new Owner(1, "Ivan"),
                tenant,
                startDate,
                endDate
        );
    }



}
