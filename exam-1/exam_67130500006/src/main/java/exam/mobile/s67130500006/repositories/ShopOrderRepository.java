package exam.mobile.s67130500006.repositories;

import exam.mobile.s67130500006.entities.ShopOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long>, JpaSpecificationExecutor<ShopOrder> {
    boolean existsByCustomerId(Long id);
}
