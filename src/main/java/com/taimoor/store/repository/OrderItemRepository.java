package com.taimoor.store.repository;

import com.taimoor.store.model.OrderItem;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Read-only sales aggregates for the admin dashboard. */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    interface TopSeller {
        Long getProductId();
        String getProductName();
        Long getUnitsSold();
    }

    @Query("select oi.productId as productId, oi.productName as productName,"
            + " sum(oi.quantity) as unitsSold from OrderItem oi"
            + " join oi.order o where o.status <> 'CANCELLED'"
            + " group by oi.productId, oi.productName order by sum(oi.quantity) desc")
    List<TopSeller> topSelling(Pageable pageable);
}
