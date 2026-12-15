package repository;

import model.RentalContract;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RentalContractRepositoryImpl implements RentalContractRepository {
    private final List<RentalContract> contracts = new ArrayList<>();

    @Override
    public void save(RentalContract contract) {
        contracts.add(contract);
    }

    @Override
    public List<RentalContract> findByPropertyId(int propertyId) {
        return contracts.stream()
                .filter(contract -> contract.getProperty().getId() == propertyId)
                .toList();
    }

    @Override
    public List<RentalContract> findByTenantId(int tenantId) {
        return contracts.stream()
                .filter(contract -> contract.getTenant().getId() == tenantId)
                .toList();
    }

    @Override
    public Optional<RentalContract> findById(int id) {
        return contracts.stream()
                .filter(contract -> contract.getId() == id)
                .findFirst();
    }
}
