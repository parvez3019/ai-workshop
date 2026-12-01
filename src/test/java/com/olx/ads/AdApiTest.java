package com.olx.ads;

import com.olx.ads.scenario.MutableClock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Same setup as ScenarioRunner, so both share one Spring context.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(MutableClock.Config.class)
class AdApiTest {
    @Autowired MockMvc mvc;

    @Test
    void createsDraftAndReadsItBack() throws Exception {
        String body = """
                {"title":"Swift VXi","description":"One owner","category":"cars","price":450000,
                 "attributes":{"year":"2018","km":"52000"},"sellerId":1}""";
        String location = mvc.perform(post("/ads").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.category").value("cars"))
                .andReturn().getResponse().getContentAsString();
        String id = location.replaceAll(".*\"id\":(\\d+).*", "$1");

        mvc.perform(get("/ads/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Swift VXi"));
        mvc.perform(get("/ads")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }

    @Test
    void rejectsUnknownSeller() throws Exception {
        mvc.perform(post("/ads").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"category\":\"mobiles\",\"price\":1000,\"sellerId\":99}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("unknown seller")));
    }

    @Test
    void stubApprovesCleanAdsAndRejectsBannedOnes() throws Exception {
        mvc.perform(post("/stub/moderation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"iPhone 13\",\"description\":\"boxed\"}"))
                .andExpect(jsonPath("$.decision").value("approve"));
        mvc.perform(post("/stub/moderation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Banned item\",\"description\":\"\"}"))
                .andExpect(jsonPath("$.decision").value("reject"))
                .andExpect(jsonPath("$.reason").value("prohibited content"));
    }
}
