package com.taimoor.store.repository;

import com.taimoor.store.model.Category;
import com.taimoor.store.model.Product;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySku(String sku);
    boolean existsBySku(String sku);

    Page<Product> findByCategory(Category category, Pageable pageable);
    Page<Product> findByActive(boolean active, Pageable pageable);
    Page<Product> findByCategoryAndActive(Category category, boolean active, Pageable pageable);

    @Query("select p from Product p where lower(p.name) like lower(concat('%', :q, '%'))"
            + " or lower(p.description) like lower(concat('%', :q, '%'))"
            + " or lower(p.sku) like lower(concat('%', :q, '%'))")
    Page<Product> search(@Param("q") String q, Pageable pageable);

    /** Products at or below the given stock level, for the low-stock report. */
    Page<Product> findByStockQuantityLessThanEqual(int threshold, Pageable pageable);
}
