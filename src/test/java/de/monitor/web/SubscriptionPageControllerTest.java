package de.monitor.web;

import de.monitor.comparison.ComparisonMode;
import de.monitor.monitoring.PageFetcher;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SubscriptionPageControllerTest {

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
    void dashboardListsSubscriptions() throws Exception {
        subscriptions.save(new Subscription("Mensa menu", "https://example.com/mensa", 60,
                ComparisonMode.TEXT, Instant.now()));

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mensa menu")))
                .andExpect(content().string(containsString("every 1 h")));
    }

    @Test
    void addFormCreatesSubscriptionAndRedirects() throws Exception {
        mvc.perform(post("/subscriptions")
                        .param("name", "Exam results")
                        .param("url", "https://example.com/exams")
                        .param("checkIntervalMinutes", "15")
                        .param("comparisonMode", "TEXT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attributeExists("message"));

        assertThat(subscriptions.findAll()).singleElement()
                .satisfies(s -> assertThat(s.getName()).isEqualTo("Exam results"));
    }

    @Test
    void invalidFormShowsErrorsInsteadOfSaving() throws Exception {
        mvc.perform(post("/subscriptions")
                        .param("name", "Broken")
                        .param("url", "not a url")
                        .param("checkIntervalMinutes", "15")
                        .param("comparisonMode", "TEXT"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "url"));

        assertThat(subscriptions.count()).isZero();
    }

    @Test
    void detailPageShowsSubscription() throws Exception {
        long id = subscriptions.save(new Subscription("Blog", "https://example.com/blog", 30,
                ComparisonMode.HTML, Instant.now())).getId();

        mvc.perform(get("/subscriptions/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Change history")))
                .andExpect(content().string(containsString("https://example.com/blog")));
    }

    @Test
    void unknownSubscriptionShowsNotFoundPage() throws Exception {
        mvc.perform(get("/subscriptions/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Not found")));
    }
}
