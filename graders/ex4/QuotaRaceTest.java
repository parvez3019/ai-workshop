package com.olx.ads;

import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.domain.Category;
import com.olx.ads.repository.AdRepository;
import com.olx.ads.scenario.MutableClock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;

// Same setup as ScenarioRunner, so both share one Spring context.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(MutableClock.Config.class)
class QuotaRaceTest {
    @Autowired TestRestTemplate http;
    @Autowired AdRepository ads;

    @Test
    void simultaneousApprovalsCannotBothUseTheLastQuotaSlot() throws Exception {
        ads.deleteAll();
        save(AdStatus.ACTIVE);                          // cars quota is 2: one slot left
        List<Long> pending = List.of(save(AdStatus.PENDING_REVIEW), save(AdStatus.PENDING_REVIEW));

        CountDownLatch start = new CountDownLatch(1);
        List<CompletableFuture<Void>> calls = pending.stream().map(id -> CompletableFuture.runAsync(() -> {
            try {
                start.await();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            http.postForEntity("/ads/" + id + "/approve", null, Map.class);
        })).toList();
        start.countDown();
        calls.forEach(CompletableFuture::join);

        long active = ads.countBySellerIdAndCategoryAndStatus(1L, Category.CARS, AdStatus.ACTIVE);
        assertThat(active).isEqualTo(2);
    }

    private long save(AdStatus status) {
        Ad ad = new Ad();
        ad.setTitle("Race car");
        ad.setDescription("Fast");
        ad.setCategory(Category.CARS);
        ad.setPrice(500_000);
        ad.setAttributes(new java.util.HashMap<>(Map.of("year", "2019", "km", "1000")));
        ad.setSellerId(1L);
        ad.setStatus(status);
        ad.setCreatedAt(Instant.parse("2026-01-01T10:00:00Z"));
        if (status == AdStatus.ACTIVE) ad.setExpiresAt(Instant.parse("2026-03-01T10:00:00Z"));
        return ads.save(ad).getId();
    }
}
