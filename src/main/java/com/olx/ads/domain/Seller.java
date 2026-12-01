package com.olx.ads.domain;

import lombok.Getter;
import lombok.Setter;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
@Getter
@Setter
public class Seller {
    @Id
    private Long id;
    private String name;
    private boolean trusted;
}
