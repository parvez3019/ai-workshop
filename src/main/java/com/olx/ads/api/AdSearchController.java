package com.olx.ads.api;

import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.domain.Category;
import com.olx.ads.repository.AdRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@RestController
public class AdSearchController {
    private static final int MAX_PAGE_SIZE = 100;
    private final AdRepository ads;

    public AdSearchController(AdRepository ads) {
        this.ads = ads;
    }

    @GetMapping("/ads/search")
    public SearchResponse search(@RequestParam(required = false) String category,
                                 @RequestParam(required = false) Long minPrice,
                                 @RequestParam(required = false) Long maxPrice,
                                 @RequestParam(required = false) String status,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be >= 0 and size >= 1");
        }
        if (size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "size must be at most " + MAX_PAGE_SIZE);
        }
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minPrice must not exceed maxPrice");
        }
        // id desc breaks createdAt ties so pages stay stable
        Page<Ad> result = ads.search(parse(Category.class, category, "category"), parse(AdStatus.class, status, "status"),
                minPrice, maxPrice, PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        return new SearchResponse(result.getContent(), page, size, result.getTotalElements());
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value, String name) {
        if (value == null || value.isBlank()) return null;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "unknown " + name + ": " + value);
        }
    }

    public record SearchResponse(List<Ad> items, int page, int size, long total) {
    }
}
