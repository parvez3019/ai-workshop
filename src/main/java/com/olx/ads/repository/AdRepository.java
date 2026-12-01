package com.olx.ads.repository;

import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdRepository extends JpaRepository<Ad, Long> {
    long countBySellerIdAndCategoryAndStatus(Long sellerId, Category category, AdStatus status);
}
