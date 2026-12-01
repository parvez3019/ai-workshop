package com.olx.ads.service;

import com.olx.ads.domain.Category;

import java.util.Map;

/** Body for create (all fields) and edit (only the fields that change; the rest null). */
public record AdRequest(String title, String description, Category category, Long price,
                        Map<String, String> attributes, Long sellerId) {
}
