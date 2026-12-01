package com.olx.ads.activation;

import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.repository.AdRepository;
import com.olx.ads.repository.SellerRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;

/** Rejects activation when the seller already has the max ACTIVE ads in the category (rules/quotas.yml). */
@Component
public class SellerQuotaCheck implements ActivationCheck {
    private final AdRepository ads;
    private final SellerRepository sellers;
    private final Map<String, Integer> quotas;

    public SellerQuotaCheck(AdRepository ads, SellerRepository sellers) {
        this.ads = ads;
        this.sellers = sellers;
        try (InputStream in = new ClassPathResource("rules/quotas.yml").getInputStream()) {
            this.quotas = new Yaml().load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Optional<String> check(Ad ad) {
        Integer max = quotas.get(ad.getCategory().name().toLowerCase());
        if (max == null) return Optional.empty(); // no quota configured: unlimited
        // Two approvals for the same seller at once would both see room. Lock the seller so they run one by one.
        sellers.lockById(ad.getSellerId());
        long active = ads.countBySellerIdAndCategoryAndStatus(ad.getSellerId(), ad.getCategory(), AdStatus.ACTIVE);
        return active >= max ? Optional.of("quota exceeded") : Optional.empty();
    }
}
