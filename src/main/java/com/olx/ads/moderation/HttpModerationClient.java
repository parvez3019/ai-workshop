package com.olx.ads.moderation;

import com.olx.ads.domain.Ad;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

/** Calls POST {moderation.base-url}/stub/moderation. */
@Component
public class HttpModerationClient implements ModerationClient {
    private final Environment env;
    private final RestClient http;

    public HttpModerationClient(Environment env) {
        this.env = env;
        Duration timeout = Duration.ofMillis(env.getProperty("moderation.timeout-ms", Long.class, 1000L));
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(timeout).build());
        factory.setReadTimeout(timeout);
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public ModerationResult moderate(Ad ad) {
        // Read per call: moderation.base-url uses local.server.port, which only exists once the server has started.
        String baseUrl = env.getRequiredProperty("moderation.base-url");
        Response response;
        try {
            response = http.post()
                    .uri(baseUrl + "/stub/moderation")
                    .body(Map.of("title", nullToEmpty(ad.getTitle()), "description", nullToEmpty(ad.getDescription())))
                    .retrieve()
                    .body(Response.class);
        } catch (RestClientException e) {
            // Slow or down: refuse the activation and leave the ad as it was. Never let it go live unchecked.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "moderation unavailable", e);
        }
        if (response == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "moderation unavailable");
        boolean approved = "approve".equals(response.decision());
        return new ModerationResult(approved, !approved && response.reason() == null ? "rejected by moderation" : response.reason());
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    record Response(String decision, String reason) {
    }
}
