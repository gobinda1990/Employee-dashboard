package comtax.gov.webapp.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import comtax.gov.webapp.model.TransferOrder;

public interface TransferOrderRepository extends JpaRepository<TransferOrder, String> {
}
