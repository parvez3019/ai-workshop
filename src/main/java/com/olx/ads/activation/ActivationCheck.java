package com.olx.ads.activation;

import com.olx.ads.domain.Ad;

import java.util.Optional;

/**
 * Runs before an ad goes ACTIVE. Implement it as a Spring bean and the pipeline picks it up.
 * Return a reason to reject the ad, or empty to let it through.
 */
public interface ActivationCheck {
    Optional<String> check(Ad ad);
}
