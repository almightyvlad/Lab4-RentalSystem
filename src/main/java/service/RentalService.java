package service;

import model.RentalContract;
import repository.RentalContractRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.micrometer.prometheusmetrics.PrometheusConfig;

public class RentalService {
    private final RentalContractRepository repository;
    private final Counter operations;
    private final Counter successfulOperations;
    private final Counter failedOperations;

    private static final Logger logger = LoggerFactory.getLogger(RentalService.class);

    public RentalService(
            RentalContractRepository repository,
            PrometheusMeterRegistry registry
    ) {
        this.repository = repository;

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

    public RentalService(RentalContractRepository repository) {
        this(repository, new PrometheusMeterRegistry(PrometheusConfig.DEFAULT));
    }

    public void createContract(RentalContract contract) {
        operations.increment();

        try {
            if (contract.getStartDate().isAfter(contract.getEndDate())) {
                throw new IllegalArgumentException(
                        "Start date cannot be after end date"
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

    private boolean hasOverlappingContract(RentalContract newContract) {
        return repository.findByPropertyId(newContract.getProperty().getId())
                .stream()
                .anyMatch(contract -> periodsOverlap(contract, newContract));
    }

    private boolean periodsOverlap(
            RentalContract first,
            RentalContract second
    ) {
        return !first.getStartDate().isAfter(second.getEndDate())
                && !second.getStartDate().isAfter(first.getEndDate());
    }
}