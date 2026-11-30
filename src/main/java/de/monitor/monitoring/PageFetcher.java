package de.monitor.monitoring;

/**
 * Downloads the content of a web page. Kept as an interface so the monitoring logic can be
 * tested without real HTTP requests.
 */
@FunctionalInterface
public interface PageFetcher {

    /**
     * @return the response body of the page
     * @throws FetchException if the page could not be loaded (network error, timeout, HTTP error)
     */
    String fetch(String url);
}
