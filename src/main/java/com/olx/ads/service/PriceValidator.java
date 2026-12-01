package com.olx.ads.service;

import com.olx.ads.domain.Category;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;

/** Price rules: positive, and within the per-category range in rules/price-rules.yml (inclusive). */
@Component
public class PriceValidator {
    private final Map<String, Map<String, Number>> rules;

    public PriceValidator() {
        try (InputStream in = getClass().getResourceAsStream("/rules/price-rules.yml")) {
            rules = new Yaml().load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void validate(Category category, long price) {
        if (price <= 0) throw badRequest("price must be positive");
        String name = category.name().toLowerCase();
        Map<String, Number> range = rules.get(name);
        if (price < range.get("min").longValue()) throw badRequest("price below minimum for " + name);
        if (price > range.get("max").longValue()) throw badRequest("price above maximum for " + name);
    }

    private static ResponseStatusException badRequest(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }
}
