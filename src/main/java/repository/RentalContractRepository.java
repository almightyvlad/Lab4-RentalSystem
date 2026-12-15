package repository;

import model.RentalContract;

import java.util.List;
import java.util.Optional;

public interface RentalContractRepository {
    void save(RentalContract contract);

    List<RentalContract> findByPropertyId(int propertyId);

    List<RentalContract> findByTenantId(int tenantId);

    Optional<RentalContract> findById(int id);
}
