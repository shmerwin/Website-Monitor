package de.monitor.monitoring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class MonitoringConfiguration {

    /** Injected instead of calling {@code Instant.now()} directly, so tests can control time. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PageFetcher pageFetcher() {
        return new HttpPageFetcher();
    }
}
