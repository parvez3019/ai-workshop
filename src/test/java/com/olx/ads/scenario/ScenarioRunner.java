package com.olx.ads.scenario;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olx.ads.domain.Ad;
import com.olx.ads.domain.AdStatus;
import com.olx.ads.domain.Category;
import com.olx.ads.repository.AdRepository;
import com.olx.ads.stub.ModerationStubSettings;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Runs every CSV in src/test/resources/scenarios/ (not sub-folders) as black-box tests through the API.
 * One row = one test, named "file: case". Filter with -Dscenario.tier=core or core,stretch (default: all tiers).
 * Read another folder with -Dscenario.dir=/abs/path (used by scripts/grade.sh).
 *
 * Ad scenarios:     tier,case,category,seller,from,action,day,setup,expected
 * Search scenarios: tier,case,query,expected   (ads seeded from scenarios/seed/search-ads.csv)
 * See workshop/exercises/EX1-spec.md and EX3-parallel.md for the column meanings.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(MutableClock.Config.class)
class ScenarioRunner {
    static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    /** One line per row: PASS|FAIL, name, first line of the message. Read by scripts/grade.sh. */
    private static final Path RESULTS = Path.of("target/scenario-results.tsv");
    private static final long SELLER_NORMAL = 1L;
    private static final long SELLER_TRUSTED = 2L;

    @Autowired MockMvc mvc;
    @Autowired AdRepository ads;
    @Autowired MutableClock clock;
    @Autowired ModerationStubSettings stub;
    @Autowired ObjectMapper json;

    @TestFactory
    Stream<DynamicTest> scenarios() throws Exception {
        String tier = System.getProperty("scenario.tier", "").trim();
        Files.createDirectories(RESULTS.getParent());
        Files.deleteIfExists(RESULTS);
        List<DynamicTest> tests = new ArrayList<>();
        for (Path file : csvFiles(scenarioDir())) {
            List<String> lines = dataLines(file);
            if (lines.isEmpty()) continue;
            List<String> header = Arrays.asList(lines.get(0).split(",", -1));
            for (String line : lines.subList(1, lines.size())) {
                Map<String, String> row = toRow(header, line, file);
                if (!tier.isEmpty() && !List.of(tier.split(",")).contains(row.get("tier"))) continue;
                String name = file.getFileName() + ": " + row.get("case");
                tests.add(DynamicTest.dynamicTest(name, () -> {
                    try {
                        reset();
                        if (header.contains("query")) runSearch(row);
                        else runAd(row);
                        record("PASS", name, "");
                    } catch (Throwable t) {
                        record("FAIL", name, String.valueOf(t.getMessage()));
                        throw t;
                    }
                }));
            }
        }
        return tests.stream();
    }

    // ---------- ad scenarios ----------

    private void runAd(Map<String, String> row) throws Exception {
        Map<String, String> setup = parseSetup(row.get("setup"));
        String action = row.get("action");
        Category category = Category.valueOf(row.get("category").toUpperCase(Locale.ROOT));
        long seller = switch (row.get("seller")) {
            case "normal" -> SELLER_NORMAL;
            case "trusted" -> SELLER_TRUSTED;
            default -> throw new IllegalArgumentException("seller must be normal or trusted: " + row.get("seller"));
        };

        AdStatus from = AdStatus.valueOf(row.get("from"));
        long id = seed(category, seller, from, action, setup);
        // "price=+15% +10%" on an edit: earlier values are applied as separate edits on day 0.
        if (action.equals("edit") && setup.containsKey("price")) {
            String[] steps = setup.get("price").split("\\s+");
            for (int i = 0; i < steps.length - 1; i++) {
                seedCall(patch("/ads/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(editBody(id, Map.of("price", steps[i])))), "edit price " + steps[i]);
            }
            setup.put("price", steps[steps.length - 1]);
        }
        clock.set(T0.plus(Duration.ofDays(Long.parseLong(row.get("day")))));
        long started = System.nanoTime();
        MvcResult result = mvc.perform(request(action, id, setup)).andReturn();
        long tookMs = (System.nanoTime() - started) / 1_000_000;
        if (setup.containsKey("maxMs")) {
            long limit = Long.parseLong(setup.get("maxMs"));
            if (tookMs > limit) fail("took " + tookMs + " ms, limit " + limit);
        }
        String expected = row.get("expected");

        if (expected.equals("error")) {
            assertError(result);
            String status = json.readTree(mvc.perform(get("/ads/" + id)).andReturn().getResponse().getContentAsString())
                    .path("status").asText();
            assertThat(status).as("status after a failed call").isEqualTo(from.name());
            return;
        }
        if (expected.startsWith("rejected:")) {
            assertRejected(result, expected.substring("rejected:".length()).trim());
            return;
        }
        int code = result.getResponse().getStatus();
        if (code >= 300) fail("expected success, got HTTP " + code + " " + result.getResponse().getContentAsString());

        JsonNode ad = json.readTree(mvc.perform(get("/ads/" + id)).andReturn().getResponse().getContentAsString());
        String[] parts = expected.split(" ", 2);
        assertThat(ad.path("status").asText()).as("status").isEqualTo(parts[0]);
        String rest = parts.length > 1 ? parts[1].trim() : "";
        while (!rest.isEmpty()) {
            if (rest.startsWith("reason=")) {
                assertThat(ad.path("rejectionReason").asText()).as("rejectionReason").isEqualTo(rest.substring(7));
                break;
            }
            String[] next = rest.split(" ", 2);
            if (next[0].startsWith("expiresDay=")) {
                long days = Long.parseLong(next[0].substring("expiresDay=".length()));
                assertThat(ad.path("expiresAt").asText()).as("expiresAt (day %d)", days)
                        .isEqualTo(T0.plus(Duration.ofDays(days)).toString());
            } else {
                throw new IllegalArgumentException("unknown expectation: " + next[0]);
            }
            rest = next.length > 1 ? next[1].trim() : "";
        }
    }

    /** Puts a valid ad in the starting state. Approved states go through the real approve endpoint on day 0. */
    private long seed(Category category, long seller, AdStatus from, String action, Map<String, String> setup) throws Exception {
        Ad ad = new Ad();
        ad.setTitle("Test " + category.name().toLowerCase(Locale.ROOT) + " ad");
        ad.setDescription("Well kept, one owner");
        ad.setCategory(category);
        ad.setPrice(defaultPrice(category));
        ad.setAttributes(validAttributes(category));
        ad.setSellerId(seller);
        ad.setCreatedAt(T0);
        if (!action.equals("edit")) {
            if (setup.containsKey("title")) ad.setTitle(setup.get("title"));
            if (setup.containsKey("price")) ad.setPrice(Long.parseLong(setup.get("price")));
        }
        if (setup.containsKey("missing")) ad.getAttributes().remove(setup.get("missing"));

        boolean approved = switch (from) {
            case ACTIVE, PAUSED, EXPIRED, SOLD -> true;
            default -> false;
        };
        ad.setStatus(approved ? AdStatus.PENDING_REVIEW : from);
        if (from == AdStatus.REJECTED) ad.setRejectionReason("seeded rejection");
        long id = ads.save(ad).getId();

        if (approved) {
            seedCall(post("/ads/" + id + "/approve"), "approve");
            if (from == AdStatus.PAUSED) seedCall(post("/ads/" + id + "/pause"), "pause");
            if (from == AdStatus.SOLD) seedCall(post("/ads/" + id + "/sell"), "sell");
            if (from == AdStatus.EXPIRED) {
                Ad expired = ads.findById(id).orElseThrow();
                expired.setStatus(AdStatus.EXPIRED);
                ads.save(expired);
            }
        }

        Ad saved = ads.findById(id).orElseThrow();
        if (setup.containsKey("resubmits")) saved.setResubmitCount(Integer.parseInt(setup.get("resubmits")));
        if (setup.containsKey("renewals")) saved.setRenewalCount(Integer.parseInt(setup.get("renewals")));
        if (setup.containsKey("pausedDays")) saved.setPausedDays(Integer.parseInt(setup.get("pausedDays")));
        ads.save(saved);

        for (int i = 0; i < Integer.parseInt(setup.getOrDefault("activeAds", "0")); i++) {
            Ad other = new Ad();
            other.setTitle("Other active ad " + i);
            other.setDescription("Already live");
            other.setCategory(category);
            other.setPrice(defaultPrice(category));
            other.setAttributes(validAttributes(category));
            other.setSellerId(seller);
            other.setStatus(AdStatus.ACTIVE);
            other.setCreatedAt(T0);
            other.setApprovedAt(T0);
            other.setExpiresAt(T0.plus(Duration.ofDays(60)));
            ads.save(other);
        }
        if (setup.containsKey("stubDelayMs")) stub.setDelayMs(Long.parseLong(setup.get("stubDelayMs")));
        if (setup.containsKey("stubFail")) stub.setFail(Boolean.parseBoolean(setup.get("stubFail")));
        return id;
    }

    private void seedCall(RequestBuilder request, String what) throws Exception {
        MvcResult r = mvc.perform(request).andReturn();
        if (r.getResponse().getStatus() >= 300) {
            fail("seeding failed: " + what + " returned HTTP " + r.getResponse().getStatus() + " "
                    + r.getResponse().getContentAsString());
        }
    }

    private RequestBuilder request(String action, long id, Map<String, String> setup) throws Exception {
        return switch (action) {
            case "submit", "approve", "renew", "pause", "resume", "sell", "moderate" -> post("/ads/" + id + "/" + action);
            case "reject" -> post("/ads/" + id + "/reject").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(Map.of("reason", setup.getOrDefault("reason", "photos are blurry"))));
            case "edit" -> patch("/ads/" + id).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(editBody(id, setup)));
            default -> throw new IllegalArgumentException("unknown action: " + action);
        };
    }

    /** title / category / price from setup; with none of them, the edit changes the description. */
    private Map<String, Object> editBody(long id, Map<String, String> setup) {
        Map<String, Object> body = new HashMap<>();
        if (setup.containsKey("title")) body.put("title", setup.get("title"));
        if (setup.containsKey("category")) body.put("category", setup.get("category"));
        if (setup.containsKey("price")) {
            String p = setup.get("price");
            long current = ads.findById(id).orElseThrow().getPrice();
            body.put("price", p.endsWith("%") ? current * (100 + Long.parseLong(p.substring(0, p.length() - 1))) / 100
                    : Long.parseLong(p));
        }
        if (body.isEmpty()) body.put("description", "Updated description");
        return body;
    }

    // ---------- search scenarios ----------

    private void runSearch(Map<String, String> row) throws Exception {
        Path seed = scenarioDir().resolve("seed/search-ads.csv");
        if (!Files.exists(seed)) seed = resourcePath("scenarios/seed/search-ads.csv");
        List<String> lines = Files.exists(seed) ? dataLines(seed) : List.of("title,category,price,status,createdDay,seller");
        List<String> header = Arrays.asList(lines.get(0).split(",", -1));
        for (String line : lines.subList(1, lines.size())) {
            Map<String, String> s = toRow(header, line, Path.of("search-ads.csv"));
            Ad ad = new Ad();
            ad.setTitle(s.get("title"));
            ad.setDescription("Search seed");
            ad.setCategory(Category.valueOf(s.get("category").toUpperCase(Locale.ROOT)));
            ad.setPrice(Long.parseLong(s.get("price")));
            ad.setAttributes(validAttributes(ad.getCategory()));
            ad.setStatus(AdStatus.valueOf(s.get("status")));
            ad.setSellerId(s.get("seller").equals("trusted") ? SELLER_TRUSTED : SELLER_NORMAL);
            ad.setCreatedAt(T0.plus(Duration.ofDays(Long.parseLong(s.get("createdDay")))));
            ads.save(ad);
        }
        MvcResult result = mvc.perform(get("/ads/search?" + row.get("query"))).andReturn();
        String expected = row.get("expected");
        if (expected.equals("error")) {
            assertError(result);
            return;
        }
        if (expected.startsWith("rejected:")) {
            assertRejected(result, expected.substring("rejected:".length()).trim());
            return;
        }
        if (!expected.startsWith("titles:")) throw new IllegalArgumentException("expected must be titles: or rejected: " + expected);
        int code = result.getResponse().getStatus();
        if (code >= 300) fail("expected success, got HTTP " + code + " " + result.getResponse().getContentAsString());
        List<String> titles = new ArrayList<>();
        json.readTree(result.getResponse().getContentAsString()).path("items").forEach(i -> titles.add(i.path("title").asText()));
        String want = expected.substring("titles:".length()).trim();
        assertThat(titles).isEqualTo(want.isEmpty() ? List.of() : List.of(want.split("\\|")));
    }

    // ---------- helpers ----------

    /** Any failure status except 404/405/501 (endpoint missing or not implemented); the message isn't checked. */
    private static void assertError(MvcResult result) throws Exception {
        int code = result.getResponse().getStatus();
        if (code == 404 || code == 405 || code == 501) fail("expected an error, got HTTP " + code + ": is the endpoint implemented?");
        if (code < 400) fail("expected an error, got HTTP " + code + " " + result.getResponse().getContentAsString());
    }

    private void assertRejected(MvcResult result, String reason) throws Exception {
        int code = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();
        if (code < 400) fail("expected rejection '" + reason + "', got HTTP " + code + " " + body);
        assertThat(json.readTree(body).path("error").asText()).as("error (HTTP %d)", code).isEqualTo(reason);
    }

    private static synchronized void record(String outcome, String name, String message) throws Exception {
        String line = outcome + "\t" + name + "\t" + message.lines().findFirst().orElse("").replace('\t', ' ') + "\n";
        Files.writeString(RESULTS, line, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
    }

    private void reset() {
        ads.deleteAll();
        clock.set(T0);
        stub.reset();
    }

    private static long defaultPrice(Category category) {
        return switch (category) {
            case CARS -> 500_000;
            case MOBILES -> 15_000;
            case PROPERTY -> 5_000_000;
        };
    }

    private static Map<String, String> validAttributes(Category category) {
        return new HashMap<>(switch (category) {
            case CARS -> Map.of("year", "2019", "km", "45000");
            case MOBILES -> Map.of("brand", "Samsung");
            case PROPERTY -> Map.of("area", "1200");
        });
    }

    private static Map<String, String> parseSetup(String setup) {
        Map<String, String> map = new HashMap<>();
        if (setup == null || setup.isBlank()) return map;
        for (String pair : setup.split(";")) {
            String[] kv = pair.split("=", 2);
            String key = kv[0].trim();
            if (!List.of("price", "title", "category", "missing", "resubmits", "renewals", "pausedDays",
                    "reason", "activeAds", "stubDelayMs", "stubFail", "maxMs").contains(key) || kv.length < 2) {
                throw new IllegalArgumentException("bad setup entry: " + pair);
            }
            map.put(key, kv[1].trim());
        }
        return map;
    }

    private static Map<String, String> toRow(List<String> header, String line, Path file) {
        String[] cells = line.split(",", -1);
        if (cells.length != header.size()) {
            throw new IllegalArgumentException(file.getFileName() + ": expected " + header.size()
                    + " cells (use ; inside a cell, not ,): " + line);
        }
        Map<String, String> row = new LinkedHashMap<>();
        for (int i = 0; i < cells.length; i++) row.put(header.get(i).trim(), cells[i].trim());
        return row;
    }

    private static List<String> dataLines(Path file) throws Exception {
        return Files.readAllLines(file).stream().filter(l -> !l.isBlank() && !l.startsWith("#")).toList();
    }

    private static Path scenarioDir() {
        String dir = System.getProperty("scenario.dir", "").trim();
        return dir.isEmpty() ? resourcePath("scenarios") : Path.of(dir);
    }

    private static List<Path> csvFiles(Path path) throws Exception {
        if (!Files.isDirectory(path)) return List.of();
        try (Stream<Path> files = Files.list(path)) {
            return files.filter(f -> f.toString().endsWith(".csv")).sorted().toList();
        }
    }

    /** Reads the source folder, not target/, so a deleted or renamed CSV never runs from a stale copy. */
    private static Path resourcePath(String name) {
        return Path.of("src/test/resources", name);
    }
}
