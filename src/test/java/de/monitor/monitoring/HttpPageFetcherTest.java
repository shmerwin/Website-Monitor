package de.monitor.monitoring;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.permanentRedirect;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpPageFetcherTest {

    @RegisterExtension
    static WireMockExtension server = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private final HttpPageFetcher fetcher = new HttpPageFetcher();

    @Test
    void returnsBodyOfSuccessfulResponse() {
        server.stubFor(get("/page").willReturn(ok("<h1>Hello</h1>")));

        assertThat(fetcher.fetch(server.url("/page"))).isEqualTo("<h1>Hello</h1>");
    }

    @Test
    void followsRedirects() {
        server.stubFor(get("/old").willReturn(permanentRedirect("/new")));
        server.stubFor(get("/new").willReturn(ok("moved")));

        assertThat(fetcher.fetch(server.url("/old"))).isEqualTo("moved");
    }

    @Test
    void treatsHttpErrorsAsFetchFailure() {
        server.stubFor(get("/missing").willReturn(aResponse().withStatus(404)));

        assertThatThrownBy(() -> fetcher.fetch(server.url("/missing")))
                .isInstanceOf(FetchException.class)
                .hasMessageContaining("404");
    }
}
