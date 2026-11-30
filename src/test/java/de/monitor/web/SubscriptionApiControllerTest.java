package de.monitor.web;

import de.monitor.monitoring.PageFetcher;
import de.monitor.subscription.SubscriptionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the REST API end to end (controller, validation, service, H2 database). Only the HTTP
 * download of monitored pages is mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SubscriptionApiControllerTest {

    private static final String VALID_BODY = """
            {"name": "Example", "url": "https://example.com", "checkIntervalMinutes": 30, "comparisonMode": "TEXT"}
            """;

    @Autowired
    MockMvc mvc;
    @Autowired
    SubscriptionRepository subscriptions;
    @MockitoBean
    PageFetcher fetcher;

    @AfterEach
    void cleanUp() {
        subscriptions.deleteAll();
    }

    @Test
    void createsAndReadsSubscription() throws Exception {
        String location = create(VALID_BODY).getResponse().getHeader("Location");

        mvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Example"))
                .andExpect(jsonPath("$.checkIntervalMinutes").value(30))
                .andExpect(jsonPath("$.comparisonMode").value("TEXT"))
                .andExpect(jsonPath("$.lastContent").doesNotExist());

        mvc.perform(get("/api/subscriptions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void rejectsInvalidInputWithFieldErrors() throws Exception {
        mvc.perform(post("/api/subscriptions").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "", "url": "ftp://example.com", "checkIntervalMinutes": 0, "comparisonMode": "TEXT"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.url").exists())
                .andExpect(jsonPath("$.errors.checkIntervalMinutes").exists());
    }

    @Test
    void updatesSubscription() throws Exception {
        String location = create(VALID_BODY).getResponse().getHeader("Location");

        mvc.perform(put(location).contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Renamed", "url": "https://example.org", "checkIntervalMinutes": 5, "comparisonMode": "HTML"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.comparisonMode").value("HTML"));
    }

    @Test
    void manualCheckDetectsChangeAndAddsItToHistory() throws Exception {
        when(fetcher.fetch(anyString())).thenReturn("<p>old</p>", "<p>new</p>");
        String location = create(VALID_BODY).getResponse().getHeader("Location");

        mvc.perform(post(location + "/check"))
                .andExpect(jsonPath("$.changed").value(false));
        mvc.perform(post(location + "/check"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.changed").value(true))
                .andExpect(jsonPath("$.subscription.lastChangedAt").exists());

        mvc.perform(get(location + "/changes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].summary").value("1 line added, 1 removed"))
                .andExpect(jsonPath("$[0].diff").value(containsString("+new")));
    }

    @Test
    void deletesSubscription() throws Exception {
        String location = create(VALID_BODY).getResponse().getHeader("Location");

        mvc.perform(delete(location)).andExpect(status().isNoContent());
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void unknownIdReturnsProblemDetail() throws Exception {
        mvc.perform(get("/api/subscriptions/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Subscription 999999 not found"));
    }

    private MvcResult create(String body) throws Exception {
        return mvc.perform(post("/api/subscriptions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
    }
}
