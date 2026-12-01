package com.olx.ads.repository;

import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.domain.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AdRepository extends JpaRepository<Ad, Long> {
    long countBySellerIdAndCategoryAndStatus(Long sellerId, Category category, AdStatus status);

    /** Null filters are ignored; price bounds are inclusive. */
    @Query("""
            select a from Ad a
            where (:category is null or a.category = :category)
              and (:status is null or a.status = :status)
              and (:minPrice is null or a.price >= :minPrice)
              and (:maxPrice is null or a.price <= :maxPrice)
            """)
    Page<Ad> search(Category category, AdStatus status, Long minPrice, Long maxPrice, Pageable pageable);
}
