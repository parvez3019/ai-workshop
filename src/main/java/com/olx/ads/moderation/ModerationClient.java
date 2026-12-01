package com.olx.ads.moderation;

import com.olx.ads.domain.Ad;

/** Asks the moderation service whether an ad may go live. The stub runs at /stub/moderation. */
public interface ModerationClient {
    ModerationResult moderate(Ad ad);

    record ModerationResult(boolean approved, String reason) {
    }
}
