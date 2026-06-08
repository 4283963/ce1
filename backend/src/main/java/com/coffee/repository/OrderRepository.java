package com.coffee.repository;

import com.coffee.entity.CoffeeOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<CoffeeOrder, Long> {

    Optional<CoffeeOrder> findByOrderNo(String orderNo);

    Optional<CoffeeOrder> findByPickupCode(String pickupCode);

    List<CoffeeOrder> findByStatusOrderByCreatedAtAsc(CoffeeOrder.OrderStatus status);

    @Query("SELECT o FROM CoffeeOrder o WHERE o.status IN ?1 ORDER BY o.createdAt ASC")
    List<CoffeeOrder> findByStatusesOrderByCreatedAtAsc(List<CoffeeOrder.OrderStatus> statuses);

    boolean existsByPickupCode(String pickupCode);

    boolean existsByOrderNo(String orderNo);
}
