package travel.tripforge.loyalty.account;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsTransactionRepository extends JpaRepository<PointsTransaction, Long> {

    Optional<PointsTransaction> findByReference(String reference);

    boolean existsByReference(String reference);

    List<PointsTransaction> findByCustomerIdOrderByCreatedAtDescIdDesc(String customerId, Pageable pageable);
}
