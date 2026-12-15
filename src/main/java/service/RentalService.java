package service;

import config.ApplicationConfig;
import model.RentalContract;
import repository.RentalContractRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.micrometer.prometheusmetrics.PrometheusConfig;

import java.time.temporal.ChronoUnit;

public class RentalService {
    private final RentalContractRepository repository;
    private final ApplicationConfig config;
    private final String adminSecret;

    private final Counter operations;
    private final Counter successfulOperations;
    private final Counter failedOperations;

    private static final Logger logger =
            LoggerFactory.getLogger(RentalService.class);

    public RentalService(
            RentalContractRepository repository,
            ApplicationConfig config,
            PrometheusMeterRegistry registry
    ) {
        this(repository, config, registry, System.getenv("ADMIN_SECRET"));
    }

    public RentalService(
            RentalContractRepository repository,
            ApplicationConfig config,
            PrometheusMeterRegistry registry,
            String adminSecret
    ) {
        this.repository = repository;
        this.config = config;
        this.adminSecret = adminSecret;

        operations = Counter.builder("rental_operations_total")
                .description("Total number of rental attempts")
                .register(registry);

        successfulOperations = Counter.builder("rental_success_total")
                .description("Successful rental operations")
                .register(registry);

        failedOperations = Counter.builder("rental_failed_total")
                .description("Failed rental operations")
                .register(registry);
    }

    public RentalService(
            RentalContractRepository repository,
            PrometheusMeterRegistry registry
    ) {
        this(
                repository,
                new ApplicationConfig(
                        System.getProperty("app.environment", "dev")
                ),
                registry
        );
    }

    public RentalService(RentalContractRepository repository) {
        this(repository, new PrometheusMeterRegistry(PrometheusConfig.DEFAULT));
    }

    public void createContract(RentalContract contract) {
        operations.increment();

        try {
            long rentalDays = ChronoUnit.DAYS.between(
                    contract.getStartDate(),
                    contract.getEndDate()
            );

            if (rentalDays <= 0) {
                throw new IllegalArgumentException(
                        "Rental period must be greater than zero days"
                );
            }

            if (rentalDays < config.getMinRentalDays()) {
                throw new IllegalArgumentException(
                        "Rental period is shorter than minimum: "
                                + config.getMinRentalDays() + " days"
                );
            }

            long activeApplications = repository
                    .findByTenantId(contract.getTenant().getId())
                    .stream()
                    .filter(existing ->
                            existing.getStatus() == RentalContract.Status.ACTIVE)
                    .count();

            if (activeApplications >= config.getMaxActiveApplications()) {
                throw new IllegalArgumentException(
                        "Maximum number of active applications reached"
                );
            }

            if (hasOverlappingContract(contract)) {
                throw new IllegalArgumentException(
                        "Property is already rented for this period"
                );
            }

            repository.save(contract);
            successfulOperations.increment();

            logger.info("Rental contract created: id={}", contract.getId());
        } catch (RuntimeException exception) {
            failedOperations.increment();
            logger.warn("Rental operation failed: {}", exception.getMessage());
            throw exception;
        }
    }

    public void changeStatus(
            int contractId,
            RentalContract.Status status,
            String secret
    ) {
        if (adminSecret == null || adminSecret.isBlank()
                || !adminSecret.equals(secret)) {
            throw new SecurityException("Invalid admin secret");
        }

        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }

        RentalContract contract = repository.findById(contractId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Contract not found: " + contractId)
                );

        contract.setStatus(status);
        logger.info("Rental contract status changed: id={}, status={}",
                contractId, status);
    }

    private boolean hasOverlappingContract(RentalContract newContract) {
        return repository.findByPropertyId(
                        newContract.getProperty().getId())
                .stream()
                .filter(existing ->
                        existing.getStatus() == RentalContract.Status.ACTIVE)
                .anyMatch(contract ->
                        periodsOverlap(contract, newContract));
    }

    private boolean periodsOverlap(
            RentalContract first,
            RentalContract second
    ) {
        return !first.getStartDate().isAfter(second.getEndDate())
                && !second.getStartDate().isAfter(first.getEndDate());
    }
}
