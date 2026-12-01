package com.olx.ads.stub;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Mutable at runtime so tests can make the stub slow or failing. */
@Component
public class ModerationStubSettings {
    private final long defaultDelayMs;
    private final boolean defaultFail;
    @Getter @Setter
    private volatile long delayMs;
    @Getter @Setter
    private volatile boolean fail;

    public ModerationStubSettings(@Value("${moderation.stub.delay-ms:0}") long delayMs,
                                  @Value("${moderation.stub.fail:false}") boolean fail) {
        this.defaultDelayMs = delayMs;
        this.defaultFail = fail;
        reset();
    }

    public void reset() {
        delayMs = defaultDelayMs;
        fail = defaultFail;
    }
}
