package com.olx.ads.activation;

import com.olx.ads.domain.Ad;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Runs every ActivationCheck bean. The first rejection reason wins. */
@Component
public class ActivationPipeline {
    private final ObjectProvider<ActivationCheck> checks;

    public ActivationPipeline(ObjectProvider<ActivationCheck> checks) {
        this.checks = checks;
    }

    public Optional<String> run(Ad ad) {
        return checks.orderedStream()
                .map(check -> check.check(ad))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
