package com.olx.ads.domain;

import lombok.Getter;
import lombok.Setter;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Entity
@Getter
@Setter
public class Ad {
    @Id
    @GeneratedValue
    private Long id;
    private String title;
    @Column(length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    private Category category;
    private long price;
    @Enumerated(EnumType.STRING)
    private AdStatus status;

    /** Category attributes: year, km (cars), brand (mobiles), area (property). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "ad_attribute", joinColumns = @JoinColumn(name = "ad_id"))
    @MapKeyColumn(name = "attr_name")
    @Column(name = "attr_value")
    private Map<String, String> attributes = new HashMap<>();

    private Long sellerId;
    private Instant createdAt;
    private Instant approvedAt;
    private Instant expiresAt;
    private String rejectionReason;

    private int resubmitCount;
    private int renewalCount;
    private int pausedDays;
    /** Price at the last approval. Edits compare against it for the 20% rule. */
    private Long approvedPrice;
    private Instant pausedAt;
}
