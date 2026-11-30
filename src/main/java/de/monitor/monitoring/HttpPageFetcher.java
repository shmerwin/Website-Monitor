package de.monitor.monitoring;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * {@link PageFetcher} based on the JDK's {@link HttpClient}. Follows redirects, uses timeouts so a
 * slow server cannot block the monitor, and treats non-2xx responses as errors.
 */
public class HttpPageFetcher implements PageFetcher {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String USER_AGENT = "WebsiteMonitor/0.1 (+https://github.com/shmerwin/Website-Monitor)";

    private final HttpClient client;

    public HttpPageFetcher() {
        this(HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build());
    }

    HttpPageFetcher(HttpClient client) {
        this.client = client;
    }

    @Override
    public String fetch(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new FetchException("Unexpected HTTP status " + response.statusCode() + " for " + url);
            }
            return response.body();
        } catch (IOException e) {
            throw new FetchException("Could not load " + url + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FetchException("Interrupted while loading " + url, e);
        }
    }
}
