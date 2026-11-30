package de.monitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Website Monitor application.
 *
 * <p>The class lives in the root package {@code de.monitor} so that Spring's component scan
 * picks up every sub-package (comparison, monitoring, notification, subscription, ...).
 */
@SpringBootApplication
public class WebsiteMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebsiteMonitorApplication.class, args);
    }
}
