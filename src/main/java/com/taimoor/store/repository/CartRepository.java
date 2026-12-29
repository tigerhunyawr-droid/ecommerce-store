package com.taimoor.store.repository;

import com.taimoor.store.model.Cart;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByCustomerKey(String customerKey);

    /** Cart with its items and their products loaded in one query. */
    @Query("select distinct c from Cart c left join fetch c.items i left join fetch i.product"
            + " where c.customerKey = :customerKey")
    Optional<Cart> findWithItemsByCustomerKey(@Param("customerKey") String customerKey);
}
