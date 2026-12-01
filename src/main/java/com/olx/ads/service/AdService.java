package com.olx.ads.service;

import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.moderation.ModerationClient;
import com.olx.ads.repository.AdRepository;
import com.olx.ads.repository.SellerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.HashMap;
import java.util.List;

@Service
@Transactional
public class AdService {
    private final AdRepository ads;
    private final SellerRepository sellers;
    private final Clock clock;
    private final ModerationClient moderation;

    public AdService(AdRepository ads, SellerRepository sellers, Clock clock, ModerationClient moderation) {
        this.ads = ads;
        this.sellers = sellers;
        this.clock = clock;
        this.moderation = moderation;
    }

    public Ad create(AdRequest request) {
        if (!sellers.existsById(request.sellerId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "unknown seller");
        }
        Ad ad = new Ad();
        ad.setTitle(request.title());
        ad.setDescription(request.description());
        ad.setCategory(request.category());
        ad.setPrice(request.price());
        ad.setAttributes(request.attributes() == null ? new HashMap<>() : new HashMap<>(request.attributes()));
        ad.setSellerId(request.sellerId());
        ad.setStatus(AdStatus.DRAFT);
        ad.setCreatedAt(clock.instant());
        return ads.save(ad);
    }

    public Ad get(long id) {
        return ads.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ad not found"));
    }

    @Transactional(readOnly = true)
    public List<Ad> list() {
        return ads.findAll();
    }

    /** Asks moderation about the ad. Rejected: REJECTED with the reason. Otherwise unchanged. */
    public Ad moderate(long id) {
        Ad ad = get(id);
        ModerationClient.ModerationResult result = moderation.moderate(ad);
        if (!result.approved()) {
            ad.setStatus(AdStatus.REJECTED);
            ad.setRejectionReason(result.reason());
        }
        return ad;
    }

    public Ad submit(long id) { throw notImplemented(); }

    public Ad approve(long id) { throw notImplemented(); }

    public Ad reject(long id, String reason) { throw notImplemented(); }

    public Ad edit(long id, AdRequest changes) { throw notImplemented(); }

    public Ad renew(long id) { throw notImplemented(); }

    public Ad pause(long id) { throw notImplemented(); }

    public Ad resume(long id) { throw notImplemented(); }

    public Ad sell(long id) { throw notImplemented(); }

    private static ResponseStatusException notImplemented() {
        return new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "not implemented");
    }
}
