package com.olx.ads.stub;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

/**
 * Fake moderation service, served by this same app.
 * POST /stub/moderation {"title": "...", "description": "..."}
 *   -> {"decision": "approve"} or {"decision": "reject", "reason": "prohibited content"}
 * Rejects when the title or description contains "banned".
 * Slow with moderation.stub.delay-ms; returns 500 with moderation.stub.fail=true.
 */
@RestController
@RequestMapping("/stub/moderation")
public class ModerationStubController {
    private final ModerationStubSettings settings;

    public ModerationStubController(ModerationStubSettings settings) {
        this.settings = settings;
    }

    @PostMapping
    public Decision moderate(@RequestBody Request request) throws InterruptedException {
        if (settings.getDelayMs() > 0) {
            Thread.sleep(settings.getDelayMs());
        }
        if (settings.isFail()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "moderation stub failure");
        }
        String text = (request.title() + " " + request.description()).toLowerCase(Locale.ROOT);
        return text.contains("banned") ? new Decision("reject", "prohibited content") : new Decision("approve", null);
    }

    public record Request(String title, String description) {
    }

    public record Decision(String decision, String reason) {
    }
}
