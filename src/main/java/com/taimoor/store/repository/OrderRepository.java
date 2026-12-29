package com.taimoor.store.repository;

import com.taimoor.store.model.Order;
import com.taimoor.store.model.OrderStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);

    Page<Order> findByCustomerKey(String customerKey, Pageable pageable);
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    Page<Order> findByCustomerKeyAndStatus(String customerKey, OrderStatus status, Pageable pageable);

    long countByStatus(OrderStatus status);

    /** Revenue from every order that was not cancelled. */
    @Query("select coalesce(sum(o.totalMinor), 0) from Order o where o.status <> 'CANCELLED'")
    long totalRevenueMinor();

    /** Order with its line items loaded in one query (see the no-transaction regression test). */
    @Query("select distinct o from Order o left join fetch o.items where o.orderNumber = :orderNumber")
    Optional<Order> findWithItemsByOrderNumber(@Param("orderNumber") String orderNumber);
}
