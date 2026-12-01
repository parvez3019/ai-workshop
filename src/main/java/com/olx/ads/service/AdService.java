package com.olx.ads.service;

import com.olx.ads.activation.ActivationPipeline;
import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.domain.Category;
import com.olx.ads.domain.Seller;
import com.olx.ads.repository.AdRepository;
import com.olx.ads.repository.SellerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.olx.ads.domain.AdStatus.ACTIVE;
import static com.olx.ads.domain.AdStatus.DRAFT;
import static com.olx.ads.domain.AdStatus.EXPIRED;
import static com.olx.ads.domain.AdStatus.PAUSED;
import static com.olx.ads.domain.AdStatus.PENDING_REVIEW;
import static com.olx.ads.domain.AdStatus.REJECTED;
import static com.olx.ads.domain.AdStatus.SOLD;

/** Ad lifecycle rules. See src/test/resources/scenarios/lifecycle.csv for the agreed behaviour. */
@Service
@Transactional
public class AdService {
    private static final Map<Category, List<String>> REQUIRED = Map.of(
            Category.CARS, List.of("year", "km"),
            Category.MOBILES, List.of("brand"),
            Category.PROPERTY, List.of("area"));
    private static final Map<Category, Integer> LIVE_DAYS = Map.of(Category.CARS, 30, Category.MOBILES, 15, Category.PROPERTY, 60);
    private static final Map<Category, Integer> MAX_RENEWALS = Map.of(Category.CARS, 2, Category.MOBILES, 3, Category.PROPERTY, 1);
    private static final int MAX_RESUBMITS = 2;
    private static final int MAX_PAUSE_DAYS = 30;
    private static final int RENEW_DAYS_BEFORE = 7;
    private static final int RENEW_DAYS_AFTER = 14;
    private static final int PRICE_REVIEW_PERCENT = 20;

    private final AdRepository ads;
    private final SellerRepository sellers;
    private final ActivationPipeline activation;
    private final Clock clock;
    private final PriceValidator prices;

    public AdService(AdRepository ads, SellerRepository sellers, ActivationPipeline activation, Clock clock,
                     PriceValidator prices) {
        this.ads = ads;
        this.sellers = sellers;
        this.activation = activation;
        this.clock = clock;
        this.prices = prices;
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
        ad.setStatus(DRAFT);
        ad.setCreatedAt(clock.instant());
        return ads.save(ad);
    }

    public Ad get(long id) {
        return load(id);
    }

    @Transactional(readOnly = true)
    public List<Ad> list() {
        return ads.findAll();
    }

    /** Rule 1 (+ 3 for resubmits, + 8 for trusted sellers). */
    public Ad submit(long id) {
        Ad ad = load(id);
        require(ad, "submit", DRAFT, REJECTED);
        if (ad.getStatus() == REJECTED && locked(ad)) throw conflict("ad is locked");
        for (String attr : REQUIRED.get(ad.getCategory())) {
            String value = ad.getAttributes().get(attr);
            if (value == null || value.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, attr + " is required");
            }
        }
        prices.validate(ad.getCategory(), ad.getPrice());
        if (ad.getStatus() == REJECTED) ad.setResubmitCount(ad.getResubmitCount() + 1);
        ad.setRejectionReason(null);
        if (skipsReview(ad)) activate(ad);
        else ad.setStatus(PENDING_REVIEW);
        return ad;
    }

    /** Rule 2. */
    public Ad approve(long id) {
        Ad ad = load(id);
        require(ad, "approve", PENDING_REVIEW);
        activate(ad);
        return ad;
    }

    /** Rule 3. */
    public Ad reject(long id, String reason) {
        Ad ad = load(id);
        require(ad, "reject", PENDING_REVIEW);
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reason is required");
        }
        ad.setStatus(REJECTED);
        ad.setRejectionReason(reason);
        return ad;
    }

    /** Rule 4. Edits while PENDING_REVIEW are allowed and stay pending. */
    public Ad edit(long id, AdRequest changes) {
        Ad ad = load(id);
        require(ad, "edit", DRAFT, PENDING_REVIEW, REJECTED, ACTIVE);
        if (ad.getStatus() == REJECTED && locked(ad)) throw conflict("ad is locked");
        if (changes.price() != null || changes.category() != null) {
            prices.validate(Objects.requireNonNullElse(changes.category(), ad.getCategory()),
                    Objects.requireNonNullElse(changes.price(), ad.getPrice()));
        }

        boolean needsReview = false;
        if (changes.title() != null && !changes.title().equals(ad.getTitle())) {
            ad.setTitle(changes.title());
            needsReview = true;
        }
        if (changes.category() != null && changes.category() != ad.getCategory()) {
            ad.setCategory(changes.category());
            needsReview = true;
        }
        if (changes.price() != null) {
            needsReview |= bigPriceChange(ad, changes.price());
            ad.setPrice(changes.price());
        }
        if (changes.description() != null) ad.setDescription(changes.description());
        if (changes.attributes() != null) ad.setAttributes(new HashMap<>(changes.attributes()));

        if (ad.getStatus() == ACTIVE && needsReview && !skipsReview(ad)) ad.setStatus(PENDING_REVIEW);
        return ad;
    }

    /** Rule 5. The window is inclusive; renewal extends from the current expiry. */
    public Ad renew(long id) {
        Ad ad = load(id);
        require(ad, "renew", ACTIVE, EXPIRED);
        Instant now = clock.instant();
        if (now.isBefore(ad.getExpiresAt().minus(days(RENEW_DAYS_BEFORE)))) throw conflict("renewal window not open");
        if (now.isAfter(ad.getExpiresAt().plus(days(RENEW_DAYS_AFTER)))) throw conflict("renewal window closed");
        if (ad.getRenewalCount() >= MAX_RENEWALS.get(ad.getCategory())) throw conflict("renewal limit reached");
        ad.setRenewalCount(ad.getRenewalCount() + 1);
        ad.setExpiresAt(ad.getExpiresAt().plus(days(LIVE_DAYS.get(ad.getCategory()))));
        ad.setStatus(ACTIVE);
        return ad;
    }

    /** Rule 6. Up to 30 paused days over the ad's life; renewal does not reset them. */
    public Ad pause(long id) {
        Ad ad = load(id);
        require(ad, "pause", ACTIVE);
        if (ad.getPausedDays() >= MAX_PAUSE_DAYS) throw conflict("pause allowance used");
        ad.setStatus(PAUSED);
        ad.setPausedAt(clock.instant());
        return ad;
    }

    public Ad resume(long id) {
        Ad ad = load(id);
        require(ad, "resume", PAUSED);
        long paused = Duration.between(ad.getPausedAt(), clock.instant()).toDays();
        creditPause(ad, Math.min(paused, remainingPauseDays(ad)));
        ad.setStatus(ACTIVE);
        refreshExpiry(ad);
        return ad;
    }

    /** Rule 7. SOLD is terminal: every other action refuses it. */
    public Ad sell(long id) {
        Ad ad = load(id);
        require(ad, "sell", ACTIVE, PAUSED);
        ad.setStatus(SOLD);
        ad.setPausedAt(null);
        return ad;
    }

    // ---------- helpers ----------

    private Ad load(long id) {
        Ad ad = ads.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ad not found"));
        refreshExpiry(ad);
        return ad;
    }

    /** No scheduler: expiry is applied whenever an ad is read. Live on the expiry instant, EXPIRED after it. */
    private void refreshExpiry(Ad ad) {
        Instant now = clock.instant();
        if (ad.getStatus() == ACTIVE && now.isAfter(ad.getExpiresAt())) {
            ad.setStatus(EXPIRED);
        } else if (ad.getStatus() == PAUSED
                && now.isAfter(ad.getExpiresAt().plus(days(remainingPauseDays(ad))))) {
            creditPause(ad, remainingPauseDays(ad));
            ad.setStatus(EXPIRED);
        }
    }

    private void activate(Ad ad) {
        Optional<String> rejection = activation.run(ad);
        if (rejection.isPresent()) {
            ad.setStatus(REJECTED);
            ad.setRejectionReason(rejection.get());
            return;
        }
        Instant now = clock.instant();
        ad.setStatus(ACTIVE);
        ad.setApprovedAt(now);
        ad.setExpiresAt(now.plus(days(LIVE_DAYS.get(ad.getCategory()))));
        ad.setApprovedPrice(ad.getPrice());
    }

    private boolean bigPriceChange(Ad ad, long newPrice) {
        long base = Objects.requireNonNullElse(ad.getApprovedPrice(), ad.getPrice());
        return Math.abs(newPrice - base) * 100 > base * PRICE_REVIEW_PERCENT;
    }

    /** Rule 8: trusted sellers skip review, except in property. */
    private boolean skipsReview(Ad ad) {
        return ad.getCategory() != Category.PROPERTY
                && sellers.findById(ad.getSellerId()).map(Seller::isTrusted).orElse(false);
    }

    private static boolean locked(Ad ad) {
        return ad.getResubmitCount() >= MAX_RESUBMITS;
    }

    private static long remainingPauseDays(Ad ad) {
        return Math.max(0, MAX_PAUSE_DAYS - ad.getPausedDays());
    }

    private static void creditPause(Ad ad, long credit) {
        ad.setPausedDays(ad.getPausedDays() + (int) credit);
        ad.setExpiresAt(ad.getExpiresAt().plus(days(credit)));
        ad.setPausedAt(null);
    }

    private static void require(Ad ad, String action, AdStatus... allowed) {
        if (!List.of(allowed).contains(ad.getStatus())) throw conflict("cannot " + action + ": ad is " + ad.getStatus());
    }

    private static ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }

    private static Duration days(long n) {
        return Duration.ofDays(n);
    }
}
